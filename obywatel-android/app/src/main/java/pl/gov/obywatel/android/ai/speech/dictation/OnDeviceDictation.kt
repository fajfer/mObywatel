// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.speech.dictation

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import pl.gov.obywatel.android.DiagnosticComponent
import pl.gov.obywatel.android.DiagnosticProtocol
import pl.gov.obywatel.android.DiagnosticStage
import pl.gov.obywatel.android.observeCommunication
import pl.gov.obywatel.android.CommunicationObservation
import pl.gov.obywatel.android.DiagnosticError

internal class DictationFailure(message: String, val category: DiagnosticError = DiagnosticError.OTHER) : Exception(message)

internal fun dictationDiagnosticError(error: Int): DiagnosticError = when (error) {
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> DiagnosticError.PERMISSION
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> DiagnosticError.TIMEOUT
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> DiagnosticError.CONFLICT
    SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> DiagnosticError.RATE_LIMIT
    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
    SpeechRecognizer.ERROR_AUDIO, SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> DiagnosticError.SERVICE_UNAVAILABLE
    SpeechRecognizer.ERROR_NO_MATCH -> DiagnosticError.PROTOCOL
    else -> DiagnosticError.OTHER
}

internal fun hasOnDeviceDictation(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

@RequiresApi(Build.VERSION_CODES.S)
internal suspend fun recognizeOnDevice(context: Context): String = withContext(Dispatchers.Main.immediate) {
    val recognizer = observeCommunication(DiagnosticComponent.ASR, DiagnosticProtocol.LOCAL, DiagnosticStage.ASR_INIT) {
        SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
    }
    val observation = CommunicationObservation(DiagnosticComponent.ASR, DiagnosticProtocol.LOCAL, DiagnosticStage.ASR_RECOGNIZE)
    try {
        suspendCancellableCoroutine<String> { continuation ->
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    if (!continuation.isActive) return
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull { it.isNotBlank() }
                    if (text == null) onError(SpeechRecognizer.ERROR_NO_MATCH) else continuation.resume(text)
                }

                override fun onError(error: Int) {
                    if (!continuation.isActive) return
                    continuation.resumeWithException(DictationFailure(dictationErrorMessage(error), dictationDiagnosticError(error)))
                }

                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pl-PL")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            })
        }.also { observation.success() }
    } catch (failure: DictationFailure) {
        observation.failure(failure.category)
        throw failure
    } catch (failure: Exception) {
        observation.failed(failure)
        throw failure
    } finally {
        observeCommunication(DiagnosticComponent.ASR, DiagnosticProtocol.LOCAL, DiagnosticStage.ASR_RELEASE) { recognizer.destroy() }
    }
}

internal fun dictationErrorMessage(error: Int): String = when (error) {
    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
        "Nie rozpoznano wypowiedzi. Proszę spróbować ponownie."
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Brak dostępu do mikrofonu."
    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
        "Polski model rozpoznawania mowy jest niedostępny na urządzeniu."
    SpeechRecognizer.ERROR_AUDIO -> "Mikrofon jest niedostępny."
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Rozpoznawanie mowy jest zajęte. Spróbuj ponownie za chwilę."
    SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> "Zbyt wiele prób dyktowania. Odczekaj chwilę przed kolejną."
    SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> "Utracono połączenie z lokalną usługą mowy. Uruchom dyktowanie ponownie."
    else -> "Lokalne dyktowanie zostało przerwane."
}
