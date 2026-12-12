// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class DocumentProvenanceTest {
    // Normalize presentation only; the required meaning remains mandatory.
    private fun words(value: String): String =
        value.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    private fun requiresMeaning(value: String, vararg alternatives: String) {
        val normalized = " " + words(value) + " "
        assertTrue("Missing required meaning: " + alternatives.joinToString(" / "),
            alternatives.any { normalized.contains(" " + words(it) + " ") })
    }

    @Test
    fun localOriginsNeverClaimOfficialAttestation() {
        for (origin in listOf(DocumentOrigin.LOCAL_PRIVATE, DocumentOrigin.LOCAL_ORGANISATIONAL)) {
            val notice = DocumentProvenance.notice(origin)
            assertEquals(DocumentProvenance.LOCAL_PREVIEW_NOTICE, notice)
            requiresMeaning(notice, "dokument obywatelski")
            requiresMeaning(notice, "oświadczenie własne lub organizacyjne")
            requiresMeaning(notice, "nie zastępuje potwierdzenia tożsamości ani uprawnień przez właściwy organ",
                "nie potwierdza tożsamości ani uprawnień przez organ")
        }
    }

    @Test
    fun importedFileNeverImpliesVerifiedIssuer() {
        val notice = DocumentProvenance.notice(DocumentOrigin.IMPORTED_UNVERIFIED)
        assertEquals(DocumentProvenance.IMPORT_NOTICE, notice)
        requiresMeaning(notice, "nie potwierdza wystawcy", "wystawca niezweryfikowany",
            "nie zweryfikowano wystawcy")
        requiresMeaning(notice, "dokument ze źródła zewnętrznego")
    }

    @Test
    fun exportsDoNotImplyOfficialIssuanceOrIssuerAuthentication() {
        requiresMeaning(DocumentProvenance.LOCAL_PDF_NOTICE, "oświadczenie")
        requiresMeaning(DocumentProvenance.LOCAL_PDF_NOTICE, "nie jest dokumentem wydanym przez organ")
        requiresMeaning(DocumentProvenance.LOCAL_QR_NOTICE, "nie uwierzytelnia wystawcy")
    }

    @Test
    fun missingOriginRequiresVerification() {
        requiresMeaning(DocumentProvenance.notice(DocumentOrigin.UNKNOWN),
            "niezależnej weryfikacji", "niezależna weryfikacja")
    }

    @Test
    fun localStatusLabelsDoNotClaimOfficialVerification() {
        val expected = listOf(true to "aktywny", false to "nieważny", null to "nieustalony")
        val states = expected.map { it.second }.toSet()
        for ((validity, state) in expected) {
            val label = words(DocumentProvenance.localValidityLabel(validity))
            val tokens = label.split(" ").toSet()
            assertTrue("Validity must be explicitly local", tokens.any {
                it in setOf("lokalny", "lokalna", "lokalne", "lokalnie")
            })
            requiresMeaning(label, "status oświadczenia")
            assertEquals(setOf(state), tokens.intersect(states))
        }
    }
}
