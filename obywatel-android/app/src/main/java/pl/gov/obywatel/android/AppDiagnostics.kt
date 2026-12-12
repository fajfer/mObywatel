// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.time.Instant
import java.util.concurrent.CancellationException
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class DiagnosticLevel { OFF, ERROR, DEBUG, VERBOSE }
internal enum class DiagnosticComponent { MAIL, APP, NEXTCLOUD, CARDDAV, TOR, AI, MOODLE, JOOMLA, CHATGPT, QR_TRANSFER, BACKUP, OCR, PDF, JSON_CATALOG, NOTIFICATIONS, FINANCE, ASR, TTS, MEDICAL }
internal enum class DiagnosticProtocol { IMAP_TLS, IMAP_STARTTLS, POP3_TLS, SMTP_TLS, SMTP_STARTTLS, NONE, HTTPS, SOCKS_HTTPS, DIRECT_HTTPS, LOCAL }
internal enum class DiagnosticAuth { AUTO, LOGIN, PLAIN, POP_DEFAULT, NONE }
internal enum class DiagnosticStage { CONNECT_AND_AUTH, TCP_CONNECT, CREDENTIAL_SELECTION, OPEN_INBOX, READ_INBOX, SUBMIT, APPLICATION, HTTP_REQUEST, TLS_HANDSHAKE, CAPABILITY_DISCOVERY, TOR_START, TOR_BOOTSTRAP, TOR_READY, TOR_STOP, TOR_RUNTIME, TOR_VERIFY, AI_GENERATION, AI_MODEL_DOWNLOAD, EXTERNAL_HANDOFF, APP_LAUNCH, WEB_LINK_DISPATCH, HANDOFF_PREPARE, SHARE_CHOOSER, REPLY_VALIDATION, HANDOFF_END, SERVICE_CHECK, API_RESPONSE, FILE_LIST, CALENDAR, NOTES, TABLES, MOTION_OBSERVER_REGISTRATION, DNS_LOOKUP, HTTP_TRANSPORT, HTTP_CONNECTION_ACQUIRED, HTTP_REQUEST_HEADERS, HTTP_REQUEST_BODY, HTTP_RESPONSE_HEADERS, HTTP_RESPONSE_BODY, QR_READ_FILE, QR_ENCODE, QR_RENDER, QR_RECEIVE_VALIDATION, QR_WRITE_FILE, QR_CAMERA_PERMISSION, BACKUP_PREFLIGHT, AI_CATALOG_CHECK, AI_MODEL_VERIFY, AI_MODEL_COMPATIBILITY, AI_MODEL_COMMIT, API_PAYLOAD_VALIDATION, NEXTCLOUD_ACCOUNT_CHECK, TABLE_LIST, TABLE_COLUMNS, TABLE_ROWS, TABLE_CREATE, TABLE_UPDATE, TABLE_DELETE, CARDDAV_INCREMENTAL, CARDDAV_FALLBACK, CARDDAV_BOOK, CARDDAV_DOWNLOAD, CARDDAV_UPLOAD, CARDDAV_HOME, DOCUMENT_INPUT_VALIDATION, OCR_RECOGNITION, BARCODE_RECOGNITION, FIELD_EXTRACTION, FIELD_VALIDATION, DOCUMENT_TRANSLATION, PDF_OPEN, PDF_RENDER, PDF_TEXT_LAYER, PDF_IMAGE_LAYER, OCR_MODEL_INSTALL, OCR_MODEL_INIT, BACKUP_COLLECT, BACKUP_SERIALIZE, BACKUP_ENCRYPT, BACKUP_WRITE, BACKUP_READ, BACKUP_VERIFY, BACKUP_COMMIT, BACKUP_DECRYPT, BACKUP_DECODE, LLM_REQUEST_VALIDATION, LLM_ADMISSION, LLM_MODEL_RESOLVE, LLM_NATIVE_INIT, LLM_MODEL_LOAD, LLM_CONTEXT_PREPARE, LLM_TOKEN_GENERATION, LLM_NATIVE_RELEASE, CATALOG_REVISION, CATALOG_LISTING, CATALOG_MANIFEST, CATALOG_BLOB_VERIFY, CATALOG_CACHE_LOAD, CATALOG_COMPATIBILITY, CATALOG_COMMIT, CATALOG_NO_CHANGE, CATALOG_DISABLED, CATALOG_RESET_WON, CATALOG_SCHEMA_REJECTED, CATALOG_SCHEDULE, NOTIFICATION_SCHEDULE, NOTIFICATION_CANCEL, NOTIFICATION_DISABLED, NOTIFICATION_UNAVAILABLE, NOTIFICATION_PERMISSION, NOTIFICATION_PLAN, NOTIFICATION_NO_DUE, NOTIFICATION_SYSTEM_DELIVERY, NOTIFICATION_MARK_DUE, NOTIFICATION_STORE, NOTIFICATION_MIRROR, NBP_TRANSPORT, NBP_HTTP_STATUS, NBP_BODY_READ, NBP_CACHE_MEMORY_HIT, NBP_CACHE_DISK_HIT, NBP_CACHE_MISS, NBP_CACHE_READ, NBP_CACHE_WRITE, NBP_PAYLOAD, BANK_CSV_DECODE, BANK_CSV_PARSE, BANK_XML_PARSE, FINANCE_REPORT_WRITE, ASR_INIT, ASR_RECOGNIZE, ASR_RELEASE, TTS_SEGMENT, TTS_SYNTHESIZE, TTS_WAVE_WRITE, MEDICAL_ARCHIVE_ABSENT, MEDICAL_ARCHIVE_READ, MEDICAL_KEY_ACCESS, MEDICAL_ARCHIVE_DECRYPT, MEDICAL_ARCHIVE_DECODE, MEDICAL_ARCHIVE_SERIALIZE, MEDICAL_ARCHIVE_ENCRYPT, MEDICAL_ARCHIVE_WRITE, MEDICAL_IMPORT_VALIDATE, MEDICAL_TRANSLATION_INIT, MEDICAL_TRANSLATION_MODEL_CHECK, MEDICAL_TRANSLATION_MODEL_DOWNLOAD, MEDICAL_TRANSLATE, MEDICAL_TRANSLATION_RELEASE, HTTP_CONNECTION_PREVIOUSLY_OBSERVED, HTTP_CONNECTION_CONNECT_OBSERVED, HTTP_CONNECTION_ORIGIN_UNOBSERVED, NETWORK_OBSERVATION, NETWORK_TRANSPORT_CHANGE, MAIL_FOLDER_LIST, MAIL_FOLDER_OPEN, MAIL_ATTACHMENT_LIST, MAIL_ATTACHMENT_READ, MAIL_ATTACHMENT_WRITE, MAIL_ATTACHMENT_LIMIT, APP_MEMORY_SAMPLE, APP_ACTIVITY_COMPOSITION, APP_TAB_COMPOSITION }
internal enum class DiagnosticOutcome { START, OK, ERROR, CANCELLED }
internal enum class DiagnosticError { AUTHENTICATION, TLS, DNS, TIMEOUT, CONNECTION, CONFIGURATION, MAIL, OTHER, HTTP_STATUS, PERMISSION, RATE_LIMIT, SERVER, SERVICE_UNAVAILABLE, PROTOCOL, CONFLICT }

