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
internal fun diagnosticNotificationEvents(state: DiagnosticState): List<DiagnosticEvent> =
    if (!developerDiagnosticsEnabled(state.level)) emptyList()
    else state.events.filter { it.level == DiagnosticLevel.DEBUG || it.level == DiagnosticLevel.ERROR }
        .asReversed()

@Composable
internal fun DiagnosticNotificationFeed(log: DiagnosticBuffer = AppDiagnostics.log) {
    val state by log.state.collectAsState()
    if (!developerDiagnosticsEnabled(state.level)) return
    val entries = remember(state) { diagnosticNotificationEvents(state) }
    val clipboard = LocalClipboardManager.current
    var showOnlyErrors by remember { mutableStateOf(false) }
    var limit by remember { mutableIntStateOf(30) }
    val visible = remember(entries, showOnlyErrors) {
        if (showOnlyErrors) entries.filter { it.level == DiagnosticLevel.ERROR } else entries
    }
    Column(Modifier.fillMaxWidth().testTag("developer-notification-feed"),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Powiadomienia diagnostyczne", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Tryb programisty — DEBUG i ERROR, wszystkie moduły. Lokalny rejestr bieżącej sesji (do 300 zdarzeń); nie są to wiadomości zewnętrzne ani przypomnienia. Restart procesu usuwa historię.",
            style = MaterialTheme.typography.bodySmall)
        Text("DEBUG: ${entries.count { it.level == DiagnosticLevel.DEBUG }} · ERROR: ${entries.count { it.level == DiagnosticLevel.ERROR }}",
            style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth()) {
            FilterChip(selected = !showOnlyErrors, onClick = { showOnlyErrors = false; limit = 30 },
                label = { Text("Wszystkie") })
            Spacer(Modifier.width(8.dp))
            FilterChip(selected = showOnlyErrors, onClick = { showOnlyErrors = true; limit = 30 },
                label = { Text("Tylko błędy") })
        }
        OutlinedButton(enabled = visible.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
            clipboard.setText(AnnotatedString(diagnosticReport(visible.asReversed())))
        }) { Text("Kopiuj powiadomienia diagnostyczne (${visible.size})") }
        if (visible.isEmpty()) Text("Brak powiadomień diagnostycznych.")
        visible.take(limit).forEach { event ->
            key(event.sequence) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${event.level} · ${event.component.name} · ${event.stage.name}",
                            fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium,
                            color = if (event.level == DiagnosticLevel.ERROR) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(event.reportLine(), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (visible.size > limit) OutlinedButton(onClick = { limit = (limit + 30).coerceAtMost(visible.size) },
            modifier = Modifier.fillMaxWidth()) { Text("Pokaż więcej (${visible.size - limit})") }
    }
}
