// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.io.ByteArrayInputStream
import org.junit.Assert.*
import org.junit.Test

class MailDiagnosticEndpointTest {
    private val account = MailAccountConfig(imapHost = "fixture.invalid", imapPort = "993")

    @Test fun selectedPolicyDistinguishesTlsAndStartTlsWithoutNetwork() {
        assertEquals(DiagnosticProtocol.IMAP_TLS, mailDiagnosticEndpoint(account).protocol)
        assertEquals(DiagnosticProtocol.IMAP_STARTTLS, mailDiagnosticEndpoint(account.copy(imapPort = "143")).protocol)
        assertEquals(DiagnosticProtocol.POP3_TLS,
            mailDiagnosticEndpoint(account.copy(imapHost = "", pop3Port = "995")).protocol)
        assertEquals(DiagnosticProtocol.SMTP_STARTTLS, mailDiagnosticEndpoint(account.copy(smtpStartTls = true), true).protocol)
        assertEquals(DiagnosticProtocol.SMTP_TLS, mailDiagnosticEndpoint(account.copy(smtpStartTls = false), true).protocol)
        assertNull(mailDiagnosticEndpoint(account.copy(imapPort = "65536")).port)
    }

    @Test fun preflightUsesOneLocalOperationIdForBothEvents() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.VERBOSE) }
        assertEquals("synthetic-value", diagnoseMailSettingsPreflight(account.copy(imapPort = "143"), false, log) { "synthetic-value" })
        val events = log.state.value.events
        assertEquals(2, events.size)
        assertNotNull(events.first().operationId)
        assertEquals(events.first().operationId, events.last().operationId)
        assertTrue(events.all { it.protocol == DiagnosticProtocol.IMAP_STARTTLS })
        assertFalse(log.report().contains("synthetic-value"))
    }

    @Test fun folderDataIsNeverIncludedInReport() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.VERBOSE) }
        val value = listOf("private-fixture-folder")
        assertSame(value, observeMailData(account, DiagnosticStage.MAIL_FOLDER_LIST, log) { value })
        assertEquals(listOf(DiagnosticOutcome.START, DiagnosticOutcome.OK), log.state.value.events.map { it.outcome })
        assertFalse(log.report().contains("private-fixture"))
        assertFalse(log.report().contains("fixture.invalid"))
    }

    @Test fun attachmentReadLimitIsTypedAndExistingExceptionIsPreserved() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val failure = runCatching {
            observeMailData(account, DiagnosticStage.MAIL_ATTACHMENT_READ, log) {
                readMailBytes(ByteArrayInputStream(byteArrayOf(1, 2, 3)), 2)
            }
        }.exceptionOrNull()
        assertTrue(failure is MailAttachmentLimitExceeded)
        assertTrue(failure is IllegalArgumentException)
        assertEquals(listOf(DiagnosticStage.MAIL_ATTACHMENT_READ, DiagnosticStage.MAIL_ATTACHMENT_LIMIT),
            log.state.value.events.map { it.stage })
        assertTrue(log.state.value.events.all { it.outcome == DiagnosticOutcome.ERROR })
    }
}
