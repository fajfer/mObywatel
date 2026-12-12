// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class MailSettingsPreflightDiagnosticsTest {
    private val account = MailAccountConfig(imapHost = "example.invalid", imapPort = "993")

    @Test fun credentialSourceIsTypedAndEnteredPasswordTakesPriority() {
        val log = DiagnosticBuffer().also { it.setLevel(DiagnosticLevel.DEBUG) }
        val config = account.copy(address = "private-user@example.org")
        val entered = " private-password "
        assertEquals(entered, selectMailPasswordWithDiagnostics(config, false, entered, log) { error("must not read stored password") })
        assertEquals(MailCredentialSelection(MailLoginSource.ACCOUNT_ADDRESS, MailPasswordSource.ENTERED),
            log.state.value.events.last().credentialSelection)
        assertEquals("saved-private", selectMailPasswordWithDiagnostics(config.copy(login = "private-login"), false, "", log) { "saved-private" })
        assertEquals(MailCredentialSelection(MailLoginSource.EXPLICIT_LOGIN, MailPasswordSource.SAVED),
            log.state.value.events.last().credentialSelection)
        assertEquals("", selectMailPasswordWithDiagnostics(config, false, "", log) { null })
        assertEquals(DiagnosticError.CONFIGURATION, log.state.value.events.last().error)
        assertEquals(MailPasswordSource.UNAVAILABLE, log.state.value.events.last().credentialSelection?.password)
        assertFalse(log.report().contains("private"))
        assertTrue(log.report().contains("loginSource=ACCOUNT_ADDRESS passwordSource=ENTERED"))
    }

    @Test fun missingPasswordIsDistinguishedFromNetworkAuthenticationFailure() {
        val log = DiagnosticBuffer()
        log.setLevel(DiagnosticLevel.VERBOSE)
        assertNull(diagnoseMailSettingsPreflight<String>(account, false, log) { null })
        val events = log.state.value.events
        assertEquals(listOf(DiagnosticOutcome.START, DiagnosticOutcome.ERROR), events.map { it.outcome })
        assertEquals(DiagnosticStage.APPLICATION, events.last().stage)
        assertEquals(DiagnosticError.CONFIGURATION, events.last().error)
        assertEquals(DiagnosticProtocol.IMAP_TLS, events.last().protocol)
    }

    @Test fun successfulPreflightPreservesExactValueWithoutRecordingIt() {
        val log = DiagnosticBuffer()
        log.setLevel(DiagnosticLevel.DEBUG)
        val secret = " synthetic-secret-fixture 🔑 "
        assertSame(secret, diagnoseMailSettingsPreflight(account, true, log) { secret })
        assertEquals(DiagnosticOutcome.OK, log.state.value.events.single().outcome)
        assertFalse(log.report().contains("synthetic-secret-fixture"))
        assertFalse(log.report().contains("example.invalid"))
    }

    @Test fun malformedPortAndExceptionAreNotRenderedInReport() {
        val log = DiagnosticBuffer()
        val failure = IllegalArgumentException("fixture-secret-invalid")
        val caught = runCatching {
            diagnoseMailSettingsPreflight<String>(account.copy(imapPort = "invalid"), false, log) { throw failure }
        }.exceptionOrNull()
        assertSame(failure, caught)
        assertEquals(DiagnosticError.CONFIGURATION, log.state.value.events.single().error)
        assertNull(log.state.value.events.single().port)
        assertFalse(log.report().contains("fixture-secret"))
    }

    @Test fun cancellationRemainsCancellationAndIsNotReportedAsError() {
        val log = DiagnosticBuffer()
        log.setLevel(DiagnosticLevel.DEBUG)
        val cancellation = java.util.concurrent.CancellationException("fixture")
        val caught = runCatching {
            diagnoseMailSettingsPreflight<String>(account, false, log) { throw cancellation }
        }.exceptionOrNull()
        assertSame(cancellation, caught)
        assertEquals(DiagnosticOutcome.CANCELLED, log.state.value.events.single().outcome)
    }
}
