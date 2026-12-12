// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

/** Configuration observation only; this does not assert that a TLS handshake occurred. */
internal data class MailDiagnosticEndpoint(
    val protocol: DiagnosticProtocol,
    val auth: DiagnosticAuth,
    val port: Int?
)

internal fun mailDiagnosticEndpoint(account: MailAccountConfig, outgoing: Boolean = false): MailDiagnosticEndpoint {
    val port = (if (outgoing) account.smtpPort else if (account.imapHost.isBlank())
        account.pop3Port else account.imapPort).toIntOrNull()?.takeIf { it in 1..65535 }
    val protocol = when {
        outgoing && account.smtpStartTls -> DiagnosticProtocol.SMTP_STARTTLS
        outgoing -> DiagnosticProtocol.SMTP_TLS
        account.imapHost.isBlank() -> DiagnosticProtocol.POP3_TLS
        port == 143 -> DiagnosticProtocol.IMAP_STARTTLS
        else -> DiagnosticProtocol.IMAP_TLS
    }
    val auth = when {
        outgoing -> smtpDiagnosticAuth(account.smtpPasswordMode)
        account.imapHost.isBlank() -> DiagnosticAuth.POP_DEFAULT
        else -> imapDiagnosticAuth(account.imapPasswordMode)
    }
    return MailDiagnosticEndpoint(protocol, auth, port)
}
