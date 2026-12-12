// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class AppDiagnosticsTest {
    private fun DiagnosticBuffer.emit(level: DiagnosticLevel) = record(level,
        DiagnosticComponent.MAIL, DiagnosticProtocol.IMAP_TLS, DiagnosticStage.CONNECT_AND_AUTH,
        DiagnosticOutcome.ERROR, DiagnosticAuth.LOGIN, 993, 17, DiagnosticError.AUTHENTICATION)

    @Test fun severityThresholdAndOffAreRespected() {
        val log = DiagnosticBuffer()
        log.emit(DiagnosticLevel.DEBUG)
        log.emit(DiagnosticLevel.ERROR)
        assertEquals(listOf(DiagnosticLevel.ERROR), log.state.value.events.map { it.level })
        log.setLevel(DiagnosticLevel.DEBUG)
        log.emit(DiagnosticLevel.VERBOSE)
        log.emit(DiagnosticLevel.DEBUG)
        assertEquals(2, log.state.value.events.size)
        log.setLevel(DiagnosticLevel.VERBOSE)
        log.emit(DiagnosticLevel.VERBOSE)
        assertEquals(3, log.state.value.events.size)
        log.setLevel(DiagnosticLevel.OFF)
        log.emit(DiagnosticLevel.ERROR)
        assertEquals(3, log.state.value.events.size)
        log.clear()
        assertTrue(log.state.value.events.isEmpty())
        assertEquals(DiagnosticLevel.OFF, log.state.value.level)
    }

    @Test fun bufferIsBoundedAndReportsTypedFields() {
        val log = DiagnosticBuffer(2)
        repeat(3) { log.emit(DiagnosticLevel.ERROR) }
        assertEquals(listOf(2L, 3L), log.state.value.events.map { it.sequence })
        assertTrue(log.report().contains("auth=LOGIN port=993 elapsed=17ms error=AUTHENTICATION"))
        assertEquals(2, log.report().lines().size)
    }

    @Test fun evictionCounterCountsOnlyRecordedEventsAndResetsOnClear() {
        val log = DiagnosticBuffer(2)
        repeat(5) { log.emit(DiagnosticLevel.ERROR) }
        assertEquals(3L, log.state.value.evictedEvents)
        log.emit(DiagnosticLevel.DEBUG)
        assertEquals(3L, log.state.value.evictedEvents)
        log.setLevel(DiagnosticLevel.OFF)
        log.emit(DiagnosticLevel.ERROR)
        assertEquals(3L, log.state.value.evictedEvents)
        log.clear()
        assertEquals(0L, log.state.value.evictedEvents)
        assertTrue(log.state.value.events.isEmpty())
    }

    @Test fun diagnosticsNeverRenderRawServerResponse() {
        val secret = "PRIVATE-RESPONSE-test@example.org"
        val error = jakarta.mail.AuthenticationFailedException(secret)
        assertEquals(DiagnosticError.AUTHENTICATION, diagnosticError(error))
        error.setNextException(javax.net.ssl.SSLHandshakeException(secret))
        assertEquals(DiagnosticError.TLS, diagnosticError(error))
        val log = DiagnosticBuffer()
        log.record(DiagnosticLevel.ERROR, DiagnosticComponent.MAIL, DiagnosticProtocol.IMAP_TLS,
            DiagnosticStage.CONNECT_AND_AUTH, DiagnosticOutcome.ERROR,
            error = diagnosticError(error))
        assertFalse(log.report().contains(secret))
        assertTrue(log.report().contains("error=TLS"))
    }

    @Test fun invalidPortAndNegativeDurationAreNotPreserved() {
        val log = DiagnosticBuffer()
        log.record(DiagnosticLevel.ERROR, DiagnosticComponent.MAIL, DiagnosticProtocol.IMAP_TLS,
            DiagnosticStage.CONNECT_AND_AUTH, DiagnosticOutcome.ERROR,
            port = 65536, elapsedMillis = -1)
        val event = log.state.value.events.single()
        assertNull(event.port)
        assertEquals(0L, event.elapsedMillis)
    }
    @Test fun connectionErrorsAreClassifiedWithoutRawDetails() {
        val privateDetail = "synthetic-private-host"
        val failures = listOf(
            java.net.ConnectException(privateDetail),
            java.net.NoRouteToHostException(privateDetail),
            java.net.SocketException(privateDetail)
        )
        failures.forEach { failure ->
            assertEquals(DiagnosticError.CONNECTION, diagnosticError(failure))
            assertEquals(DiagnosticError.CONNECTION, diagnosticError(jakarta.mail.MessagingException("wrapper", failure)))
        }
        assertEquals(DiagnosticError.TIMEOUT, diagnosticError(java.net.SocketTimeoutException(privateDetail)))
        assertEquals(DiagnosticError.TLS, diagnosticError(javax.net.ssl.SSLException(privateDetail)))
    }
}
