// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

private fun StoredDiagnosticEvent.displayLine(): String = DiagnosticEvent(
    identity.sequence, timestampMillis, level, component, protocol, stage, outcome, auth,
    port, elapsedMillis, error, httpStatus, operationId = operationId,
    network = network, llmMetrics = llmMetrics, memorySample = memorySample
).reportLine()

@Composable
internal fun DiagnosticHistoryPanel(level: DiagnosticLevel) {
    val state by DiagnosticHistoryRuntime.state.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    Text("Szyfrowana historia diagnostyczna", style = MaterialTheme.typography.titleSmall)
    Text("Domyślnie wyłączona po każdym uruchomieniu. Osobna zgoda obejmuje odczyt zapisanej historii i nowe DEBUG/ERROR, nie wcześniejsze zdarzenia bieżącego procesu. Zapis partiami do prywatnego katalogu: do 2000 zdarzeń, 2 MiB i 7 dni (retencja przy odczycie/zapisie). Nie jest pełną historią ani kopią dokumentów.",
        style = MaterialTheme.typography.bodySmall)
    if (state.cleared) Text("Zapisana historia została usunięta.", style = MaterialTheme.typography.bodySmall)
    if (state.failed) Text("Nie ukończono operacji magazynu. Utrwalanie jest wyłączone; bieżący rejestr działa niezależnie.",
        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    OutlinedButton(modifier = Modifier.fillMaxWidth().testTag("diagnostics-history-enable"),
        enabled = !state.busy && (state.enabled || developerDiagnosticsEnabled(level)),
        onClick = {
            if (state.enabled) DiagnosticHistoryRuntime.disable() else DiagnosticHistoryRuntime.enable()
        }) {
        Text(if (state.busy) "Operacja w toku…" else if (state.enabled) "Wyłącz historię na dysku"
            else "Włącz historię i odczytaj zapisane dane")
    }
    if (state.enabled) {
        Text("Zapisane zdarzenia: ${state.events.size}. Pominięte przez retencję w tej sesji: ${state.discardedByRetention}. Możliwe pominięcia między migawkami.",
            style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Ukryj zapisaną historię" else "Pokaż zapisaną historię") }
        if (expanded) {
            Text("Ostatnie 30 zachowanych wpisów, UTC; identyfikatory operacji są lokalne dla sesji.",
                style = MaterialTheme.typography.bodySmall)
            state.events.takeLast(30).asReversed().forEach { event ->
                key(event.identity) {
                    Text(DiagnosticHistoryRuntime.sessionLabel(event), style = MaterialTheme.typography.labelSmall)
                    Text(event.displayLine(), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    TextButton(enabled = !state.busy, modifier = Modifier.testTag("diagnostics-history-clear"),
        onClick = { confirmClear = true }) { Text("Usuń zapisaną historię") }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text("Usunąć zapisaną historię?") },
        text = { Text("Zatrzyma utrwalanie i usunie plik historii, bez usuwania bieżącego bufora. Nie oznacza fizycznego wymazania pamięci flash.") },
        confirmButton = {
            TextButton(onClick = { confirmClear = false; DiagnosticHistoryRuntime.clear(true) }) { Text("Usuń") }
        },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Anuluj") } }
    )
}
