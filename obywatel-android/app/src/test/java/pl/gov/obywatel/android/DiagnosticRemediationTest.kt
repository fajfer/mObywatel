// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticRemediationTest {
    @Test fun everyTypedCategoryAndMissingCategoryHasAUsefulHint() {
        assertTrue(DiagnosticError.entries.all { diagnosticRemediationHint(it).isNotBlank() })
        assertTrue(diagnosticRemediationHint(null).contains("Brak jednoznacznej przyczyny"))
    }

    @Test fun authenticationAndTlsHintsPreserveUncertaintyAndVerification() {
        assertTrue(diagnosticRemediationHint(DiagnosticError.AUTHENTICATION).contains("nie przesądza"))
        assertTrue(diagnosticRemediationHint(DiagnosticError.TLS).contains("Nie wyłączaj weryfikacji"))
        assertTrue(diagnosticRemediationHint(DiagnosticError.CONFLICT).contains("przed ponownym zapisem"))
    }
}
