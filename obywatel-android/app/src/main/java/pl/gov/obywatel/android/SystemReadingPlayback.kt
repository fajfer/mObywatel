// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import kotlinx.coroutines.*
import pl.gov.obywatel.android.ai.tts.domain.TtsTextSegmenter
import java.util.UUID

private fun isLocalPolishVoice(voice: Voice): Boolean =
    voice.locale.language == "pl" && !voice.isNetworkConnectionRequired &&
        TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in voice.features.orEmpty()

internal fun chooseLocalPolishVoice(voices: Set<Voice>): Voice? =
    voices.filter(::isLocalPolishVoice).sortedWith(
        compareByDescending<Voice> { it.locale.country == "PL" }
            .thenByDescending { it.quality }.thenBy { it.name }
    ).firstOrNull()

private class ReadingPlaybackFailure(val userMessage: String) : Exception()

/** Explicit foreground playback via the installed Android service, not the bundled AI model. */
internal suspend fun readWithAndroidTts(
    context: Context,
    text: String,
    progress: (Int, Int) -> Unit
) = withContext(Dispatchers.Main.immediate) {
    val limit = minOf(TtsTextSegmenter.DEFAULT_MAX_CODE_POINTS, TextToSpeech.getMaxSpeechInputLength() / 2)
    val segments = TtsTextSegmenter.segment(text, limit)
    require(segments.isNotEmpty())
    ensureActive()
    val initialized = CompletableDeferred<Int>()
    val engine = TextToSpeech(context.applicationContext) { initialized.complete(it) }
    try {
        if (withTimeoutOrNull(10_000) { initialized.await() } != TextToSpeech.SUCCESS) {
            throw ReadingPlaybackFailure("Nie udało się uruchomić systemowego silnika mowy.")
        }
        val voice = chooseLocalPolishVoice(engine.voices.orEmpty())
            ?: throw ReadingPlaybackFailure("Brak zainstalowanego polskiego głosu niewymagającego sieci.")
        if (engine.setVoice(voice) != TextToSpeech.SUCCESS) {
            throw ReadingPlaybackFailure("Nie udało się wybrać polskiego głosu.")
        }
        for ((index, segment) in segments.withIndex()) {
            ensureActive()
            val active = engine.voice
            if (active == null || active.name != voice.name || !isLocalPolishVoice(active)) {
                throw ReadingPlaybackFailure("Silnik nie potwierdził wybranego głosu lokalnego.")
            }
            val id = UUID.randomUUID().toString()
            val completed = CompletableDeferred<Boolean>()
            val listener = object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == id) completed.complete(true)
                }
                override fun onError(utteranceId: String?) {
                    if (utteranceId == id) completed.complete(false)
                }
                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    if (utteranceId == id) completed.complete(false)
                }
            }
            if (engine.setOnUtteranceProgressListener(listener) != TextToSpeech.SUCCESS) {
                throw ReadingPlaybackFailure("Nie można obserwować odczytu.")
            }
            progress(index + 1, segments.size)
            ensureActive()
            if (engine.speak(segment.text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS ||
                withTimeoutOrNull(120_000) { completed.await() } != true) {
                throw ReadingPlaybackFailure("Systemowy odczyt nie został ukończony.")
            }
        }
    } finally {
        runCatching { engine.stop() }
        runCatching { engine.shutdown() }
    }
}

@Composable
internal fun SystemReadingPlayback(text: String) {
    val context = LocalContext.current
    SystemReadingPlaybackControls(text) { input, progress ->
        readWithAndroidTts(context, input, progress)
    }
}

@Composable
internal fun SystemReadingPlaybackControls(
    text: String,
    play: suspend (String, (Int, Int) -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    var playback by remember { mutableStateOf<Job?>(null) }
    var stopping by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    fun stop() {
        playback?.let {
            stopping = true
            status = "Zatrzymywanie odczytu…"
            it.cancel()
        }
    }

    DisposableEffect(view) {
        val lifecycle = view.findViewTreeLifecycleOwner()?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) stop()
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            playback?.cancel()
        }
    }

    Text("Odczyt przekazuje przygotowany tekst do zainstalowanego silnika Androida. Wybierany jest głos deklarujący pracę bez sieci; aplikacja nie może kontrolować działania zewnętrznego silnika. Nie używaj tej opcji do poufnych danych. Własny plan prozodii nie jest jeszcze odtwarzany.",
        style = MaterialTheme.typography.bodySmall)
    Button(enabled = text.isNotBlank() && playback == null, modifier = Modifier.fillMaxWidth(), onClick = {
        val input = text
        status = "Uruchamianie odczytu…"
        stopping = false
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                play(input) { current, total ->
                    if (!stopping) status = "Odczyt: ${current} z ${total}"
                }
                ensureActive()
                status = "Zakończono odczyt."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: ReadingPlaybackFailure) {
                status = failure.userMessage
            } catch (_: Exception) {
                status = "Nie można odtworzyć tekstu."
            }
        }
        playback = job
        job.invokeOnCompletion { cause ->
            scope.launch {
                if (playback === job) {
                    if (cause is CancellationException) status = "Odczyt przerwany."
                    playback = null
                    stopping = false
                }
            }
        }
        job.start()
    }) { Text("Czytaj głosem Androida") }
    if (playback != null) {
        TextButton(enabled = !stopping, onClick = { stop() }) { Text("Zatrzymaj odczyt") }
    }
    AiToolOperationStatus(status)
}
