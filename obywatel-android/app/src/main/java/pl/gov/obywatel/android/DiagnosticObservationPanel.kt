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
internal fun DiagnosticObservationPanel(state: DiagnosticState) {
    var expanded by remember { mutableStateOf(false) }
    val report = remember(state) { observeDiagnosticStages(state) }
    TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()
        .testTag("notification-stage-observations")) {
        Text(if (expanded) "Ukryj obserwację etapów" else "Etapy bez późniejszego wyniku: ${report.unresolvedStages.size}")
    }
    if (!expanded) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Brak późniejszego wyniku dla etapu nie dowodzi zawieszenia operacji.",
            style = MaterialTheme.typography.bodySmall)
        if (report.startLoggingLimited) Text("Bieżący poziom nie rejestruje wszystkich początków etapów.",
            style = MaterialTheme.typography.bodySmall)
        if (report.historyMayBeIncomplete) Text("Część historii została wyparta z bufora; obserwacja jest niepełna.",
            style = MaterialTheme.typography.bodySmall)
        if (report.startsWithoutOperationId > 0) Text("Początki bez identyfikatora: ${report.startsWithoutOperationId}.",
            style = MaterialTheme.typography.bodySmall)
        report.unresolvedStages.take(30).forEach { event ->
            Text(diagnosticLocalDisplayLine(event), style = MaterialTheme.typography.bodySmall)
        }
        if (report.unresolvedStages.size > 30) Text("Pozostałe etapy: ${report.unresolvedStages.size - 30}.",
            style = MaterialTheme.typography.bodySmall)
    }
}