// Only typed, non-personal fields are accepted. No hostnames, addresses, passwords,
// message content, raw exception messages, stack traces or protocol transcripts.
internal data class DiagnosticEvent(
    val sequence: Long,
    val timestampMillis: Long,
    val level: DiagnosticLevel,
    val component: DiagnosticComponent,
    val protocol: DiagnosticProtocol,
    val stage: DiagnosticStage,
    val outcome: DiagnosticOutcome,
    val auth: DiagnosticAuth,
    val port: Int?,
    val elapsedMillis: Long?,
    val error: DiagnosticError?,
    val httpStatus: Int? = null,
    val tls: MailTlsSummary? = null,
    val mailCapabilities: MailCapabilitySummary? = null,
    val authRefusal: MailAuthRefusal? = null,
    val credentialSelection: MailCredentialSelection? = null,
    val operationId: Long? = null,
    val network: DiagnosticNetworkSnapshot? = null,
    val llmMetrics: DiagnosticLlmMetrics? = null,
    val memorySample: DiagnosticMemorySample? = null
) {
    fun reportLine(): String = buildString {
        append(Instant.ofEpochMilli(timestampMillis)).append(" #").append(sequence)
        append(" ").append(level).append(" ").append(component)
        append(" ").append(protocol).append(" ").append(stage).append(" ").append(outcome)
        if (auth != DiagnosticAuth.NONE) append(" auth=").append(auth)
        port?.let { append(" port=").append(it) }
        elapsedMillis?.let { append(" elapsed=").append(it).append("ms") }
        error?.let { append(" error=").append(it) }
        httpStatus?.let { append(" http=").append(it) }
        tls?.let { append(" ").append(it.reportFields()) }
        mailCapabilities?.let { append(" ").append(it.reportFields()) }
        authRefusal?.let { append(" refusal=").append(it.name) }
        credentialSelection?.let { append(" ").append(it.reportFields()) }
        operationId?.let { append(" operation=").append(it) }
        network?.let { append(" ").append(it.reportFields()) }
        llmMetrics?.let { append(" ").append(it.reportFields()) }
        memorySample?.let { append(" ").append(it.reportFields()) }
    }
}

