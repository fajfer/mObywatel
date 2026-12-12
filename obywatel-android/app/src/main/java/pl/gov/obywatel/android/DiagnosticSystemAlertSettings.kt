// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
internal fun DiagnosticSystemAlertSettings(level: DiagnosticLevel) {
    val context = LocalContext.current
    val enabled by DiagnosticSystemAlerts.enabled.collectAsState()
    val eligible = developerDiagnosticsEnabled(level)
    var status by remember { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        DiagnosticSystemAlerts.setEnabled(context, granted && eligible)
        status = if (DiagnosticSystemAlerts.permissionGranted(context) && granted && eligible)
            null else "Nie włączono alertów systemowych."
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Switch(checked = enabled, enabled = eligible || enabled,
            modifier = Modifier.testTag("diagnostics-system-alerts-opt-in"),
            onCheckedChange = { requested ->
                status = null
                if (!requested) DiagnosticSystemAlerts.setEnabled(context, false)
                else if (DiagnosticSystemAlerts.permissionGranted(context))
                    DiagnosticSystemAlerts.setEnabled(context, true)
                else if (Build.VERSION.SDK_INT >= 33)
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else status = "Włącz powiadomienia aplikacji w ustawieniach Androida."
            })
        Text("Opcjonalne systemowe alerty o błędach", style = MaterialTheme.typography.bodyMedium)
    }
    Text("Tylko w trybie DEBUG lub VERBOSE. Jeden zbiorczy alert, najwyżej raz na minutę. Szczegóły pozostają w aplikacji; treść alertu jest ukryta na ekranie blokady. Nie zmienia lokalnej historii.",
        style = MaterialTheme.typography.bodySmall)
    status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}
