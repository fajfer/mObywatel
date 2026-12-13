// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.tts.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TtsReadingInputTest {
    @Test fun exactLimitAndShortTextAreUnchanged() {
        for (text in listOf("", "Zażółć", "a".repeat(READING_INPUT_LIMIT_UTF16 - 2) + "🙂")) {
            val result = limitReadingInput(text)
            assertEquals(text, result.text)
            assertFalse(result.truncated)
        }
    }

    @Test fun boundaryNeverSplitsSupplementaryCharacter() {
        val prefix = "a".repeat(READING_INPUT_LIMIT_UTF16 - 1)
        val result = limitReadingInput(prefix + "🙂 końcówka")
        assertTrue(result.truncated)
        assertEquals(prefix, result.text)
    }

    @Test fun completeSupplementaryCharacterAtBoundaryIsPreserved() {
        val prefix = "a".repeat(READING_INPUT_LIMIT_UTF16 - 2) + "🙂"
        val result = limitReadingInput(prefix + " dalszy tekst")
        assertTrue(result.truncated)
        assertEquals(prefix, result.text)
        assertEquals(READING_INPUT_LIMIT_UTF16, result.text.length)
    }

    @Test fun oneUnitBudgetDoesNotKeepHalfOfAnEmoji() {
        val result = limitReadingInput("🙂a", 1)
        assertTrue(result.truncated)
        assertEquals("", result.text)
    }
}
