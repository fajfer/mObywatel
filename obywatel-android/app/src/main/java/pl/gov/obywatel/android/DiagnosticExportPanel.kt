// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.net.Uri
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PendingDiagnosticExport(
    val snapshot: DiagnosticExportSnapshot,
    val format: DiagnosticExportFormat
)

/** A file is created only after the user explicitly selects a destination with Android SAF. */
@Composable
internal fun DiagnosticExportPanel(
    visible: List<DiagnosticEvent>,
    allDebugError: List<DiagnosticEvent>,
    eventEvictions: Long,
    notificationEvictions: Long
) {
    val context = LocalContext.current.applicationContext
    val coroutineScope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    var selectedScope by remember { mutableStateOf(DiagnosticExportScope.ALL_DEBUG_ERROR) }
    var pending by remember { mutableStateOf<PendingDiagnosticExport?>(null) }
    var status by remember { mutableStateOf<String?>(null) }

    fun complete(uri: Uri?) {
        val request = pending
        if (uri == null || request == null) {
            pending = null
            status = "Nie zapisano raportu."
            return
        }
        coroutineScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val bytes = encodeDiagnosticExport(request.snapshot, request.format)
                    try {
                        val output = checkNotNull(context.contentResolver.openOutputStream(uri, "wt"))
                        output.use { it.write(bytes) }
                    } finally {
                        bytes.fill(0)
                    }
                }
                status = "Zapisano raport ${request.format.name}: ${request.snapshot.events.size} zdarzeń."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                status = "Nie udało się potwierdzić zapisu raportu. Sprawdź wybrane miejsce docelowe."
            } finally {
                pending = null
            }
        }
    }

    val txt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { complete(it) }
    val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { complete(it) }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { complete(it) }
    val selected = if (selectedScope == DiagnosticExportScope.VISIBLE) visible else allDebugError

    TextButton(onClick = { expanded = !expanded }, enabled = pending == null,
        modifier = Modifier.fillMaxWidth().testTag("notification-export-toggle")) {
        Text(if (expanded) "Ukryj eksport do pliku" else "Eksport do pliku TXT / JSON / CSV")
    }
    if (expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Raport zawiera zachowane, oczyszczone metadane. Wybierz zaufane miejsce zapisu; systemowy wybór może obejmować dostawców chmurowych.",
                style = MaterialTheme.typography.bodySmall)
            DiagnosticExportScope.entries.forEach { option ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selectedScope == option, enabled = pending == null,
                        onClick = { selectedScope = option })
                    Text(option.label, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("Zdarzenia do eksportu: ${selected.size}", style = MaterialTheme.typography.bodySmall)
            DiagnosticExportFormat.entries.forEach { format ->
                OutlinedButton(enabled = pending == null && selected.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().testTag("notification-export-" + format.extension),
                    onClick = {
                        pending = PendingDiagnosticExport(
                            DiagnosticExportSnapshot(selectedScope, selected.toList(), eventEvictions, notificationEvictions),
                            format
                        )
                        status = null
                        val filename = "diagnostyka." + format.extension
                        try {
                            when (format) {
                                DiagnosticExportFormat.TXT -> txt.launch(filename)
                                DiagnosticExportFormat.JSON -> json.launch(filename)
                                DiagnosticExportFormat.CSV -> csv.launch(filename)
                            }
                        } catch (_: Exception) {
                            pending = null
                            status = "Nie udało się otworzyć wyboru miejsca zapisu."
                        }
                    }) { Text("Zapisz ${format.name}") }
            }
        }
    }
    status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}
