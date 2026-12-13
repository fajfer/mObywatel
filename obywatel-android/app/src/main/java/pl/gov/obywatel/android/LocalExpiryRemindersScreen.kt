// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun LocalExpiryRemindersScreen(
    onBack: () -> Unit,
    onOpenModule: ((DiagnosticModuleDestination) -> Unit)? = null
) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(LocalExpiryReminderScheduler.isEnabled(context)) }
    var entries by remember { mutableStateOf<List<LocalExpiryEntry>?>(null) }
    var message by remember { mutableStateOf("") }

    fun applyEnabled(value: Boolean) {
        runCatching { LocalExpiryReminderScheduler.setEnabled(context, value) }
            .onSuccess {
                enabled = value
                message = if (value) "Włączono lokalne przypomnienia." else "Wyłączono lokalne przypomnienia."
            }
            .onFailure {
                enabled = LocalExpiryReminderScheduler.isEnabled(context)
                message = "Nie udało się zmienić ustawienia. Sprawdź uprawnienia powiadomień."
            }
    }

    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) applyEnabled(true) else message = "Brak zgody na powiadomienia systemowe."
    }

    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            runCatching { LocalExpiryReminderPlanner.entries(DemoIdentityStore.loadStrict(context), LocalDate.now()) }
        }
        result.onSuccess { entries = it }.onFailure {
            entries = null
            message = "Nie udało się odczytać lokalnego profilu."
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹ Powrót") }
        Text("Terminy i powiadomienia", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        DiagnosticNotificationFeed(onOpenModule = onOpenModule)
        CollapsibleGraphicSettingsSection("Historia powiadomień") { NotificationInboxPanel() }
        CollapsibleGraphicSettingsSection("Ustawienia powiadomień i przypomnień") {
        Text("Daty pochodzą z lokalnie zapisanych pól, nie z rejestrów wystawców. Lista nie potwierdza ważności ani autentyczności dokumentów.",
            style = MaterialTheme.typography.bodyMedium)
        MoreTileSurface {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Przypomnienia lokalne", fontWeight = FontWeight.SemiBold)
                    Text("Okna: 90, 30, 7 i 1 dzień. Kontrola okresowa, bez gwarancji dokładnej godziny.",
                        style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = enabled, modifier = Modifier.semantics { contentDescription = "Przypomnienia lokalne" }, onCheckedChange = { value ->
                    if (value && Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else applyEnabled(value)
                })
            }
        }
        Text("Powiadomienia nie zawierają nazw dokumentów, dat, numerów ani danych osobowych.",
            style = MaterialTheme.typography.bodySmall)
        if (!LocalExpiryReminderScheduler.canNotify(context)) {
            Text("Powiadomienia systemowe są niedostępne lub wyłączone.", color = MaterialTheme.colorScheme.error)
            TextButton(onClick = {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                }.onFailure { message = "Otwórz ustawienia powiadomień ręcznie." }
            }) { Text("Ustawienia systemowe") }
        }
        if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall)
        }
        CollapsibleGraphicSettingsSection("Terminy dokumentów") {
        val current = entries
        if (current == null) {
            Text(if (message.isEmpty()) "Odczytywanie terminów…" else "Terminy nie są obecnie dostępne.")
        } else if (current.isEmpty()) {
            Text("Brak rozpoznanych dat kalendarzowych w obsługiwanych polach profilu.")
        } else {
            val formatter = DateTimeFormatter.ofPattern("dd.MM.uuuu")
            current.forEach { entry ->
                MoreTileSurface {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(entry.label, fontWeight = FontWeight.SemiBold)
                        Text(entry.date.format(formatter))
                        Text(when {
                            entry.daysRemaining < 0 -> "Data minęła"
                            entry.daysRemaining == 0L -> "Termin dzisiaj"
                            else -> "Pozostało dni: ${entry.daysRemaining}"
                        }, color = if (entry.daysRemaining <= 7) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        }
    }
}

// Encrypted content is shown only within the application, not on the lock screen.
@Composable
private fun NotificationInboxPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var records by remember { mutableStateOf<List<InboxEntry>>(emptyList()) }
    var filter by remember { mutableStateOf<InboxCategory?>(null) }
    var onlyUnread by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("60") }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var notificationPermission by remember { mutableStateOf(Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) }
    val requestInboxPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationPermission = granted
        status = if (granted) "Zezwolono na powiadomienia systemowe." else "Przypomnienia nadal będą dostępne w skrzynce."
    }

    fun action(block: () -> Unit = {}) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                records = withContext(Dispatchers.IO) {
                    block()
                    // Reconcile overdue reminders when Android deferred the worker.
                    val now = System.currentTimeMillis()
                    AppNotificationInbox.list(context).filter { it.dueAt?.let { due -> due <= now } == true }
                        .forEach { AppNotificationInbox.markDue(context, it.id, now) }
                    AppNotificationInbox.list(context)
                }
                status = ""
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (_: Exception) { status = "Nie udało się wykonać operacji na skrzynce." }
            finally { busy = false }
        }
    }
    LaunchedEffect(Unit) { action() }
    Text("Skrzynka powiadomień", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Text("Nieprzeczytane: ${records.count { !it.read && it.dueAt == null }}. Wiadomości zewnętrzne wymagają aktywnego, uwierzytelnionego połączenia.")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = onlyUnread, onCheckedChange = { onlyUnread = it })
        Text("Tylko nieprzeczytane", modifier = Modifier.weight(1f))
        TextButton(onClick = { action() }, enabled = !busy) { Text("Odśwież") }
    }
    var categoryMenu by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { categoryMenu = true }, modifier = Modifier.fillMaxWidth()) { Text(filter?.label ?: "Wszystkie powiadomienia") }
        DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
            DropdownMenuItem(text = { Text("Wszystkie") }, onClick = { filter = null; categoryMenu = false })
            InboxCategory.entries.forEach { category ->
                DropdownMenuItem(text = { Text(category.label) }, onClick = { filter = category; categoryMenu = false })
            }
        }
    }
    CollapsibleGraphicSettingsSection("Dodaj przypomnienie") {
            if (!notificationPermission && Build.VERSION.SDK_INT >= 33) {
                OutlinedButton(onClick = { requestInboxPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier.fillMaxWidth()) { Text("Zezwól na powiadomienia systemowe") }
            }
            OutlinedTextField(title, { if (it.length <= 120) title = it }, label = { Text("Treść przypomnienia") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(minutes, { if (it.length <= 6 && it.all { c -> c in '0'..'9' }) minutes = it },
                label = { Text("Za ile minut (1–525600)") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
            val delay = minutes.toLongOrNull()?.takeIf { it in 1..525600 }
            Button(enabled = !busy && title.isNotBlank() && delay != null, onClick = {
                val label = title.trim()
                val due = System.currentTimeMillis() + requireNotNull(delay) * 60_000
                action {
                    val id = AppNotificationInbox.add(context, InboxCategory.REMINDER, label, "", due)
                    try { InboxReminderScheduler.schedule(context, id, due) }
                    catch (failure: Exception) { AppNotificationInbox.remove(context, id); throw failure }
                }
                title = ""
            }, modifier = Modifier.fillMaxWidth()) { Text("Zapisz przypomnienie") }
            Text("Android może opóźnić dostarczenie. Powiadomienia systemowe wymagają zezwolenia w ustawieniach urządzenia.", style = MaterialTheme.typography.bodySmall)
    }
    val shown = records.filter { (filter == null || it.category == filter) && (!onlyUnread || (!it.read && it.dueAt == null)) }
    if (shown.isEmpty()) Text("Brak wpisów w tej kategorii.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    val formatter = remember { java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale("pl", "PL")) }
    shown.forEach { entry ->
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(entry.category.label, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(if (entry.dueAt != null) "Zaplanowano: ${formatter.format(java.util.Date(entry.dueAt))}"
                    else "${formatter.format(java.util.Date(entry.createdAt))} • ${if (entry.read) "Przeczytane" else "Nowe"}",
                    style = MaterialTheme.typography.bodySmall)
                if (entry.body.isNotBlank()) Text(entry.body)
                Row {
                    if (!entry.read && entry.dueAt == null) TextButton(enabled = !busy, onClick = { action { AppNotificationInbox.markRead(context, entry.id) } }) { Text("Oznacz przeczytane") }
                    TextButton(enabled = !busy, onClick = { action {
                        InboxReminderScheduler.cancel(context, entry.id)
                        AppNotificationInbox.remove(context, entry.id)
                    } }) { Text(if (entry.dueAt != null) "Anuluj przypomnienie" else "Usuń") }
                }
            }
        }
    }
    if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.error)
}

/** Dashboard inbox: delivered entries only, without configuration or deletion actions. */
@Composable
internal fun RecentNotificationsScreen(
    onBack: () -> Unit,
    onOpenModule: ((DiagnosticModuleDestination) -> Unit)? = null
) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf<List<InboxEntry>?>(null) }
    var error by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(refresh) {
        try {
            entries = withContext(Dispatchers.IO) {
                val now = System.currentTimeMillis()
                AppNotificationInbox.list(context).filter { it.dueAt?.let { due -> due <= now } == true }
                    .forEach { AppNotificationInbox.markDue(context, it.id, now) }
                AppNotificationInbox.list(context).filter { it.dueAt == null }.take(10)
            }
            error = false
        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (_: Exception) { error = true }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Powrót") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { refresh++ }) { Text("Odśwież") }
        }
        Text("Ostatnie powiadomienia", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        DiagnosticNotificationFeed(onOpenModule = onOpenModule)
        if (error) Text("Nie udało się odczytać powiadomień.", color = MaterialTheme.colorScheme.error)
        else if (entries == null) Text("Odczytywanie…")
        else if (entries.orEmpty().isEmpty()) Text("Brak ostatnich powiadomień.")
        val formatter = remember { java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale("pl", "PL")) }
        entries.orEmpty().forEach { entry ->
            MoreTileSurface {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(entry.title, fontWeight = FontWeight.SemiBold)
                    Text(entry.category.label + " • " + formatter.format(java.util.Date(entry.createdAt)),
                        style = MaterialTheme.typography.bodySmall)
                    if (entry.body.isNotBlank()) Text(entry.body)
                }
            }
        }
    }
}