internal data class DiagnosticState(
    val level: DiagnosticLevel = DiagnosticLevel.ERROR,
    val events: List<DiagnosticEvent> = emptyList(),
    val evictedEvents: Long = 0,
    val notificationEvents: List<DiagnosticEvent> = events.filter { it.level == DiagnosticLevel.DEBUG || it.level == DiagnosticLevel.ERROR },
    val evictedNotificationEvents: Long = 0,
    val acknowledgedNotificationSequence: Long = 0,
    val notificationCapacity: Int = 1000
)

/** Process-local, bounded, thread-safe diagnostic buffer. Never writes to logcat or network. */
internal class DiagnosticBuffer(private val capacity: Int = 300, notificationCapacity: Int = capacity) {
    init { require(capacity in 1..1000); require(notificationCapacity in 1..2000) }
    private var sequence = 0L
    private val mutable = MutableStateFlow(DiagnosticState(notificationCapacity = notificationCapacity))
    val state: StateFlow<DiagnosticState> = mutable.asStateFlow()

    @Synchronized fun setLevel(level: DiagnosticLevel) {
        mutable.value = mutable.value.copy(level = level)
    }

    @Synchronized fun setNotificationCapacity(value: Int) {
        require(value in 1..2000)
        val current = mutable.value
        val retained = current.notificationEvents.takeLast(value)
        mutable.value = current.copy(notificationCapacity = value, notificationEvents = retained,
            evictedNotificationEvents = current.evictedNotificationEvents + (current.notificationEvents.size - retained.size))
    }

    @Synchronized fun clear() {
        mutable.value = mutable.value.copy(events = emptyList(), evictedEvents = 0,
            notificationEvents = emptyList(), evictedNotificationEvents = 0,
            acknowledgedNotificationSequence = sequence)
    }

    /** Acknowledge only the snapshot explicitly seen by the user; concurrent arrivals remain new. */
    @Synchronized fun acknowledgeNotifications(upTo: Long) {
        val current = mutable.value
        val latest = current.notificationEvents.lastOrNull()?.sequence ?: return
        val acknowledged = upTo.coerceAtMost(latest).coerceAtLeast(current.acknowledgedNotificationSequence)
        if (acknowledged != current.acknowledgedNotificationSequence)
            mutable.value = current.copy(acknowledgedNotificationSequence = acknowledged)
    }

    @Synchronized fun record(
        level: DiagnosticLevel,
        component: DiagnosticComponent,
        protocol: DiagnosticProtocol,
        stage: DiagnosticStage,
        outcome: DiagnosticOutcome,
        auth: DiagnosticAuth = DiagnosticAuth.NONE,
        port: Int? = null,
        elapsedMillis: Long? = null,
        error: DiagnosticError? = null,
        httpStatus: Int? = null,
        tls: MailTlsSummary? = null,
        mailCapabilities: MailCapabilitySummary? = null,
        authRefusal: MailAuthRefusal? = null,
        credentialSelection: MailCredentialSelection? = null,
        operationId: Long? = null,
        network: DiagnosticNetworkSnapshot? = null,
        llmMetrics: DiagnosticLlmMetrics? = null,
        memorySample: DiagnosticMemorySample? = null
    ) {
        val current = mutable.value
        if (level == DiagnosticLevel.OFF || current.level == DiagnosticLevel.OFF ||
            level.ordinal > current.level.ordinal) return
        val event = DiagnosticEvent(++sequence, System.currentTimeMillis(), level, component,
            protocol, stage, outcome, auth, port?.takeIf { it in 1..65535 },
            elapsedMillis?.coerceAtLeast(0), error, httpStatus?.takeIf { it in 100..599 }, tls,
            mailCapabilities?.let { MailCapabilitySummary(it.capabilities.toSet(), it.mechanisms.toSet()) }, authRefusal, credentialSelection, operationId?.takeIf { it > 0 },
            network?.copy(transports = network.transports.toSet()),
            llmMetrics?.takeIf { component == DiagnosticComponent.AI && stage == DiagnosticStage.LLM_TOKEN_GENERATION && outcome == DiagnosticOutcome.OK },
            memorySample?.takeIf { component == DiagnosticComponent.APP && stage == DiagnosticStage.APP_MEMORY_SAMPLE && outcome == DiagnosticOutcome.OK })
        val forNotification = level == DiagnosticLevel.DEBUG || level == DiagnosticLevel.ERROR
        // Record at the producer, including workers without an active screen. VERBOSE cannot evict DEBUG/ERROR.
        mutable.value = current.copy(events = (current.events + event).takeLast(capacity),
            evictedEvents = current.evictedEvents + if (current.events.size >= capacity) 1L else 0L,
            notificationEvents = if (forNotification) (current.notificationEvents + event).takeLast(current.notificationCapacity)
                else current.notificationEvents,
            evictedNotificationEvents = current.evictedNotificationEvents +
                if (forNotification && current.notificationEvents.size >= current.notificationCapacity) 1L else 0L)
    }

