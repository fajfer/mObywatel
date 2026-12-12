// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.util.Locale

internal enum class MailAuthMechanism { LOGIN, PLAIN, XOAUTH2, OAUTHBEARER, CRAM_MD5, DIGEST_MD5, SCRAM_SHA_1, SCRAM_SHA_256, SCRAM_SHA_256_PLUS, NTLM, GSSAPI, EXTERNAL }
internal enum class MailCapability { IMAP4REV1, IMAP4REV2, LOGIN_DISABLED, IDLE, UIDPLUS, MOVE, NAMESPACE, CONDSTORE, QRESYNC, SASL_IR, STARTTLS, SIZE, SMTPUTF8, PIPELINING, EIGHT_BIT_MIME }
internal enum class MailTlsVersion { TLS_1_2, TLS_1_3, OTHER }
internal enum class MailCipherFamily { AES_GCM, AES_CBC, CHACHA20_POLY1305, OTHER }
internal enum class MailAuthRefusal { CREDENTIALS_REJECTED, AUTHORIZATION_DENIED, TEMPORARY_FAILURE, MECHANISM_REJECTED, ENCRYPTION_REQUIRED, EXPIRED, UNSPECIFIED }

internal data class MailCapabilitySummary(
    val capabilities: Set<MailCapability> = emptySet(),
    val mechanisms: Set<MailAuthMechanism> = emptySet()
) {
    fun reportFields(): String =
        "capabilities=" + capabilities.sortedBy { it.name }.joinToString(",").ifEmpty { "NONE_RECOGNIZED" } +
            " offeredAuth=" + mechanisms.sortedBy { it.name }.joinToString(",").ifEmpty { "NONE_RECOGNIZED" }
}

internal data class MailTlsSummary(val version: MailTlsVersion, val cipher: MailCipherFamily) {
    fun reportFields(): String = "tls=" + version.name + " cipher=" + cipher.name + " peerVerified=true"
}

internal fun mailTlsVersion(value: String): MailTlsVersion = when (value) {
    "TLSv1.2" -> MailTlsVersion.TLS_1_2
    "TLSv1.3" -> MailTlsVersion.TLS_1_3
    else -> MailTlsVersion.OTHER
}

internal fun mailCipherFamily(value: String): MailCipherFamily = when {
    value.startsWith("TLS_") && "_AES_" in value && "_GCM_" in value -> MailCipherFamily.AES_GCM
    value.startsWith("TLS_") && "_AES_" in value && "_CBC_" in value -> MailCipherFamily.AES_CBC
    value.startsWith("TLS_") && "_CHACHA20_POLY1305_" in value -> MailCipherFamily.CHACHA20_POLY1305
    else -> MailCipherFamily.OTHER
}

private fun knownAuth(token: String): MailAuthMechanism? = when (token.uppercase(Locale.ROOT)) {
    "LOGIN" -> MailAuthMechanism.LOGIN
    "PLAIN" -> MailAuthMechanism.PLAIN
    "XOAUTH2" -> MailAuthMechanism.XOAUTH2
    "OAUTHBEARER" -> MailAuthMechanism.OAUTHBEARER
    "CRAM-MD5" -> MailAuthMechanism.CRAM_MD5
    "DIGEST-MD5" -> MailAuthMechanism.DIGEST_MD5
    "SCRAM-SHA-1" -> MailAuthMechanism.SCRAM_SHA_1
    "SCRAM-SHA-256" -> MailAuthMechanism.SCRAM_SHA_256
    "SCRAM-SHA-256-PLUS" -> MailAuthMechanism.SCRAM_SHA_256_PLUS
    "NTLM" -> MailAuthMechanism.NTLM
    "GSSAPI" -> MailAuthMechanism.GSSAPI
    "EXTERNAL" -> MailAuthMechanism.EXTERNAL
    else -> null
}

private val tokenSeparator = Regex("[ \t]+")

internal fun parseImapCapabilities(lines: List<String>): MailCapabilitySummary {
    val caps = mutableSetOf<MailCapability>()
    val auth = mutableSetOf<MailAuthMechanism>()
    for (line in lines) {
        val tokens = line.trim().split(tokenSeparator)
        if (tokens.size < 2 || tokens[0] != "*" || !tokens[1].equals("CAPABILITY", true)) continue
        for (raw in tokens.drop(2)) {
            val token = raw.uppercase(Locale.ROOT)
            if (token.startsWith("AUTH=")) {
                knownAuth(token.removePrefix("AUTH="))?.let(auth::add)
                continue
            }
            when (token) {
                "IMAP4REV1" -> MailCapability.IMAP4REV1
                "IMAP4REV2" -> MailCapability.IMAP4REV2
                "LOGINDISABLED" -> MailCapability.LOGIN_DISABLED
                "IDLE" -> MailCapability.IDLE
                "UIDPLUS" -> MailCapability.UIDPLUS
                "MOVE" -> MailCapability.MOVE
                "NAMESPACE" -> MailCapability.NAMESPACE
                "CONDSTORE" -> MailCapability.CONDSTORE
                "QRESYNC" -> MailCapability.QRESYNC
                "SASL-IR" -> MailCapability.SASL_IR
                "STARTTLS" -> MailCapability.STARTTLS
                else -> null
            }?.let(caps::add)
        }
    }
    return MailCapabilitySummary(caps.toSet(), auth.toSet())
}

