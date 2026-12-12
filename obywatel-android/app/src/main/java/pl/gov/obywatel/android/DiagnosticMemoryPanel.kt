// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.os.Debug
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun readProcessMemorySample(): DiagnosticMemorySample {
    val runtime = Runtime.getRuntime()
    val committed = runtime.totalMemory()
    val free = runtime.freeMemory()
    val limit = runtime.maxMemory()
    val info = Debug.MemoryInfo()
    Debug.getMemoryInfo(info)
    return DiagnosticMemorySample(committed - free, limit, Debug.getNativeHeapAllocatedSize(),
        info.totalPss.toLong())
}

/** Explicit on-demand sampling; no periodic collection or forced GC. */
@Composable
internal fun DiagnosticMemoryPanel(log: DiagnosticBuffer = AppDiagnostics.log) {
    val state by log.state.collectAsState()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    if (!developerDiagnosticsEnabled(state.level)) return
    val latest = state.notificationEvents.lastOrNull { it.stage == DiagnosticStage.APP_MEMORY_SAMPLE }
    Text("Pamięć bieżącego procesu", style = MaterialTheme.typography.titleSmall)
    OutlinedButton(enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("diagnostics-memory-sample"),
        onClick = {
            if (!busy && developerDiagnosticsEnabled(log.state.value.level)) {
                busy = true
                scope.launch {
                    try {
                        val sample = withContext(Dispatchers.IO) { readProcessMemorySample() }
                        if (developerDiagnosticsEnabled(log.state.value.level)) {
                            log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.APP, DiagnosticProtocol.LOCAL,
                                DiagnosticStage.APP_MEMORY_SAMPLE, DiagnosticOutcome.OK, memorySample = sample)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        if (developerDiagnosticsEnabled(log.state.value.level)) {
                            log.record(DiagnosticLevel.ERROR, DiagnosticComponent.APP, DiagnosticProtocol.LOCAL,
                                DiagnosticStage.APP_MEMORY_SAMPLE, DiagnosticOutcome.ERROR, error = DiagnosticError.OTHER)
                        }
                    } finally { busy = false }
                }
            }
        }) { Text(if (busy) "Pobieranie pomiaru…" else "Zmierz pamięć procesu") }
    val sample = latest?.memorySample
    if (sample != null) {
        Text("Sterta zarządzana: ${sample.managedUsedBytes / 1024} / ${sample.managedLimitBytes / 1024} KiB")
        Text("Alokacja natywna: ${sample.nativeAllocatedBytes / 1024} KiB · PSS: ${sample.processPssKiB} KiB")
    } else if (latest?.outcome == DiagnosticOutcome.ERROR) {
        Text("Nie uzyskano pomiaru.", color = MaterialTheme.colorScheme.error)
    } else {
        Text("Brak pomiaru w bieżącym rejestrze.")
    }
    Text("Próbka na żądanie; wskaźniki mają różne znaczenie i nie należy ich sumować.",
        style = MaterialTheme.typography.bodySmall)
}
