// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun NextcloudSettingsScreen(embedded: Boolean = false, onBack: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var account by remember { mutableStateOf<NextcloudAccount?>(null) }
    var server by remember { mutableStateOf("") }
    var login by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var module by remember { mutableStateOf<NextcloudModule?>(null) }
    var items by remember { mutableStateOf<List<NextcloudItem>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    var storageError by remember { mutableStateOf(false) }
    fun operation(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        status = ""
        scope.launch {
            try { block() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { status = "Operacja nie powiodła się. Sprawdź HTTPS, adres, hasło aplikacyjne i dostępność modułu." }
            finally { busy = false }
        }
    }
    LaunchedEffect(Unit) {
        try {
            account = withContext(Dispatchers.IO) { NextcloudAccountStore.load(context) }
            server = account?.server.orEmpty()
            login = account?.login.orEmpty()
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { storageError = true; status = "Nie można odczytać zaszyfrowanej konfiguracji." }
        finally { loaded = true }
    }
    fun back() {
        if (busy) return
        if (module != null) { module = null; items = emptyList(); status = "" } else onBack()
    }
    BackHandler(enabled = !embedded) { back() }
    Column(if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!embedded) TextButton(onClick = { back() }, enabled = !busy) { Text("‹ Powrót") }
        Text("Ustawienia serwera Nextcloud", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (!loaded || busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        NextcloudOperationStatus(status)
        CollapsibleGraphicSettingsSection("Połączenie z własnym serwerem") {
            if (module != null) Text("Zwiń moduł przed zmianą połączenia.") else {
                    OutlinedTextField(server, { if (it.length <= 2048) server = it }, label = { Text("Adres HTTPS Nextcloud") },
                        modifier = Modifier.fillMaxWidth(), enabled = loaded && !busy, singleLine = true)
                    OutlinedTextField(login, { if (it.length <= 256) login = it }, label = { Text("Nazwa użytkownika") },
                        modifier = Modifier.fillMaxWidth(), enabled = loaded && !busy, singleLine = true)
                    OutlinedTextField(secret, { if (it.length <= 512) secret = it }, label = { Text("Hasło aplikacyjne Nextcloud") },
                        modifier = Modifier.fillMaxWidth(), enabled = loaded && !busy, singleLine = true,
                        visualTransformation = PasswordVisualTransformation())
                    Text("Utwórz osobne hasło aplikacyjne w ustawieniach bezpieczeństwa Nextcloud. Nie wpisuj głównego hasła. Zapis szyfrowany; nie jest udostępniany AI ani AutoPilotowi.")
                    Button(enabled = loaded && !busy && !storageError && secret.isNotBlank() && login.isNotBlank() && server.isNotBlank(),
                        onClick = {
                            val address = server.trim(); val user = login.trim(); val token = secret
                            secret = ""
                            operation {
                                val candidate = NextcloudAccount(address, user, token)
                                withContext(Dispatchers.IO) {
                                    NextcloudClient(candidate).test()
                                    NextcloudAccountStore.save(context, candidate)
                                }
                                account = candidate
                                status = "Połączenie zweryfikowane i zapisane."
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Sprawdź połączenie i zapisz") }
                    if (account != null) {
                        OutlinedButton(enabled = !busy, onClick = {
                            val saved = account ?: return@OutlinedButton
                            operation {
                                withContext(Dispatchers.IO) { NextcloudClient(saved).test() }
                                status = "Serwer potwierdził sesję."
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Test zapisanego połączenia") }
                        TextButton(enabled = !busy, onClick = {
                            operation {
                                withContext(Dispatchers.IO) { NextcloudAccountStore.clear(context) }
                                account = null; secret = ""; login = ""; server = ""
                                status = "Usunięto konfigurację lokalną. Unieważnij hasło aplikacyjne także na serwerze."
                            }
                        }) { Text("Rozłącz i usuń dane połączenia") }
                    }
            }
            }

        CollapsibleGraphicSettingsSection("Moduły Nextcloud") {
            NextcloudModule.entries.forEach { selected ->
                key(selected.name) {
                    InlineMenuEntry(selected.title, selected.protocol, "nextcloud-module-${selected.name}",
                        expandedState = module == selected, enabled = !busy,
                        onExpandedChange = { expanded ->
                            module = if (expanded) selected else null
                            items = emptyList()
                            status = ""
                        }) {
                        Column(Modifier.fillMaxWidth().testTag("nextcloud-detail-${selected.name}"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Protokół: ${selected.protocol}", style = MaterialTheme.typography.bodySmall)
                            val saved = account
                            if (saved == null) Text("Najpierw skonfiguruj i zapisz połączenie z serwerem.")
                            else {
                                OutlinedButton(enabled = !busy, onClick = {
                                    runCatching { uriHandler.openUri(NextcloudUrls.web(NextcloudUrls.base(saved.server), selected).toString()) }
                                        .onFailure { status = "Nie udało się otworzyć modułu w przeglądarce." }
                                }, modifier = Modifier.fillMaxWidth()) { Text("Otwórz moduł Nextcloud w przeglądarce") }
                                if (selected == NextcloudModule.TABLES) {
                                    NextcloudTablesPanel(saved)
                                } else if (selected != NextcloudModule.PASSWORDS) {
                                    Button(enabled = !busy, onClick = {
                                        items = emptyList()
                                        operation {
                                            items = withContext(Dispatchers.IO) {
                                                val client = NextcloudClient(saved)
                                                when (selected) {
                                                    NextcloudModule.FILES -> client.files()
                                                    NextcloudModule.NOTES -> client.notes()
                                                    NextcloudModule.CALENDAR, NextcloudModule.TASKS -> client.calendars()
                                                    else -> emptyList()
                                                }
                                            }
                                            status = "Odczytano ${items.size} pozycji (maksymalnie 200)."
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (selected == NextcloudModule.CALENDAR || selected == NextcloudModule.TASKS)
                                            "Pobierz kolekcje CalDAV" else "Pobierz listę")
                                    }
                                    items.forEach { item ->
                                        Card(Modifier.fillMaxWidth()) {
                                            Column(Modifier.padding(16.dp)) {
                                                Text(item.label, fontWeight = FontWeight.Bold)
                                                if (item.detail.isNotBlank()) Text(item.detail, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                            when (selected) {
                                NextcloudModule.PASSWORDS -> Text("Własny magazyn haseł otwiera się w przeglądarce. Natywny adapter sesji, odblokowania i szyfrowania Passwords wymaga dalszej implementacji. Hasła nie są pobierane do AI, schowka ani powiadomień.")
                                NextcloudModule.FILES -> Text("Pierwszy etap: odczyt listy głównego katalogu WebDAV. Nawigacja folderów, pobieranie i zapisywanie plików wymagają dalszego wdrożenia.")
                                NextcloudModule.TABLES -> Text("Odczyt tabel i wierszy, edycja tekstu, liczb, dat, godzin i pól logicznych. Złożone typy pól edytuj w module WWW.")
                                NextcloudModule.NOTES -> Text("Pierwszy etap: lista tytułów i kategorii. Edycja treści, wersjonowanie oraz synchronizacja wymagają dalszego wdrożenia.")
                                NextcloudModule.CALENDAR, NextcloudModule.TASKS -> {
                                    Text("Pierwszy etap: odczyt kolekcji CalDAV. Import zdarzeń i zadań, cykliczność oraz synchronizacja wymagają dalszego wdrożenia.")
                                    CollapsibleGraphicSettingsSection("Termin urzędowy – przypomnienie") { OfficialDeadlinePanel() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Announce completed operations and failures without interrupting ongoing speech. */
@Composable
internal fun NextcloudOperationStatus(status: String) {
    if (status.isNotBlank()) {
        Text(status, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium)
    }
}
