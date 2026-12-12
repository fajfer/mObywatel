// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.util.concurrent.CancellationException

/** Local settings validation and credential selection, not a network login attempt.
 * Null indicates that no password was available for the selected endpoint.
 * Only typed diagnostics are recorded; values returned by the callback are never logged.
 */
internal fun <T : Any> diagnoseMailSettingsPreflight(
    account: MailAccountConfig,
    outgoing: Boolean,
    log: DiagnosticBuffer = AppDiagnostics.log,
    prepare: () -> T?
): T? {
    val port = when {
        outgoing -> account.smtpPort.toIntOrNull()
        account.imapHost.isNotBlank() -> account.imapPort.toIntOrNull()
        else -> account.pop3Port.toIntOrNull()
    }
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
    val start = System.nanoTime()
    fun elapsed() = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(0)
    val stage = DiagnosticStage.APPLICATION
    log.record(DiagnosticLevel.VERBOSE, DiagnosticComponent.MAIL, protocol, stage,
        DiagnosticOutcome.START, auth, port)
    return try {
        val result = prepare()
        log.record(if (result == null) DiagnosticLevel.ERROR else DiagnosticLevel.DEBUG,
            DiagnosticComponent.MAIL, protocol, stage,
            if (result == null) DiagnosticOutcome.ERROR else DiagnosticOutcome.OK,
            auth, port, elapsed(), if (result == null) DiagnosticError.CONFIGURATION else null)
        result
    } catch (cancelled: CancellationException) {
        log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.MAIL, protocol, stage,
            DiagnosticOutcome.CANCELLED, auth, port, elapsed())
        throw cancelled
    } catch (failure: Exception) {
        log.record(DiagnosticLevel.ERROR, DiagnosticComponent.MAIL, protocol, stage,
            DiagnosticOutcome.ERROR, auth, port, elapsed(), diagnosticError(failure))
        throw failure
    }
}


// Record only enum values, never login or password contents, lengths or hashes.
internal enum class MailLoginSource { EXPLICIT_LOGIN, ACCOUNT_ADDRESS, MISSING }
internal enum class MailPasswordSource { ENTERED, SAVED, UNAVAILABLE }
internal data class MailCredentialSelection(val login: MailLoginSource, val password: MailPasswordSource) {
    fun reportFields(): String = "loginSource=" + login.name + " passwordSource=" + password.name
}

internal fun selectMailPasswordWithDiagnostics(
    account: MailAccountConfig,
    outgoing: Boolean,
    entered: String,
    log: DiagnosticBuffer = AppDiagnostics.log,
    saved: () -> String?
): String {
    val loginSource = when {
        account.login.isNotBlank() -> MailLoginSource.EXPLICIT_LOGIN
        account.address.isNotBlank() -> MailLoginSource.ACCOUNT_ADDRESS
        else -> MailLoginSource.MISSING
    }
    val protocol = when {
        outgoing && account.smtpStartTls -> DiagnosticProtocol.SMTP_STARTTLS
        outgoing -> DiagnosticProtocol.SMTP_TLS
        account.imapHost.isBlank() -> DiagnosticProtocol.POP3_TLS
        account.imapPort.toIntOrNull() == 143 -> DiagnosticProtocol.IMAP_STARTTLS
        else -> DiagnosticProtocol.IMAP_TLS
    }
    val port = (if (outgoing) account.smtpPort else if (account.imapHost.isBlank()) account.pop3Port else account.imapPort).toIntOrNull()
    val password = selectedMailPassword(entered, saved)
    val source = when {
        entered.isNotEmpty() -> MailPasswordSource.ENTERED
        password.isNotEmpty() -> MailPasswordSource.SAVED
        else -> MailPasswordSource.UNAVAILABLE
    }
    val usable = loginSource != MailLoginSource.MISSING && source != MailPasswordSource.UNAVAILABLE
    log.record(if (usable) DiagnosticLevel.DEBUG else DiagnosticLevel.ERROR,
        DiagnosticComponent.MAIL, protocol, DiagnosticStage.CREDENTIAL_SELECTION,
        if (usable) DiagnosticOutcome.OK else DiagnosticOutcome.ERROR, port = port,
        error = if (usable) null else DiagnosticError.CONFIGURATION,
        credentialSelection = MailCredentialSelection(loginSource, source))
    return password
}
