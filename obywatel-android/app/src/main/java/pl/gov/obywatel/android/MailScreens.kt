// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class MailAccountConfig(
    val address: String = "",
    val login: String = "",
    val pop3Host: String = "",
    val pop3Port: String = "995",
    val smtpHost: String = "",
    val smtpPort: String = "465",
    val smtpStartTls: Boolean = false,
    val imapHost: String = "",
    val imapPort: String = "993",
    val imapPasswordMode: ImapPasswordMode = ImapPasswordMode.AUTO,
    val smtpPasswordMode: SmtpPasswordMode = SmtpPasswordMode.AUTO
) {
    fun withO2Profile(usePop3: Boolean = false): MailAccountConfig = copy(
        login = login.ifBlank { address.trim() },
        imapHost = if (usePop3) "" else "poczta.o2.pl",
        imapPort = "993",
        pop3Host = if (usePop3) "poczta.o2.pl" else "",
        pop3Port = "995",
        smtpHost = "poczta.o2.pl",
        smtpPort = "465",
        smtpStartTls = false
    )

    fun withEditedAddress(value: String): MailAccountConfig {
        // A login derived from the previous address must not survive an address change.
        val nextLogin = if (login.isBlank() || login.trim() == address.trim()) "" else login
        return copy(address = value, login = nextLogin)
    }

    fun validated(): MailAccountConfig {
        fun host(value: String) = value.trim().matches(Regex("[A-Za-z0-9.-]{1,253}")) && value.contains(".")
        require(address.trim().matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))) { "Wpisz poprawny adres e-mail." }
        require((imapHost.isNotBlank() && host(imapHost)) || (imapHost.isBlank() && host(pop3Host))) { "Wpisz poprawny serwer IMAP lub POP3." }
        require(smtpHost.isBlank() || host(smtpHost)) { "Nieprawidłowy serwer SMTP." }
        require((imapPort.toIntOrNull() ?: 0) in 1..65535) { "Nieprawidłowy port IMAP." }
        require((pop3Port.toIntOrNull() ?: 0) in 1..65535 && (smtpPort.toIntOrNull() ?: 0) in 1..65535) { "Nieprawidłowy port." }
        return copy(address = address.trim(), login = login.trim().ifBlank { address.trim() },
            pop3Host = pop3Host.trim(), smtpHost = smtpHost.trim(), imapHost = imapHost.trim())
    }
}

/** A nonempty entered password is authoritative, even if it contains whitespace.
 * Never trim, normalize, encode or silently truncate a password.
 * The saved supplier is lazy and is used only for a genuinely empty field.
 */
internal fun selectedMailPassword(entered: String, saved: () -> String?): String =
    if (entered.isEmpty()) saved().orEmpty() else entered

internal object MailAccountStore {
    private val store = EncryptedFieldMapStore("owd.mail.config.v1", "mail-config.enc")
    fun load(context: Context): MailAccountConfig? = store.loadStrict(context)["account"]?.let {
        MailAccountConfig(it.getValue("address"), it.getValue("login"), it.getValue("pop3Host"),
            it.getValue("pop3Port"), it.getValue("smtpHost"), it.getValue("smtpPort"),
            it.getValue("smtpStartTls").toBooleanStrict(), it["imapHost"].orEmpty(), it["imapPort"] ?: "993",
            ImapPasswordMode.fromStored(it["imapPasswordMode"]),
            SmtpPasswordMode.fromStored(it["smtpPasswordMode"]))
    }
    fun password(context: Context, config: MailAccountConfig): String? = store.loadStrict(context)["secret"]?.takeIf { it["account"] == config.cacheIdentity() }?.get("password")
    fun save(context: Context, config: MailAccountConfig, password: String = "") {
        val c = config.validated()
        val oldSecret = selectedMailPassword(password) { this.password(context, c) }
        require(oldSecret.isNotEmpty()) {
            "Wpisz hasło ponownie. Nie zapisano zmian konta bez danych uwierzytelniających."
        }
        if (password.isEmpty()) {
            require(mayReuseSavedSmtpPassword(load(context), c)) {
                "Po zmianie serwera SMTP, portu lub trybu TLS wpisz hasło ponownie."
            }
        }
        store.save(context, mapOf("account" to mapOf("address" to c.address, "login" to c.login,
            "pop3Host" to c.pop3Host, "pop3Port" to c.pop3Port, "smtpHost" to c.smtpHost,
            "smtpPort" to c.smtpPort, "smtpStartTls" to c.smtpStartTls.toString(),
            "imapHost" to c.imapHost, "imapPort" to c.imapPort,
            "imapPasswordMode" to c.imapPasswordMode.name,
            "smtpPasswordMode" to c.smtpPasswordMode.name),
            "secret" to mapOf("account" to c.cacheIdentity(), "password" to oldSecret)))
    }
}

