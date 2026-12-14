// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

/**
 * Origin describes how content entered the application, not legal authority.
 * Import, a user-supplied issuer, a signature image and date checks are never
 * evidence of issuer authentication.
 */
internal enum class DocumentOrigin(val label: String) {
    LOCAL_PRIVATE("Dokument obywatelski — oświadczenie"),
   LOCAL_ORGANISATIONAL("Oświadczenie"),
   IMPORTED_UNVERIFIED("Dokument ze źródła zewnętrznego"),
   UNKNOWN("Pochodzenie nieustalone")
}

internal object DocumentProvenance {
    const val LOCAL_PREVIEW_NOTICE =
        "Dokument obywatelski — oświadczenie własne lub organizacyjne."
    const val IMPORT_NOTICE =
        "Dokument ze źródła zewnętrznego"

    const val LOCAL_PDF_NOTICE = "Dokument obywatelski — oświadczenie na podstawie Art. 75 § 2 k.p.a.."
    const val LOCAL_QR_NOTICE = "Kod QR identyfikuje zapis w aplikacji"

    // Local records and calendar checks never authenticate an issuer.
    fun localValidityLabel(validity: Boolean?): String = when (validity) {
        true -> "Status: aktywny"
        false -> "Status: nieważny"
        null -> "Status: nieustalony"
    }

    fun notice(origin: DocumentOrigin): String = when (origin) {
        DocumentOrigin.LOCAL_PRIVATE, DocumentOrigin.LOCAL_ORGANISATIONAL -> LOCAL_PREVIEW_NOTICE
        DocumentOrigin.IMPORTED_UNVERIFIED -> IMPORT_NOTICE
        DocumentOrigin.UNKNOWN -> "Pochodzenie zewnetrzne"
    }
}
