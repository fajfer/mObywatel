// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.speech.dictation

import android.speech.SpeechRecognizer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.single
import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.gov.obywatel.android.ai.speech.asr.AsrAudioChunk
import pl.gov.obywatel.android.ai.speech.asr.AsrCompletionReason
import pl.gov.obywatel.android.ai.speech.asr.AsrEngine
import pl.gov.obywatel.android.ai.speech.asr.AsrEngineCapabilities
import pl.gov.obywatel.android.ai.speech.asr.AsrEvent
import pl.gov.obywatel.android.ai.speech.asr.AsrExecutionLocation
import pl.gov.obywatel.android.ai.speech.asr.AsrExecutionPolicyEngine
import pl.gov.obywatel.android.ai.speech.asr.AsrRequest

@RunWith(AndroidJUnit4::class)
class DictationDraftEditorTest {
    @get:Rule val compose = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test fun syntheticAudioProducesAnEditableSuggestionOnlyAfterAcceptance() {
        val spoken = "Otwórz dokument"
        val pcm = ByteArray(320) { if (it % 2 == 0) 12 else 0 }
        val engine = object : AsrEngine {
            override val engineId = "synthetic"
            override val capabilities = AsrEngineCapabilities(AsrExecutionLocation.LOCAL, setOf("pl-PL"), true, false, 1_000)
            override fun transcribe(request: AsrRequest, audio: Flow<AsrAudioChunk>) = flow {
                assertArrayEquals(pcm, audio.single().copySamples())
                emit(AsrEvent.PartialResult(request.sessionId, "Otwórz", 0, 5, null))
                emit(AsrEvent.FinalResult(request.sessionId, spoken, emptyList(), 0, 10, null))
                emit(AsrEvent.Completed(request.sessionId, AsrCompletionReason.END_OF_INPUT))
            }
            override suspend fun cancel(sessionId: String) = Unit
            override suspend fun release() = Unit
        }
        compose.setContent {
            MaterialTheme {
                DictationDraftEditor(unavailable = null) {
                    AsrExecutionPolicyEngine(engine)
                        .transcribe(AsrRequest("compose-test", maxDurationMs = 1_000), flowOf(AsrAudioChunk(pcm, 0)))
                        .filterIsInstance<AsrEvent.FinalResult>().single().text
                }
            }
        }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("A stary Z")
        field.performTextInputSelection(TextRange(2, 7))
        compose.onNodeWithText("Dyktuj po polsku").performClick()
        compose.onNodeWithText(spoken).assertIsDisplayed()
        field.assertTextContains("A stary Z")
        compose.onNodeWithText("Wstaw tekst").performClick()
        field.assertTextContains("A Otwórz dokument Z")
        field.performTextClearance()
        field.performTextInput("Tekst po korekcie")
        field.assertTextContains("Tekst po korekcie")
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun editingDraftWhileListeningInvalidatesTheOriginalInsertionAnchor() {
        val recognized = CompletableDeferred<String>()
        compose.setContent {
            MaterialTheme {
                DictationDraftEditor(unavailable = null) { recognized.await() }
            }
        }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("A stary Z")
        field.performTextInputSelection(TextRange(2, 7))
        compose.onNodeWithText("Dyktuj po polsku").performClick()
        compose.onNodeWithText("Anuluj dyktowanie").assertIsDisplayed()

        field.performTextClearance()
        field.performTextInput("Nowy tekst")
        field.performTextInputSelection(TextRange(10))
        compose.runOnIdle { recognized.complete(" plus") }
        compose.onNodeWithText("Wstaw tekst").assertIsDisplayed()
        field.assertTextContains("Nowy tekst")
        compose.onNodeWithText("Wstaw tekst").performClick()
        field.assertTextContains("Nowy tekst plus")
        compose.onNodeWithText("Wstaw tekst").assertDoesNotExist()
    }

    @Test fun serviceFailuresExplainAvailableRecoveryActions() {
        val expected = mapOf(
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY to "Rozpoznawanie mowy jest zajęte. Spróbuj ponownie za chwilę.",
            SpeechRecognizer.ERROR_TOO_MANY_REQUESTS to "Zbyt wiele prób dyktowania. Odczekaj chwilę przed kolejną.",
            SpeechRecognizer.ERROR_SERVER_DISCONNECTED to "Utracono połączenie z lokalną usługą mowy. Uruchom dyktowanie ponownie.",
            8_888 to "Lokalne dyktowanie zostało przerwane."
        )
        expected.forEach { (code, message) -> assertEquals(message, dictationErrorMessage(code)) }
    }

    @Test fun emptyRecognitionAndRetryLeaveTheTypedDraftIntact() {
        var calls = 0
        compose.setContent { DictationDraftEditor(unavailable = null) { if (++calls == 1) "  " else "Propozycja" } }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("Tekst użytkownika")
        compose.onNodeWithText("Dyktuj po polsku").performClick()
        compose.onNodeWithText("Nie rozpoznano wypowiedzi. Proszę spróbować ponownie.").assertIsDisplayed()
        compose.onNodeWithText("Wstaw tekst").assertDoesNotExist()
        compose.onNodeWithText("Dyktuj po polsku").performClick()
        compose.onNodeWithText("Odrzuć").performClick()
        field.assertTextContains("Tekst użytkownika")
        compose.onNodeWithText("Propozycja").assertDoesNotExist()
    }

    @Test fun lateFailureCannotInterruptTheNextRecording() {
        val finishOld = CompletableDeferred<Unit>()
        val finishNew = CompletableDeferred<String>()
        var attempts = 0
        compose.setContent {
            DictationDraftEditor(unavailable = null) {
                if (++attempts == 1) {
                    withContext(NonCancellable) {
                        finishOld.await()
                        throw DictationFailure("Nieaktualny błąd")
                    }
                } else {
                    finishNew.await()
                }
            }
        }
        compose.onNodeWithText("Dyktuj po polsku").performClick()
        compose.onNodeWithText("Anuluj dyktowanie").performClick()
        compose.onNodeWithText("Dyktuj po polsku").performClick()
        compose.runOnIdle { finishOld.complete(Unit) }
        compose.onNodeWithText("Anuluj dyktowanie").assertIsDisplayed()
        compose.onNodeWithText("Nieaktualny błąd").assertDoesNotExist()
        compose.runOnIdle { finishNew.complete("Nowa propozycja") }
        compose.onNodeWithText("Nowa propozycja").assertIsDisplayed()
    }

    @Test fun losingAvailabilityCancelsRecordingAndPreservesDraft() {
        val unavailable = mutableStateOf<String?>(null)
        val stopped = CompletableDeferred<Unit>()
        compose.setContent {
            DictationDraftEditor(unavailable = unavailable.value) {
                try {
                    awaitCancellation()
                } finally {
                    stopped.complete(Unit)
                }
            }
        }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("Treść użytkownika")
        compose.onNodeWithText("Dyktuj po polsku").performClick()
        compose.onNodeWithText("Anuluj dyktowanie").assertIsDisplayed()
        compose.runOnIdle { unavailable.value = "Brak dostępu do mikrofonu." }
        compose.onNodeWithText("Brak dostępu do mikrofonu.").assertIsDisplayed()
        compose.waitUntil(5_000) { stopped.isCompleted }
        compose.onNodeWithText("Anuluj dyktowanie").assertDoesNotExist()
        compose.onNodeWithText("Wstaw tekst").assertDoesNotExist()
        field.assertTextContains("Treść użytkownika")
        compose.runOnIdle { unavailable.value = null }
        compose.onNodeWithText("Dyktuj po polsku").assertIsDisplayed()
    }

    @Test fun cancelledSessionCannotInsertLateTextIntoTheDraft() {
        val result = CompletableDeferred<String>()
        compose.setContent { DictationDraftEditor(unavailable = null) { result.await() } }
        compose.onNodeWithText("Dyktuj po polsku").performClick()
        compose.onNodeWithText("Anuluj dyktowanie").performClick()
        compose.runOnIdle { result.complete("Spóźniona propozycja") }
        compose.onNodeWithText("Dyktuj po polsku").assertIsDisplayed()
        compose.onNodeWithText("Spóźniona propozycja").assertDoesNotExist()
        compose.onNodeWithText("Wstaw tekst").assertDoesNotExist()
    }
}