@Composable
internal fun MailSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var config by remember { mutableStateOf(MailAccountConfig()) }
    var secret by remember { mutableStateOf("") }
    var background by remember { mutableStateOf(MailBackgroundPreferences()) }
    val notificationPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { _ -> /* Synchronization is independent of notification permission. */ }
    var ready by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var imapNegotiation by remember(config) { mutableStateOf<String?>(null) }
    var smtpNegotiation by remember(config) { mutableStateOf<String?>(null) }
    fun runNegotiation(outgoing: Boolean) {
        if (busy || !ready || !supportsMailNegotiationProbe(config, outgoing)) return
        val snapshot = config
        busy = true
        val name = if (outgoing) "SMTP" else "IMAP"
        status = "Sprawdzanie TCP, TLS i możliwości " + name + " bez logowania…"
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { probeMailNegotiation(snapshot, outgoing) }
                val report = name + ": " + result.reportFields()
                if (outgoing) smtpNegotiation = report else imapNegotiation = report
                status = name + ": TCP, TLS i odczyt możliwości zakończone. Nie przesłano loginu ani hasła."
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (failure: Exception) {
                val stage = (failure as? MailProbeFailure)?.failedStage
                val report = name + ": " + (stage?.let { "Etap " + mailProbeFailureStageLabel(it) + ": " } ?: "") + incomingMailFailureMessage(failure)
                if (outgoing) smtpNegotiation = report else imapNegotiation = report
                status = report + " Szczegóły etapu w rejestrze diagnostycznym."
            } finally { busy = false }
        }
    }
    LaunchedEffect(Unit) {
        try {
            val loaded = withContext(Dispatchers.IO) {
                val account = MailAccountStore.load(context)
                account to (account?.let { MailBackgroundSettings.load(context, it) } ?: MailBackgroundPreferences())
            }
            config = loaded.first ?: MailAccountConfig()
            background = loaded.second
            ready = true
        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (_: Exception) { status = "Nie można odczytać konfiguracji poczty." }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack, enabled = !busy) { Text("‹ Powrót") }
        Text("Ustawienia poczty", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("IMAP umożliwia odbiór wiadomości i synchronizację folderów. Dla kont z uwierzytelnianiem wieloskładnikowym może być wymagane hasło aplikacji.", style = MaterialTheme.typography.bodySmall)
        CollapsibleGraphicSettingsSection("Kreator konfiguracji i diagnostyki") {
            Text("1. Uzupełnij adres, login i serwery. W przypadku o2 możesz użyć gotowego profilu poniżej.")
            Text("2. Sprawdź TCP, TLS oraz oferowane możliwości i mechanizmy logowania — bez wysyłania loginu ani hasła. Wynik zawiera osobny czas każdego etapu i listę rozpoznanych metod AUTH.")
            OutlinedButton(onClick = { runNegotiation(false) },
                enabled = ready && !busy && supportsMailNegotiationProbe(config, false),
                modifier = Modifier.fillMaxWidth()) { Text("IMAP: TCP, TLS i możliwości (bez logowania)") }
            imapNegotiation?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            OutlinedButton(onClick = { runNegotiation(true) },
                enabled = ready && !busy && supportsMailNegotiationProbe(config, true),
                modifier = Modifier.fillMaxWidth()) { Text("SMTP: TCP, TLS i mechanizmy AUTH (bez logowania)") }
            smtpNegotiation?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Text("Ten test dotyczy bezpośredniego TLS na portach IMAP 993 i SMTP 465. STARTTLS oraz POP3 używają na razie dotychczasowych testów. Wynik dotyczy osobnego połączenia, nie potwierdza logowania.")
            Text("3. Porównaj oferowane mechanizmy z metodą w działającym kliencie poczty. LOGINDISABLED dotyczy komendy IMAP LOGIN, nie oznacza automatycznie braku SASL AUTH=LOGIN.")
            Text("4. Wpisz hasło i użyj przycisków sprawdzania logowania niżej. DEBUG pokazuje źródło loginu i hasła (wpisane, zapisane lub niedostępne), nigdy ich wartości. Odmowa nie dowodzi błędnego hasła. Nie powtarzaj wielokrotnie odrzuconych prób. Nie wyłączaj TLS.")
            Text("5. Dopiero po udanych testach zapisz ustawienia. W razie błędu włącz DEBUG lub VERBOSE w rejestrze diagnostycznym i skopiuj raport. Raport nie zawiera odpowiedzi tekstowych serwera ani danych konta.")
        }
        CollapsibleGraphicSettingsSection("Konto pocztowe") {
            OutlinedTextField(config.address, { config = config.withEditedAddress(it.take(254)) }, label = { Text("Adres e-mail") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = ready && !busy)
            OutlinedTextField(config.login, { config = config.copy(login = it.take(254)) }, label = { Text("Login (pusty = adres e-mail)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = ready && !busy)
        }
        CollapsibleGraphicSettingsSection("Gotowe ustawienia — Poczta o2") {
            Text("Włącz dostęp IMAP lub POP w opcjach Poczty o2. Użyj pełnego adresu e-mail i hasła do programu pocztowego, jeśli masz logowanie dwustopniowe.")
            OutlinedButton(onClick = { config = config.withO2Profile(); status = "Ustawiono profil o2 IMAP. Sprawdź login i hasło, a następnie przetestuj połączenie." },
                enabled = ready && !busy, modifier = Modifier.fillMaxWidth()) { Text("o2 — IMAP 993 / SMTP 465") }
            OutlinedButton(onClick = { config = config.withO2Profile(usePop3 = true); status = "Ustawiono profil o2 POP3. Sprawdź login i hasło, a następnie przetestuj połączenie." },
                enabled = ready && !busy, modifier = Modifier.fillMaxWidth()) { Text("o2 — POP3 995 / SMTP 465") }
        }
        CollapsibleGraphicSettingsSection("Poczta przychodząca — IMAP") {
            OutlinedTextField(config.imapHost, { config = config.copy(imapHost = it.take(253)) }, label = { Text("Serwer IMAP") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = ready && !busy)
            OutlinedTextField(config.imapPort, { config = config.copy(imapPort = it.filter(Char::isDigit).take(5)) }, label = { Text("Port IMAP") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = ready && !busy)
            Text("Port 993: TLS od początku połączenia. Port 143: wymagany STARTTLS. Po zmianie serwera lub portu wpisz hasło ponownie.")
            Text("Metoda logowania IMAP (zwykłe hasło)")
            ImapPasswordMode.entries.forEach { mode ->
                Row {
                    RadioButton(selected = config.imapPasswordMode == mode,
                        onClick = { config = config.copy(imapPasswordMode = mode) },
                        enabled = ready && !busy)
                    Text(mode.label)
                }
            }
            Text("Jeśli automatyczne logowanie jest odrzucane, wybierz LOGIN lub PLAIN. Biblioteka IMAP może użyć standardowej komendy LOGIN, gdy wybrany mechanizm AUTHENTICATE nie jest dostępny. Każdy tryb wymaga TLS i weryfikacji certyfikatu.",
                style = MaterialTheme.typography.bodySmall)
        }
        CollapsibleGraphicSettingsSection("Poczta przychodząca — POP3") {
            OutlinedTextField(config.pop3Host, { config = config.copy(pop3Host = it.take(253)) }, label = { Text("Serwer POP3") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = ready && !busy)
            OutlinedTextField(config.pop3Port, { config = config.copy(pop3Port = it.filter(Char::isDigit).take(5)) }, label = { Text("Port POP3") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = ready && !busy)
            Text("TLS wymagany; domyślny port 995. Aby korzystać z POP3, pozostaw serwer IMAP pusty.")
        }
        CollapsibleGraphicSettingsSection("Poczta wychodząca — SMTP") {
            OutlinedTextField(config.smtpHost, { config = config.copy(smtpHost = it.take(253)) }, label = { Text("Serwer SMTP") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = ready && !busy)
            OutlinedTextField(config.smtpPort, { config = config.copy(smtpPort = it.filter(Char::isDigit).take(5)) }, label = { Text("Port SMTP") }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = ready && !busy)
            Row {
                Checkbox(config.smtpStartTls, { config = config.copy(smtpStartTls = it, smtpPort = if (it) "587" else "465") }, enabled = ready && !busy)
                Text("STARTTLS (zamiast bezpośredniego TLS)")
            }
            Text("Metoda logowania SMTP (zwykłe hasło)")
            SmtpPasswordMode.entries.forEach { mode ->
                Row {
                    RadioButton(selected = config.smtpPasswordMode == mode,
                        onClick = { config = config.copy(smtpPasswordMode = mode) },
                        enabled = ready && !busy)
                    Text(mode.label)
                }
            }
        }
        CollapsibleGraphicSettingsSection("Uwierzytelnianie i synchronizacja") {
            OutlinedTextField(secret, { secret = it }, label = { Text("Hasło lub hasło aplikacji") },
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = ready && !busy)
            Text("Puste pole zachowuje zapisane hasło tego samego konta. Hasło jest szyfrowane w pamięci urządzenia. Odbiór korzysta z IMAP, a jeśli serwer IMAP jest pusty — z POP3. Wysyłanie wymaga skonfigurowanego SMTP. POP3 nie obsługuje zdalnych folderów.")
        }
        CollapsibleGraphicSettingsSection("Synchronizacja w tle i powiadomienia") {
            Row {
                Checkbox(background.enabled, { enabled ->
                    background = background.copy(enabled = enabled)
                    if (enabled && android.os.Build.VERSION.SDK_INT >= 33 &&
                        androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }, enabled = ready && !busy)
                Text("Automatycznie synchronizuj skrzynkę odbiorczą")
            }
            OutlinedTextField(background.rules, { background = background.copy(rules = it.take(4000)) },
                label = { Text("Powiadomienia od osób lub domen") },
                placeholder = { Text("anna@example.org, @example.org") },
                minLines = 2, modifier = Modifier.fillMaxWidth(), enabled = ready && !busy)
            Text("Oddziel adresy przecinkiem lub nową linią. Domeny wpisuj z @. Puste pole = brak powiadomień. Android może opóźniać synchronizację (interwał 15 min). Powiadomienia wymagają zgody systemowej.",
                style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(enabled = ready && !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            val snapshot = config
            val enteredSecret = secret
            busy = true
            status = "Sprawdzanie połączenia z pocztą przychodzącą…"
            scope.launch {
                try {
                    val count = withContext(Dispatchers.IO) {
                        val prepared = diagnoseMailSettingsPreflight(snapshot, outgoing = false) {
                            val validated = snapshot.validated()
                            val password = selectMailPasswordWithDiagnostics(snapshot, outgoing = false, entered = enteredSecret) { MailAccountStore.password(context, validated) }
                            password.takeIf { it.isNotEmpty() }?.let { validated to it }
                        } ?: return@withContext null
                        MailImapRepository.testIncomingConnection(prepared.first, prepared.second)
                    }
                    status = if (count == null) "Wpisz hasło lub hasło aplikacji. Nie rozpoczęto połączenia."
                        else "Połączenie działa. Liczba wiadomości w INBOX: $count. Nie zmieniono wiadomości ani ustawień."
                } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                catch (failure: Exception) {
                    val protocol = when {
                        snapshot.imapHost.isBlank() -> DiagnosticProtocol.POP3_TLS
                        snapshot.imapPort.toIntOrNull() == 143 -> DiagnosticProtocol.IMAP_STARTTLS
                        else -> DiagnosticProtocol.IMAP_TLS
                    }
                    status = mailAuthenticationFailureMessage(protocol, failure)
                }
                finally { busy = false }
            }
        }) { Text("Sprawdź połączenie z pocztą") }
        OutlinedButton(enabled = ready && !busy && config.smtpHost.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
            val snapshot = config
            val enteredSecret = secret
            busy = true
            status = "Sprawdzanie połączenia SMTP…"
            scope.launch {
                try {
                    val tested = withContext(Dispatchers.IO) {
                        val prepared = diagnoseMailSettingsPreflight(snapshot, outgoing = true) {
                            val validated = snapshot.validated()
                            val password = selectMailPasswordWithDiagnostics(snapshot, outgoing = true, entered = enteredSecret) {
                                val saved = MailAccountStore.load(context)
                                if (saved != null && sameSmtpEndpoint(saved, validated))
                                    MailAccountStore.password(context, validated).orEmpty() else ""
                            }
                            password.takeIf { it.isNotEmpty() }?.let { validated to it }
                        }
                        if (prepared == null) false else {
                            testSmtpConnection(prepared.first, prepared.second)
                            true
                        }
                    }
                    status = if (tested) "SMTP: połączenie i logowanie działają. Nie wysłano wiadomości."
                        else "SMTP: wpisz hasło aplikacji. Zapisane hasło jest używane tylko dla niezmienionego konta i serwera."
                } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                catch (failure: Exception) {
                    val protocol = if (snapshot.smtpStartTls) DiagnosticProtocol.SMTP_STARTTLS else DiagnosticProtocol.SMTP_TLS
                    status = "SMTP: " + mailAuthenticationFailureMessage(protocol, failure)
                }
                finally { busy = false }
            }
        }) { Text("Sprawdź połączenie SMTP (bez wysyłania)") }
        Button(enabled = ready && !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            val snapshot = config
            val prefs = background
            val enteredSecret = secret
            busy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val validated = snapshot.validated()
                        MailAccountStore.save(context, validated, enteredSecret)
                        MailBackgroundSettings.save(context, validated, prefs)
                    }
                    secret = ""
                    status = "Zapisano szyfrowaną konfigurację konta."
                } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                catch (failure: Exception) { status = failure.message ?: "Nie udało się zapisać ustawień." }
                finally { busy = false }
            }
        }) { Text("Zapisz ustawienia") }
        if (status.isNotBlank()) Text(status)
    }
}

