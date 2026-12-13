// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
internal fun DiagnosticRepeatedErrorPanel(events: List<DiagnosticEvent>) {
    var expanded by remember { mutableStateOf(false) }
    val repeated = remember(events) {
        groupRepeatedDiagnosticErrors(events).filter { it.count > 1 }
    }
    if (repeated.isEmpty()) return
    TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()
        .testTag("notification-repeated-errors")) {
        Text(if (expanded) "Ukryj powtórzenia" else "Powtarzające się błędy: ${repeated.size} grup")
    }
    if (expanded) {
        Text("Identyczne metadane nie potwierdzają tej samej przyczyny. Pełne zdarzenia pozostają w rejestrze.",
            style = MaterialTheme.typography.bodySmall)
        repeated.take(30).forEach { group ->
            val event = group.events.first()
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${event.component} · ${event.protocol} · ${event.stage} · ${event.error?.name ?: "NIEOKREŚLONY"}",
                        style = MaterialTheme.typography.labelMedium)
                    Text("Liczba: ${group.count}", style = MaterialTheme.typography.bodySmall)
                    Text("Pierwsze: ${diagnosticLocalTimestamp(group.firstObservedMillis)}",
                        style = MaterialTheme.typography.bodySmall)
                    Text("Ostatnie: ${diagnosticLocalTimestamp(group.lastObservedMillis)}",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (repeated.size > 30) Text("Pozostałe grupy: ${repeated.size - 30}. Pełne dane są dostępne w raporcie.",
            style = MaterialTheme.typography.bodySmall)
    }
}
