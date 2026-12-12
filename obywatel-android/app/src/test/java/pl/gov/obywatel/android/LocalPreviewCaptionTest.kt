// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class LocalPreviewCaptionTest {
    @Test fun fieldsUseConfiguredDefaultsWithoutDuplicatedNotes() {
        val defaults = LocalPreviewCaptions()
        assertEquals(DEFAULT_PREVIEW_TOP_CAPTION, defaults.top)
        assertEquals(DEFAULT_PREVIEW_BOTTOM_CAPTION, defaults.bottom)
        assertEquals(DocumentProvenance.LOCAL_PREVIEW_NOTICE, defaults.bottom)
        assertNull(supplementalPreviewCaption(defaults.top, DEFAULT_PREVIEW_TOP_CAPTION))
        assertNull(supplementalPreviewCaption(defaults.bottom, DEFAULT_PREVIEW_BOTTOM_CAPTION))
    }

    @Test fun permanentHeaderIdentifiesStatementPreview() {
        val header = DEFAULT_PREVIEW_TOP_CAPTION
        assertTrue(header.contains("Podgląd oświadczenia", ignoreCase = true))
        assertTrue(header.contains("przez konstytucyjny organ Państwa", ignoreCase = true))
    }

    @Test fun optionalNotesAreExplicitlyAttributedInBothFields() {
        for (default in listOf(DEFAULT_PREVIEW_TOP_CAPTION, DEFAULT_PREVIEW_BOTTOM_CAPTION)) {
            assertNull(supplementalPreviewCaption("", default))
            assertNull(supplementalPreviewCaption("   ", default))
            val note = requireNotNull(supplementalPreviewCaption("  Materiał szkoleniowy  ", default))
            assertTrue(note.startsWith("Adnotacja użytkownika", ignoreCase = true))
            assertTrue(note.endsWith("Materiał szkoleniowy"))
            assertNotEquals(DocumentProvenance.LOCAL_PREVIEW_NOTICE, note)
        }
    }

    @Test fun customCaptionsRemainIndependent() {
        val defaults = LocalPreviewCaptions()
        assertEquals(defaults.bottom, defaults.copy(top = "Nagłówek").bottom)
        assertEquals(defaults.top, defaults.copy(bottom = "Stopka").top)
    }

    @Test fun legacyPlaceholdersMigrateWithoutOverwritingCustomValues() {
        assertEquals(DEFAULT_PREVIEW_TOP_CAPTION, upgradePreviewCaption("Organ Państwowy", true))
        assertEquals(DEFAULT_PREVIEW_BOTTOM_CAPTION, upgradePreviewCaption("Dokument obywatelski*", false))
        assertEquals(DEFAULT_PREVIEW_BOTTOM_CAPTION, upgradePreviewCaption("Dokument organizacyjny*", false))
        assertEquals(DEFAULT_PREVIEW_TOP_CAPTION, upgradePreviewCaption("Wydano przez konstyrucyjny orgsn Państwa", true))
        assertEquals(DEFAULT_PREVIEW_TOP_CAPTION, upgradePreviewCaption(null, true))
        assertEquals(DEFAULT_PREVIEW_BOTTOM_CAPTION, upgradePreviewCaption(null, false))
        assertEquals("Materiał szkoleniowy", upgradePreviewCaption("Materiał szkoleniowy", false))
        assertEquals("", upgradePreviewCaption("", true))
        assertEquals("Adnotacja", upgradePreviewCaption("Adnotacja", true))
    }

    @Test fun controlCharactersAndExcessiveLengthAreExcluded() {
        assertEquals("ABC", cleanPreviewCaption("A\nB\u202EC"))
        assertEquals(MAX_PREVIEW_CAPTION_LENGTH, cleanPreviewCaption("x".repeat(200)).length)
    }
}
