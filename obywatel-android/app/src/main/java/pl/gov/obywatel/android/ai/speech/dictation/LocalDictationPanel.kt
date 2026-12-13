// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.speech.dictation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
internal fun LocalDictationPanel(onUseDraft: ((String) -> Unit)? = null) {
    val context = LocalContext.current
    val permission = Manifest.permission.RECORD_AUDIO
    var available by remember(context) { mutableStateOf(hasOnDeviceDictation(context)) }
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) }
    var denied by remember { mutableStateOf(false) }
    val view = LocalView.current
    DisposableEffect(view, context) {
        val lifecycle = view.findViewTreeLifecycleOwner()?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                available = hasOnDeviceDictation(context)
                granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        granted = allowed
        denied = !allowed
    }

    DictationDraftEditor(
        onUseDraft = onUseDraft,
        unavailable = when {
            !available -> "Na tym urządzeniu lokalne dyktowanie jest niedostępne."
            !granted && denied -> "Brak dostępu do mikrofonu. Uprawnienie można zmienić w ustawieniach aplikacji."
            !granted -> "Dyktowanie wymaga dostępu do mikrofonu."
            else -> null
        },
        recognize = {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) throw DictationFailure("Lokalne dyktowanie jest niedostępne.")
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                granted = false
                throw DictationFailure("Brak dostępu do mikrofonu.")
            }
            recognizeOnDevice(context)
        }
    )
    if (available && !granted) {
        OutlinedButton(onClick = { requestPermission.launch(permission) }) { Text("Zezwól na mikrofon") }
    }
}

@Composable
internal fun DictationDraftEditor(unavailable: String?, onUseDraft: ((String) -> Unit)? = null, recognize: suspend () -> String) {
    var draft by remember { mutableStateOf(TextFieldValue()) }
    var suggestion by remember { mutableStateOf<String?>(null) }
    var insertionTarget by remember { mutableStateOf<DictationInsertionTarget?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var recording by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    fun cancelRecording() {
        val pending = recording
        recording = null
        insertionTarget = null
        pending?.cancel()
    }
    LaunchedEffect(unavailable) {
        if (unavailable != null && recording != null) cancelRecording()
    }
    DisposableEffect(view) {
        val lifecycle = view.findViewTreeLifecycleOwner()?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) cancelRecording()
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            cancelRecording()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = draft,
            onValueChange = {
                if (it.text != draft.text) insertionTarget = null
                draft = it
            },
            label = { Text("Treść robocza") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )
        val current = suggestion
        when {
            current != null -> {
                Text("Rozpoznany tekst")
                Text(current)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val inserted = insertDictationSuggestion(
                            draft.text, draft.selection.min, draft.selection.max, insertionTarget, current
                        )
                        draft = TextFieldValue(inserted.text, TextRange(inserted.cursor))
                        insertionTarget = null
                        suggestion = null
                    }) { Text("Wstaw tekst") }
                    OutlinedButton(onClick = { suggestion = null; insertionTarget = null }) { Text("Odrzuć") }
                }
            }
            recording != null -> {
                Text("Nasłuchiwanie…", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                OutlinedButton(onClick = { cancelRecording() }) { Text("Anuluj dyktowanie") }
            }
            unavailable != null -> Text(unavailable)
            else -> Button(onClick = {
                if (recording?.isActive == true) return@Button
                error = null
                insertionTarget = DictationInsertionTarget(draft.text, draft.selection.min, draft.selection.max)
                val job = scope.launch(start = CoroutineStart.LAZY) {
                    try {
                        val result = withTimeoutOrNull(60_000L) { recognize() }
                        ensureActive()
                        when {
                            result == null -> error = "Upłynął czas dyktowania."
                            result.isBlank() -> error = "Nie rozpoznano wypowiedzi. Proszę spróbować ponownie."
                            else -> suggestion = result
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: DictationFailure) {
                        ensureActive()
                        error = failure.message
                    } catch (_: RuntimeException) {
                        ensureActive()
                        error = "Nie udało się uruchomić lokalnego dyktowania."
                    } finally {
                        if (recording === coroutineContext[Job]) recording = null
                    }
                }
                recording = job
                job.start()
            }) { Text("Dyktuj po polsku") }
        }
        if (onUseDraft != null) OutlinedButton(enabled = draft.text.isNotBlank() && recording == null, onClick = { onUseDraft(draft.text) }) { Text("Użyj w rozmowie") }
        error?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
    }
}
