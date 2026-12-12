// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.financial

import android.speech.SpeechRecognizer
import org.junit.Assert.*
import org.junit.Test
import pl.gov.obywatel.android.*
import pl.gov.obywatel.android.ai.speech.dictation.dictationDiagnosticError

class FinanceSpeechDiagnosticsTest {
    @Test fun nbpMemoryHitDoesNotClaimNetworkRequestAndNeverLogsPayload() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        var calls = 0
        val repository = NbpRatesRepository(object : NbpHttpTransport {
            override fun get(url: String): String {
                calls++
                return """[{"table":"A","no":"PRIVATE-FIXTURE","effectiveDate":"2026-11-13","rates":[{"currency":"euro","code":"EUR","mid":4.3199}]}]"""
            }
        }).also { it.diagnosticLog = log }
        repository.latestTable(NbpTable.A)
        repository.latestTable(NbpTable.A)
        assertEquals(1, calls)
        assertEquals(1, log.state.value.events.count { it.stage == DiagnosticStage.NBP_TRANSPORT })
        assertEquals(1, log.state.value.events.count { it.stage == DiagnosticStage.NBP_CACHE_MEMORY_HIT })
        assertEquals(2, log.state.value.events.count { it.stage == DiagnosticStage.NBP_PAYLOAD })
        assertFalse(log.report().contains("PRIVATE-FIXTURE"))
        assertFalse(log.report().contains("4.3199"))
    }

    @Test fun invalidNbpPayloadIsSeparateFromTransport() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val repository = NbpRatesRepository(object : NbpHttpTransport {
            override fun get(url: String): String = "PRIVATE-MALFORMED"
        }).also { it.diagnosticLog = log }
        assertTrue(runCatching { repository.latestTable(NbpTable.A) }.isFailure)
        val events = log.state.value.events
        assertEquals(DiagnosticOutcome.OK, events.single { it.stage == DiagnosticStage.NBP_TRANSPORT }.outcome)
        assertEquals(DiagnosticError.PROTOCOL, events.single { it.stage == DiagnosticStage.NBP_PAYLOAD }.error)
        assertFalse(log.report().contains("PRIVATE-MALFORMED"))
    }

    @Test fun dictationErrorsDoNotConflatePermissionsAndUnavailableRuntime() {
        assertEquals(DiagnosticError.PERMISSION, dictationDiagnosticError(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS))
        assertEquals(DiagnosticError.TIMEOUT, dictationDiagnosticError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
        assertEquals(DiagnosticError.CONFLICT, dictationDiagnosticError(SpeechRecognizer.ERROR_RECOGNIZER_BUSY))
        assertEquals(DiagnosticError.SERVICE_UNAVAILABLE, dictationDiagnosticError(SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE))
        assertEquals(DiagnosticError.PROTOCOL, dictationDiagnosticError(SpeechRecognizer.ERROR_NO_MATCH))
    }
}