internal fun parseSmtpCapabilities(lines: List<String>): MailCapabilitySummary {
    val caps = mutableSetOf<MailCapability>()
    val auth = mutableSetOf<MailAuthMechanism>()
    // EHLO's first response line is the greeting, not an extension.
    for (line in lines.drop(1)) {
        if (!line.startsWith("250-") && !line.startsWith("250 ")) continue
        val tokens = line.drop(4).trim().split(tokenSeparator)
        val name = tokens.first().uppercase(Locale.ROOT)
        if (name == "AUTH" || name.startsWith("AUTH=")) {
            if (name.startsWith("AUTH=")) knownAuth(name.removePrefix("AUTH="))?.let(auth::add)
            tokens.drop(1).mapNotNull(::knownAuth).forEach(auth::add)
        } else {
            when (name) {
                "STARTTLS" -> MailCapability.STARTTLS
                "SIZE" -> MailCapability.SIZE
                "SMTPUTF8" -> MailCapability.SMTPUTF8
                "PIPELINING" -> MailCapability.PIPELINING
                "8BITMIME" -> MailCapability.EIGHT_BIT_MIME
                else -> null
            }?.let(caps::add)
        }
    }
    return MailCapabilitySummary(caps.toSet(), auth.toSet())
}

/** Classify only explicit protocol codes; never return a fragment of the response.
 * A generic rejection cannot distinguish a bad password from provider policy. */
internal fun classifyMailAuthRefusal(protocol: DiagnosticProtocol, message: String?): MailAuthRefusal {
    val value = message.orEmpty().take(512).trimStart()
    return when (protocol) {
        DiagnosticProtocol.IMAP_TLS, DiagnosticProtocol.IMAP_STARTTLS -> {
            val code = Regex("^(?:(?:[A-Z0-9][A-Z0-9._-]{0,31}[ \t]+)?(?:NO|BAD|BYE)[ \t]+)?\\[([A-Z]+)\\]", RegexOption.IGNORE_CASE)
                .find(value)?.groupValues?.get(1)?.uppercase(Locale.ROOT)
            when (code) {
                "AUTHENTICATIONFAILED" -> MailAuthRefusal.CREDENTIALS_REJECTED
                "AUTHORIZATIONFAILED", "NOPERM" -> MailAuthRefusal.AUTHORIZATION_DENIED
                "UNAVAILABLE", "INUSE", "LIMIT" -> MailAuthRefusal.TEMPORARY_FAILURE
                "PRIVACYREQUIRED" -> MailAuthRefusal.ENCRYPTION_REQUIRED
                "EXPIRED" -> MailAuthRefusal.EXPIRED
                else -> MailAuthRefusal.UNSPECIFIED
            }
        }
        DiagnosticProtocol.SMTP_TLS, DiagnosticProtocol.SMTP_STARTTLS -> {
            val reply = Regex("^(\\d{3})(?=[ -]|$)(?:[ -]+([245]\\.\\d{1,3}\\.\\d{1,3})(?:\\s|$))?")
                .find(value)
            when (reply?.groupValues?.get(2)) {
                "5.7.8" -> MailAuthRefusal.CREDENTIALS_REJECTED
                "5.7.9" -> MailAuthRefusal.MECHANISM_REJECTED
                "5.7.11" -> MailAuthRefusal.ENCRYPTION_REQUIRED
                else -> when (reply?.groupValues?.get(1)) {
                    "454" -> MailAuthRefusal.TEMPORARY_FAILURE
                    "534" -> MailAuthRefusal.MECHANISM_REJECTED
                    "538" -> MailAuthRefusal.ENCRYPTION_REQUIRED
                    else -> MailAuthRefusal.UNSPECIFIED
                }
            }
        }
        else -> MailAuthRefusal.UNSPECIFIED
    }
}

internal fun mailAuthRefusalFromFailure(protocol: DiagnosticProtocol, failure: Throwable): MailAuthRefusal? {
    if (diagnosticError(failure) != DiagnosticError.AUTHENTICATION) return null
    return generateSequence(failure) { it.cause }.take(12)
        .filterIsInstance<jakarta.mail.AuthenticationFailedException>()
        .map { classifyMailAuthRefusal(protocol, it.message) }
        .firstOrNull { it != MailAuthRefusal.UNSPECIFIED } ?: MailAuthRefusal.UNSPECIFIED
}

internal fun mailAuthenticationFailureMessage(protocol: DiagnosticProtocol, failure: Throwable): String =
    when (mailAuthRefusalFromFailure(protocol, failure)) {
        MailAuthRefusal.CREDENTIALS_REJECTED -> "Serwer odrzucił dane uwierzytelniające. Nie dowodzi to błędnego hasła; sprawdź zgodność metody logowania z działającym klientem."
        MailAuthRefusal.AUTHORIZATION_DENIED -> "Serwer odmówił uprawnienia do logowania lub wybranej tożsamości."
        MailAuthRefusal.TEMPORARY_FAILURE -> "Serwer zgłosił tymczasową niedostępność uwierzytelniania. Nie ponawiaj wielokrotnie próby."
        MailAuthRefusal.MECHANISM_REJECTED -> "Serwer odrzucił mechanizm uwierzytelniania ze względu na wymagania bezpieczeństwa."
        MailAuthRefusal.ENCRYPTION_REQUIRED -> "Serwer wymaga szyfrowania dla wybranej metody logowania. Nie wyłączaj TLS."
        MailAuthRefusal.EXPIRED -> "Serwer zgłosił wygaśnięcie danych uwierzytelniających."
        MailAuthRefusal.UNSPECIFIED -> "Logowanie odrzucone bez rozpoznanego szczegółowego kodu. Nie oznacza to automatycznie błędnego hasła. Sprawdź test TCP/TLS/CAPABILITY oraz źródło danych logowania; porównaj ustawienia z działającym klientem."
        null -> incomingMailFailureMessage(failure)
    }
