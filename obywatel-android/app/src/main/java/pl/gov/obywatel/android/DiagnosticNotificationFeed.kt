// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** The persisted diagnostic level is the existing developer-mode preference. */
internal fun developerDiagnosticsEnabled(level: DiagnosticLevel): Boolean =
    level == DiagnosticLevel.DEBUG || level == DiagnosticLevel.VERBOSE

/** Live projection of the bounded, already sanitized diagnostic buffer.
 * No disk write, second producer, notification recursion or eviction of reminders. */
internal fun diagnosticNotificationEvents(
    state: DiagnosticState,
    includeVerbose: Boolean = false,
    component: DiagnosticComponent? = null,
    level: DiagnosticLevel? = null,
    outcome: DiagnosticOutcome? = null,
    unreadOnly: Boolean = false,
    protocol: DiagnosticProtocol? = null,
    stage: DiagnosticStage? = null,
    error: DiagnosticError? = null,
    query: String = "",
    sort: NotificationDiagnosticSort = NotificationDiagnosticSort.NEWEST
): List<DiagnosticEvent> =
    if (!developerDiagnosticsEnabled(state.level)) emptyList()
    else filterDiagnosticEvents(
        (state.notificationEvents + if (includeVerbose && state.level == DiagnosticLevel.VERBOSE)
            state.events.filter { it.level == DiagnosticLevel.VERBOSE } else emptyList()),
        component = component, level = level, outcome = outcome, stage = stage
    ).filter { !unreadOnly || (it.level != DiagnosticLevel.VERBOSE && it.sequence > state.acknowledgedNotificationSequence) }
        .filter { (protocol == null || it.protocol == protocol) && (error == null || it.error == error) }
        .filter { query.isBlank() || it.reportLine().contains(query.trim(), ignoreCase = true) }
        .sortedWith(when (sort) {
            NotificationDiagnosticSort.NEWEST -> compareByDescending<DiagnosticEvent> { it.sequence }
            NotificationDiagnosticSort.OLDEST -> compareBy<DiagnosticEvent> { it.sequence }
            NotificationDiagnosticSort.IMPORTANCE -> compareBy<DiagnosticEvent> { it.level.ordinal }.thenByDescending { it.sequence }
            NotificationDiagnosticSort.MODULE -> compareBy<DiagnosticEvent> { it.component.name }.thenByDescending { it.sequence }
        })

internal enum class NotificationDiagnosticSort(val label: String) {
    NEWEST("Najnowsze"), OLDEST("Najstarsze"), IMPORTANCE("Ważność"), MODULE("Moduł")
}

internal fun unreadDiagnosticCount(state: DiagnosticState): Int =
    if (!developerDiagnosticsEnabled(state.level)) 0 else state.notificationEvents.count {
        it.sequence > state.acknowledgedNotificationSequence
    }

