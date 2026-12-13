// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

class SystemReadingPlaybackTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun onlyInstalledPolishNonNetworkVoiceIsSelected() {
        fun voice(name: String, locale: String, network: Boolean, features: Set<String> = emptySet()) =
            Voice(name, Locale.forLanguageTag(locale), Voice.QUALITY_NORMAL, Voice.LATENCY_NORMAL, network, features)
        val local = voice("local", "pl-PL", false)
        val remote = voice("remote", "pl-PL", true)
        val missing = voice("missing", "pl-PL", false, setOf(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))
        val english = voice("english", "en-US", false)
        assertNull(chooseLocalPolishVoice(setOf(remote, missing, english)))
        assertEquals(local, chooseLocalPolishVoice(setOf(remote, missing, english, local)))
    }

    @Test fun playbackStartsOnlyAfterExplicitClickAndCanBeCancelled() {
        val calls = AtomicInteger()
        val stopped = CompletableDeferred<Unit>()
        composeRule.setContent {
            MaterialTheme {
                Column {
                    SystemReadingPlaybackControls("Tekst próbny") { input, progress ->
                        assertEquals("Tekst próbny", input)
                        calls.incrementAndGet()
                        progress(1, 2)
                        try { awaitCancellation() } finally { stopped.complete(Unit) }
                    }
                }
            }
        }
        composeRule.runOnIdle { assertEquals(0, calls.get()) }
        composeRule.onNodeWithText("Czytaj głosem Androida").performClick()
        composeRule.waitUntil(10_000) { calls.get() == 1 }
        composeRule.onNodeWithText("Odczyt: 1 z 2").assertIsDisplayed()
        composeRule.onNodeWithText("Zatrzymaj odczyt").performClick()
        composeRule.waitUntil(10_000) { stopped.isCompleted }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasText("Odczyt przerwany.")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Czytaj głosem Androida").assertIsEnabled()
        assertEquals(1, calls.get())
    }
}
