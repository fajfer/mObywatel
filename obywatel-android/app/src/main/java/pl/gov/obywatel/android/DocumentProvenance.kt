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