@Composable
internal fun DiagnosticNotificationFeed(
    log: DiagnosticBuffer = AppDiagnostics.log,
    onOpenModule: ((DiagnosticModuleDestination) -> Unit)? = null
) {
    val state by log.state.collectAsState()
    if (!developerDiagnosticsEnabled(state.level)) return
    val clipboard = LocalClipboardManager.current
    var includeVerbose by remember { mutableStateOf(false) }
    var component by remember { mutableStateOf<DiagnosticComponent?>(null) }
    var selectedLevel by remember { mutableStateOf<DiagnosticLevel?>(null) }
    var outcome by remember { mutableStateOf<DiagnosticOutcome?>(null) }
    var unreadOnly by remember { mutableStateOf(false) }
    var limit by remember { mutableIntStateOf(30) }
    var groupByOperation by remember { mutableStateOf(false) }
    var advanced by remember { mutableStateOf(false) }
    var protocol by remember { mutableStateOf<DiagnosticProtocol?>(null) }
    var stage by remember { mutableStateOf<DiagnosticStage?>(null) }
    var error by remember { mutableStateOf<DiagnosticError?>(null) }
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(NotificationDiagnosticSort.NEWEST) }
    val verboseVisible = includeVerbose && state.level == DiagnosticLevel.VERBOSE
    val entries = remember(state, verboseVisible) { diagnosticNotificationEvents(state, verboseVisible) }
    val effectiveLevel = selectedLevel.takeUnless { it == DiagnosticLevel.VERBOSE && !verboseVisible }
    val visible = remember(state, verboseVisible, component, effectiveLevel, outcome, unreadOnly, protocol, stage, error, query, sort) {
        diagnosticNotificationEvents(state, verboseVisible, component, effectiveLevel, outcome, unreadOnly,
            protocol, stage, error, query, sort)
    }
    val unread = remember(state) { diagnosticNotificationEvents(state, unreadOnly = true) }
    val allNotifications = remember(state) { diagnosticNotificationEvents(state) }
    Column(Modifier.fillMaxWidth().testTag("developer-notification-feed"),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Powiadomienia diagnostyczne", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Tryb programisty — DEBUG i ERROR, wszystkie moduły. Osobny bufor do ${state.notificationCapacity} komunikatów DEBUG/ERROR bieżącej sesji, także z pracy w tle w głównym procesie. VERBOSE nie wypiera tych komunikatów. Restart procesu usuwa bieżący bufor; opcjonalna szyfrowana historia jest dostępna osobno w ustawieniach diagnostyki.",
            style = MaterialTheme.typography.bodySmall)
        Text("DEBUG: ${entries.count { it.level == DiagnosticLevel.DEBUG }} · ERROR: ${entries.count { it.level == DiagnosticLevel.ERROR }}",
            style = MaterialTheme.typography.bodySmall)
        Text("Nowe: ${unread.size} · nowe ERROR: ${unread.count { it.level == DiagnosticLevel.ERROR }}", style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Checkbox(checked = unreadOnly, onCheckedChange = { unreadOnly = it; limit = 30 },
                modifier = Modifier.testTag("notification-unread-filter"))
            Text("Tylko nowe DEBUG i ERROR")
        }
        OutlinedButton(enabled = unread.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
            allNotifications.firstOrNull()?.let { log.acknowledgeNotifications(it.sequence) }
        }) { Text("Oznacz wszystkie jako przeczytane") }
        if (state.evictedNotificationEvents > 0) Text(
            "Limit powiadomień: usunięto ${state.evictedNotificationEvents} starszych DEBUG/ERROR. Raport nie jest pełną historią.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        if (state.level == DiagnosticLevel.VERBOSE) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = includeVerbose, onCheckedChange = {
                    includeVerbose = it; limit = 30
                    if (!it && selectedLevel == DiagnosticLevel.VERBOSE) selectedLevel = null
                }, modifier = Modifier.testTag("notification-include-verbose"))
                Text("Pokaż również VERBOSE (${state.events.count { it.level == DiagnosticLevel.VERBOSE }})")
            }
        }
        DiagnosticFilterMenu("Moduł", component, DiagnosticComponent.entries.toList(), { it.name },
            "notification-component-filter") { component = it; limit = 30 }
        DiagnosticFilterMenu("Poziom", effectiveLevel,
            listOf(DiagnosticLevel.DEBUG, DiagnosticLevel.ERROR) + if (verboseVisible) listOf(DiagnosticLevel.VERBOSE) else emptyList(),
            { it.name }, "notification-level-filter") { selectedLevel = it; limit = 30 }
        DiagnosticFilterMenu("Wynik", outcome, DiagnosticOutcome.entries.toList(), { it.name },
            "notification-outcome-filter") { outcome = it; limit = 30 }
        TextButton(onClick = { advanced = !advanced }) { Text(if (advanced) "Ukryj dodatkowe filtry" else "Dodatkowe filtry i sortowanie") }
        if (advanced) {
            DiagnosticFilterMenu("Protokół", protocol, DiagnosticProtocol.entries.toList(), { it.name },
                "notification-protocol-filter") { protocol = it; limit = 30 }
            DiagnosticFilterMenu("Etap", stage, DiagnosticStage.entries.toList(), { it.name },
                "notification-stage-filter") { stage = it; limit = 30 }
            DiagnosticFilterMenu("Kategoria błędu", error, DiagnosticError.entries.toList(), { it.name },
                "notification-error-filter") { error = it; limit = 30 }
            OutlinedTextField(value = query, onValueChange = { query = it.take(128); limit = 30 },
                label = { Text("Szukaj w raporcie") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("notification-search"))
            DiagnosticFilterMenu("Sortowanie", sort, NotificationDiagnosticSort.entries.toList(), { it.label },
                "notification-sort") { sort = it ?: NotificationDiagnosticSort.NEWEST; limit = 30 }
        }
        Text("Widoczne: ${visible.size} / ${entries.size}", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { component = null; selectedLevel = null; outcome = null; includeVerbose = false; unreadOnly = false; protocol = null; stage = null; error = null; query = ""; sort = NotificationDiagnosticSort.NEWEST; limit = 30 }) {
            Text("Przywróć wszystkie DEBUG i ERROR")
        }
        OutlinedButton(enabled = visible.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
            clipboard.setText(AnnotatedString(diagnosticReport(visible.sortedBy { it.sequence })))
        }) { Text("Kopiuj powiadomienia diagnostyczne (${visible.size})") }
        OutlinedButton(enabled = allNotifications.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
            clipboard.setText(AnnotatedString(diagnosticReport(allNotifications.asReversed())))
        }) { Text("Kopiuj wszystkie DEBUG i ERROR (${allNotifications.size})") }
        DiagnosticExportPanel(visible, allNotifications, state.evictedEvents, state.evictedNotificationEvents)
        DiagnosticRepeatedErrorPanel(visible)
        DiagnosticObservationPanel(state)
        if (visible.isEmpty()) Text("Brak powiadomień diagnostycznych.")
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Checkbox(checked = groupByOperation, onCheckedChange = { groupByOperation = it },
                modifier = Modifier.testTag("notification-group-operation"))
            Text("Grupuj widoczne komunikaty według operacji")
        }
        val groups = remember(visible, limit, groupByOperation) {
            groupDiagnosticNotifications(visible.take(limit), groupByOperation)
        }
        groups.forEach { group ->
            key(group.events.first().sequence) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        group.operationId?.let {
                            Text("Operacja $it · ${group.events.size} zdarzeń",
                                fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        }
                        group.events.forEachIndexed { index, event ->
                            if (index > 0) HorizontalDivider()
                            Text("${event.level} · ${event.component.name} · ${event.stage.name}",
                                fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium,
                                color = if (event.level == DiagnosticLevel.ERROR) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                            if (event.level != DiagnosticLevel.VERBOSE && event.sequence > state.acknowledgedNotificationSequence)
                                Text("Nowe", style = MaterialTheme.typography.labelSmall)
                            Text(diagnosticLocalDisplayLine(event), style = MaterialTheme.typography.bodySmall)
                            if (event.outcome == DiagnosticOutcome.ERROR) {
                                Text(diagnosticRemediationHint(event.error), style = MaterialTheme.typography.bodySmall)
                            }
                            val destination = diagnosticModuleDestination(event.component)
                            if (destination != null && onOpenModule != null) {
                                TextButton(onClick = { onOpenModule(destination) }) { Text(destination.label) }
                            }
                        }
                    }
                }
            }
        }
        if (visible.size > limit) OutlinedButton(onClick = { limit = (limit + 30).coerceAtMost(visible.size) },
            modifier = Modifier.fillMaxWidth()) { Text("Pokaż więcej (${visible.size - limit})") }
    }
}