    fun report(): String = state.value.events.joinToString("\n") { it.reportLine() }
}

/** One process-local sequence for all observed operations; never derived from user data. */
internal object DiagnosticOperationIds {
    private val sequence = AtomicLong()
    fun next(): Long = sequence.incrementAndGet()
}

internal object AppDiagnostics {
    val log = DiagnosticBuffer(notificationCapacity = 1000)
}

internal fun diagnosticError(failure: Throwable): DiagnosticError {
    val causes = generateSequence(failure) { it.cause }.take(12).toList()
    return when {
        causes.any { it is javax.net.ssl.SSLException || it is java.security.cert.CertificateException } -> DiagnosticError.TLS
        causes.any { it is java.net.UnknownHostException } -> DiagnosticError.DNS
        causes.any { it is java.net.SocketTimeoutException } -> DiagnosticError.TIMEOUT
        causes.any { it is java.net.SocketException } -> DiagnosticError.CONNECTION
        causes.any { it is jakarta.mail.AuthenticationFailedException } -> DiagnosticError.AUTHENTICATION
        causes.any { it is MailCardDavConflict } -> DiagnosticError.CONFLICT
        causes.any { it is SecurityException } -> DiagnosticError.PERMISSION
        causes.any { it is IllegalArgumentException } -> DiagnosticError.CONFIGURATION
        causes.any { it is jakarta.mail.MessagingException } -> DiagnosticError.MAIL
        else -> DiagnosticError.OTHER
    }
}

internal fun imapDiagnosticAuth(mode: ImapPasswordMode): DiagnosticAuth = when (mode) {
    ImapPasswordMode.AUTO -> DiagnosticAuth.AUTO
    ImapPasswordMode.LOGIN_COMPATIBILITY -> DiagnosticAuth.LOGIN
    ImapPasswordMode.PLAIN -> DiagnosticAuth.PLAIN
}

internal fun smtpDiagnosticAuth(mode: SmtpPasswordMode): DiagnosticAuth = when (mode) {
    SmtpPasswordMode.AUTO -> DiagnosticAuth.AUTO
    SmtpPasswordMode.LOGIN -> DiagnosticAuth.LOGIN
    SmtpPasswordMode.PLAIN -> DiagnosticAuth.PLAIN
}

internal fun <T> diagnoseMailStage(
    protocol: DiagnosticProtocol,
    stage: DiagnosticStage,
    auth: DiagnosticAuth,
    port: Int,
    block: () -> T
): T {
    val started = System.nanoTime()
    fun elapsed() = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(0)
    val log = AppDiagnostics.log
    val operation = DiagnosticOperationIds.next()
    log.record(DiagnosticLevel.VERBOSE, DiagnosticComponent.MAIL, protocol, stage,
        DiagnosticOutcome.START, auth, port, operationId = operation)
    return try {
        val result = block()
        log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.MAIL, protocol, stage,
            DiagnosticOutcome.OK, auth, port, elapsed(), operationId = operation)
        result
    } catch (cancelled: CancellationException) {
        log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.MAIL, protocol, stage,
            DiagnosticOutcome.CANCELLED, auth, port, elapsed(), operationId = operation)
        throw cancelled
    } catch (failure: Exception) {
        val error = diagnosticError(failure)
        val refusal = if (stage == DiagnosticStage.CONNECT_AND_AUTH) mailAuthRefusalFromFailure(protocol, failure) else null
        log.record(DiagnosticLevel.ERROR, DiagnosticComponent.MAIL, protocol, stage,
            DiagnosticOutcome.ERROR, auth, port, elapsed(), error, authRefusal = refusal, operationId = operation)
        throw failure
    }
}
