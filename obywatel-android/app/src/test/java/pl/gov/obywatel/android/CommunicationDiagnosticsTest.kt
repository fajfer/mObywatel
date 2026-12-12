// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class CommunicationDiagnosticsTest {
    @Test fun operationCorrelationAndSingleTerminalResult() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.VERBOSE) }
        val a = CommunicationObservation(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS,
            DiagnosticStage.API_RESPONSE, log)
        val b = CommunicationObservation(DiagnosticComponent.CARDDAV, DiagnosticProtocol.HTTPS,
            DiagnosticStage.API_RESPONSE, log)
        b.failure(DiagnosticError.PROTOCOL)
        b.success()
        a.success()
        a.failure()
        val events = log.state.value.events
        assertEquals(4, events.size)
        assertTrue(events.all { it.operationId != null })
        assertEquals(2, events.map { it.operationId }.distinct().size)
        events.groupBy { it.operationId }.values.forEach {
            assertEquals(2, it.size)
            assertEquals(DiagnosticOutcome.START, it.first().outcome)
            assertNotEquals(DiagnosticOutcome.START, it.last().outcome)
        }
    }

    @Test fun operationTracksStartSuccessAndPreservesResult() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.VERBOSE) }
        val value = observeCommunication(DiagnosticComponent.AI, DiagnosticProtocol.LOCAL,
            DiagnosticStage.AI_GENERATION, log = log) { 42 }
        assertEquals(42, value)
        assertEquals(listOf(DiagnosticOutcome.START, DiagnosticOutcome.OK), log.state.value.events.map { it.outcome })
        assertEquals(DiagnosticLevel.VERBOSE, log.state.value.events.first().level)
        assertEquals(DiagnosticLevel.DEBUG, log.state.value.events.last().level)
    }

    @Test fun errorsAndCancellationNeverExposePrivateText() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.VERBOSE) }
        val secret = "PRIVATE prompt token example.org"
        val error = java.net.SocketTimeoutException(secret)
        assertSame(error, runCatching {
            observeCommunication(DiagnosticComponent.TOR, DiagnosticProtocol.SOCKS_HTTPS,
                DiagnosticStage.TOR_VERIFY, log = log) { throw error }
        }.exceptionOrNull())
        val cancelled = java.util.concurrent.CancellationException(secret)
        assertSame(cancelled, runCatching {
            observeCommunication(DiagnosticComponent.AI, DiagnosticProtocol.LOCAL,
                DiagnosticStage.AI_GENERATION, log = log) { throw cancelled }
        }.exceptionOrNull())
        assertEquals(DiagnosticError.TIMEOUT, log.state.value.events[1].error)
        assertEquals(DiagnosticOutcome.CANCELLED, log.state.value.events.last().outcome)
        assertFalse(log.report().contains(secret))
    }

    @Test fun payloadFailureIsDistinctFromHttpAndCredentials() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val failure = IllegalArgumentException("private-payload")
        assertSame(failure, runCatching {
            observeServicePayload(DiagnosticComponent.NEXTCLOUD, log) { throw failure }
        }.exceptionOrNull())
        assertEquals(DiagnosticStage.API_PAYLOAD_VALIDATION, log.state.value.events.single().stage)
        assertEquals(DiagnosticError.PROTOCOL, log.state.value.events.single().error)
        assertFalse(log.report().contains("private-payload"))
        assertEquals(7, observeServicePayload(DiagnosticComponent.CARDDAV, log) { 7 })
        assertEquals(DiagnosticOutcome.OK, log.state.value.events.last().outcome)
    }

    @Test fun payloadCancellationRemainsCancellation() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val cancelled = java.util.concurrent.CancellationException("private")
        assertSame(cancelled, runCatching {
            observeServicePayload(DiagnosticComponent.CARDDAV, log) { throw cancelled }
        }.exceptionOrNull())
        assertEquals(DiagnosticOutcome.CANCELLED, log.state.value.events.single().outcome)
    }

    @Test fun conflictIsNotClassifiedAsBadCredentials() {
        assertEquals(DiagnosticError.CONFLICT, communicationHttpError(409))
        assertEquals(DiagnosticError.CONFLICT, communicationHttpError(412))
        assertEquals(DiagnosticError.CONFLICT, diagnosticError(MailCardDavConflict()))
    }

    @Test fun httpStatusCategoriesDistinguishCommonServiceFailures() {
        assertEquals(DiagnosticError.AUTHENTICATION, communicationHttpError(401))
        assertEquals(DiagnosticError.PERMISSION, communicationHttpError(403))
        assertEquals(DiagnosticError.RATE_LIMIT, communicationHttpError(429))
        assertEquals(DiagnosticError.SERVER, communicationHttpError(503))
        assertEquals(DiagnosticError.HTTP_STATUS, communicationHttpError(404))
        assertNull(communicationHttpError(204))
        assertNull(communicationHttpError(302))
    }

    @Test fun torStateEventsAreTypedAndLevelsAreRespected() {
        val log = DiagnosticBuffer()
        recordTorDiagnostic(pl.gov.obywatel.android.network.tor.TorState.BOOTSTRAPPING, log)
        recordTorDiagnostic(pl.gov.obywatel.android.network.tor.TorState.READY, log)
        recordTorDiagnostic(pl.gov.obywatel.android.network.tor.TorState.FAILED, log)
        assertEquals(1, log.state.value.events.size)
        assertEquals(DiagnosticError.SERVICE_UNAVAILABLE, log.state.value.events.single().error)
        log.setLevel(DiagnosticLevel.VERBOSE)
        recordTorDiagnostic(pl.gov.obywatel.android.network.tor.TorState.BOOTSTRAPPING, log)
        recordTorDiagnostic(pl.gov.obywatel.android.network.tor.TorState.READY, log)
        assertEquals(DiagnosticOutcome.START, log.state.value.events[1].outcome)
        assertEquals(DiagnosticOutcome.OK, log.state.value.events[2].outcome)
    }
    @Test fun serviceCheckAcceptsOnlyHttpsWithoutCredentialsOrQuery() {
        assertEquals("https://example.invalid/moodle/", serviceCheckUrl("https://example.invalid/moodle/").toString())
        listOf("http://example.invalid/", "https://user:pass@example.invalid/",
            "https://example.invalid/?token=secret", "https://example.invalid/#fragment",
            "example.invalid", "").forEach { input ->
            assertTrue(runCatching { serviceCheckUrl(input) }.isFailure)
        }
    }

    @Test fun serviceCheckOutcomeDoesNotClaimLoginOrExposeAddress() {
        assertEquals("HTTP 200 — serwer odpowiedział. Nie sprawdzono logowania.", serviceCheckMessage(200))
        assertTrue(serviceCheckMessage(302).contains("nie śledzono"))
        assertTrue(serviceCheckMessage(401).contains("uwierzytelniania"))
        assertTrue(serviceCheckMessage(403).contains("odmówił"))
    }
}
