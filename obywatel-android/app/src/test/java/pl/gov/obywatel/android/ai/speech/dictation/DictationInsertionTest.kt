// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.speech.dictation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DictationInsertionTest {
    @Test fun diagnosticRepresentationsExcludeDraftAndRecognizedText() {
        val privateDraft = "synthetic-private-draft"
        val privateSuggestion = "synthetic-private-suggestion"
        val target = DictationInsertionTarget(privateDraft, 0, privateDraft.length)
        val result = insertDictationSuggestion(privateDraft, 0, 0, target, privateSuggestion)
        assertFalse(target.toString().contains(privateDraft))
        assertFalse(result.toString().contains(privateSuggestion))
        assertEquals(privateSuggestion, result.text)
        assertEquals(privateSuggestion.length, result.cursor)
    }

    @Test fun recordedSelectionSurvivesCursorCollapse() {
        val source = "A stary Z"
        assertEquals(DictationInsertion("A Otwórz dokument Z", 17),
            insertDictationSuggestion(source, 9, 9, DictationInsertionTarget(source, 2, 7), "Otwórz dokument"))
        assertEquals(DictationInsertion("A nowy Z", 6),
            insertDictationSuggestion(source, 9, 9, DictationInsertionTarget(source, 7, 2), "nowy"))
    }

    @Test fun editedSourceOrMissingAnchorUsesCurrentSelection() {
        assertEquals(DictationInsertion("A nowy Z!", 9),
            insertDictationSuggestion("A nowy Z", 8, 8, DictationInsertionTarget("A stary Z", 2, 7), "!"))
        assertEquals(DictationInsertion("B stary Z", 1), insertDictationSuggestion("A stary Z", 0, 1, null, "B"))
        assertEquals(DictationInsertion("tekst", 5), insertDictationSuggestion("", 0, 0, null, "tekst"))
    }

    @Test fun utf16OffsetsPreserveNonBmpCharacters() {
        assertEquals(DictationInsertion("🦊 nowy", 7),
            insertDictationSuggestion("🦊 stary", 8, 8, DictationInsertionTarget("🦊 stary", 3, 8), "nowy"))
    }
}
