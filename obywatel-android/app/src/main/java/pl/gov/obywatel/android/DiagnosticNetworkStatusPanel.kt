// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

@Composable
internal fun DiagnosticNetworkStatusPanel() {
    val diagnostic by AppDiagnostics.log.state.collectAsState()
    val network by DiagnosticNetworkMonitor.state.collectAsState()
    if (!developerDiagnosticsEnabled(diagnostic.level)) return
    Text("Stan domyślnej sieci (obserwacja Androida)", style = MaterialTheme.typography.titleSmall)
    val observed = network
    Text(observed?.availability?.label ?: "Stan nieustalony", style = MaterialTheme.typography.bodyMedium)
    if (observed != null && observed.transports.isNotEmpty()) {
        Text(observed.transports.sortedBy { it.name }.joinToString(", ") { it.label },
            style = MaterialTheme.typography.bodySmall)
    }
    Text("Bez własnych prób połączenia i identyfikatorów sieci. Walidacja Androida nie potwierdza dostępności konkretnej usługi.",
        style = MaterialTheme.typography.bodySmall)
}
