// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import android.text.Html
import com.sun.mail.imap.IMAPFolder
import java.util.Properties
import java.util.Locale
import jakarta.mail.*
import jakarta.mail.internet.ContentType
import jakarta.mail.internet.MimeUtility

internal object MailImapRepository {
    private val bodies = EncryptedFieldMapStore("owd.mail.body.v1", "mail-bodies.enc")
    private const val WINDOW = 150
    private const val MAX_BODY = 128 * 1024

    @Synchronized
    fun load(context: Context, account: MailAccountConfig): MailSnapshot {
        val rows = MailIndexStore.load(context, account.cacheIdentity())
        val meta = rows["meta"] ?: return MailSnapshot()
        if (meta["account"] != account.cacheIdentity()) return MailSnapshot()
        val folders = rows.values.filter { it["type"] == "folder" }.map {
            MailFolderEntry(it.getValue("path"), it.getValue("label"), it.getValue("role"), it["syncedAt"]?.toLongOrNull() ?: 0L)
        }.sortedWith(compareBy<MailFolderEntry> { roleOrder(it.role) }.thenBy { it.path.lowercase(Locale.ROOT) })
        val headers = rows.values.filter { it["type"] == "header" }.map {
            MailHeader(it.getValue("folder"), it.getValue("validity").toLong(), it.getValue("uid").toLong(),
                it.getValue("subject"), it.getValue("sender"), it.getValue("recipient"),
                it.getValue("date").toLong(), it.getValue("seen").toBoolean(), it["popUid"].orEmpty(), it["messageId"].orEmpty(), it["replyTo"].orEmpty(), it["cc"].orEmpty())
        }.sortedByDescending { it.date }
        return MailSnapshot(folders, headers, meta["updated"]?.toLongOrNull() ?: 0)
    }

    private fun roleOrder(role: String) = listOf("inbox", "sent", "drafts", "archive", "spam", "trash", "other").indexOf(role).let { if (it < 0) 7 else it }

    private fun rowsFor(account: MailAccountConfig, snapshot: MailSnapshot): Map<String, Map<String, String>> = buildMap {
            put("meta", mapOf("account" to account.cacheIdentity(), "updated" to snapshot.updated.toString()))
            snapshot.folders.forEach { f ->
                put("f:${f.path}", mapOf("type" to "folder", "path" to f.path, "label" to f.label, "role" to f.role, "syncedAt" to f.syncedAt.toString()))
            }
            snapshot.headers.forEach { h ->
                put("h:${h.key}", mapOf("type" to "header", "folder" to h.folder, "validity" to h.validity.toString(),
                    "uid" to h.uid.toString(), "subject" to h.subject, "sender" to h.sender, "recipient" to h.recipient,
                    "date" to h.date.toString(), "seen" to h.seen.toString(), "popUid" to h.popUid, "messageId" to h.messageId, "replyTo" to h.replyTo, "cc" to h.cc))
            }
        }

    private fun save(context: Context, account: MailAccountConfig, snapshot: MailSnapshot, previous: MailSnapshot? = null) {
        MailIndexStore.save(context, account.cacheIdentity(), rowsFor(account, snapshot), previous?.let { rowsFor(account, it) })
    }

    private fun <T> connected(account: MailAccountConfig, password: String, block: (Store) -> T): T {
        require(account.imapHost.isNotBlank()) { "Uzupełnij serwer IMAP w ustawieniach poczty." }
        require(password.isNotEmpty()) { "Uzupełnij hasło aplikacji w ustawieniach poczty." }
        val port = account.imapPort.toInt()
        val protocol = imapProtocol(port)
        val store = Session.getInstance(imapConnectionProperties(port, account.imapPasswordMode)).getStore(protocol)
        try {
            val diagnosticProtocol = if (protocol == "imap") DiagnosticProtocol.IMAP_STARTTLS else DiagnosticProtocol.IMAP_TLS
            diagnoseMailStage(diagnosticProtocol, DiagnosticStage.CONNECT_AND_AUTH,
                imapDiagnosticAuth(account.imapPasswordMode), port) {
                withExactMailCredentials(account, password) { login, exact ->
                    store.connect(account.imapHost, port, login, exact)
                }
            }
            return block(store)
        } finally { runCatching { store.close() } }
    }

    /** Test credentials and open INBOX read-only; does not change messages or local cache. */
    fun testIncomingConnection(account: MailAccountConfig, password: String): Int =
        if (account.imapHost.isBlank()) connectedPop(account, password) {
            diagnoseMailStage(DiagnosticProtocol.POP3_TLS, DiagnosticStage.READ_INBOX,
                DiagnosticAuth.POP_DEFAULT, account.pop3Port.toInt()) { it.messageCount }
        }
        else connected(account, password) { store ->
            val port = account.imapPort.toInt()
            val protocol = if (imapProtocol(port) == "imap") DiagnosticProtocol.IMAP_STARTTLS else DiagnosticProtocol.IMAP_TLS
            val auth = imapDiagnosticAuth(account.imapPasswordMode)
            val inbox = diagnoseMailStage(protocol, DiagnosticStage.OPEN_INBOX, auth, port) {
                store.getFolder("INBOX")
            }
            try {
                diagnoseMailStage(protocol, DiagnosticStage.OPEN_INBOX, auth, port) {
                    inbox.open(Folder.READ_ONLY)
                }
                diagnoseMailStage(protocol, DiagnosticStage.READ_INBOX, auth, port) { inbox.messageCount }
            } finally { if (inbox.isOpen) inbox.close(false) }
        }

    internal fun classifyFolder(path: String, attributes: List<String>): String {
        val attr = attributes.map { it.lowercase(Locale.ROOT) }
        val name = path.substringAfterLast('/').substringAfterLast('.').lowercase(Locale.ROOT)
        return when {
            path.equals("INBOX", true) -> "inbox"
            "\\sent" in attr || name in listOf("sent", "sent items", "wysłane") -> "sent"
            "\\drafts" in attr || name in listOf("drafts", "szkice") -> "drafts"
            "\\archive" in attr || name in listOf("archive", "all mail", "archiwum") -> "archive"
            "\\junk" in attr || name in listOf("spam", "junk", "niechciane") -> "spam"
            "\\trash" in attr || name in listOf("trash", "deleted items", "kosz") -> "trash"
            else -> "other"
        }
    }

    /** Read in bounded pages, checkpoint each page and restart safely after interruption. */
    @Synchronized
    fun sync(context: Context, account: MailAccountConfig, password: String, selected: String?,
        allFolders: Boolean = false, older: Boolean = false, fullHistory: Boolean = false,
        checkCancelled: () -> Unit = {}): MailSnapshot {
        val previous = load(context, account)
        checkCancelled()
        if (account.imapHost.isBlank()) return syncPop(context, account, password, previous, older, fullHistory, checkCancelled)
        return connected(account, password) { store ->
            val discovered = observeMailData(account, DiagnosticStage.MAIL_FOLDER_LIST) {
                store.defaultFolder.list("*").asSequence()
                .filter { it.type and Folder.HOLDS_MESSAGES != 0 }
                .map { f ->
                    val role = classifyFolder(f.fullName, (f as? IMAPFolder)?.attributes?.toList().orEmpty())
                    MailFolderEntry(f.fullName, f.fullName, role, previous.folders.firstOrNull { it.path == f.fullName }?.syncedAt ?: 0L)
                }.distinctBy { it.path }.sortedWith(compareBy<MailFolderEntry> { roleOrder(it.role) }.thenBy { it.path }).toList()
            }
            // Some servers omit INBOX from LIST. Open the canonical inbox explicitly.
            val folders = if (discovered.any { it.role == "inbox" }) discovered else {
                val inbox = store.getFolder("INBOX")
                if (inbox.exists() && inbox.type and Folder.HOLDS_MESSAGES != 0) {
                    listOf(MailFolderEntry(inbox.fullName, "INBOX", "inbox",
                        previous.folders.firstOrNull { it.path == inbox.fullName }?.syncedAt ?: 0L)) + discovered
                } else discovered
            }
            require(folders.isNotEmpty()) { "Serwer nie udostępnia folderów z wiadomościami." }
            val target = selected?.takeIf { id -> folders.any { it.path == id } }
                ?: folders.firstOrNull { it.role == "inbox" }?.path ?: folders.firstOrNull()?.path
            val targets = if (allFolders) folders.map { it.path } else listOfNotNull(target)
            val validPaths = folders.map { it.path }.toSet()
            var next = MailSnapshot(folders, previous.headers.filter { it.folder in validPaths }, previous.updated)
            save(context, account, next)
            var persisted = next
            for (currentTarget in targets) {
                checkCancelled()
                val folder = store.getFolder(currentTarget) as IMAPFolder
                try {
                    observeMailData(account, DiagnosticStage.MAIL_FOLDER_OPEN) { folder.open(Folder.READ_ONLY) }
                    val validity = folder.uidValidity
                    val count = folder.messageCount
                    val known = next.headers.filter { it.folder == currentTarget && it.validity == validity }
                        .associateBy { it.uid }.toMutableMap()
                    next = next.copy(headers = next.headers.filter { it.folder != currentTarget || it.validity == validity })
                    var end = if (older && !fullHistory && known.isNotEmpty())
                        imapPageEndBeforeUid(folder, count, known.keys.minOrNull()!!)
                    else count
                    val scanAll = fullHistory
                    do {
                        checkCancelled()
                        val range = mailPageRange(end, WINDOW)
                        if (range == null) break
                        val messages = folder.getMessages(range.first, range.last)
                        folder.fetch(messages, FetchProfile().apply { add(UIDFolder.FetchProfileItem.UID); add(FetchProfile.Item.FLAGS) })
                        val missing = messages.filter { folder.getUID(it) !in known }.toTypedArray()
                        if (missing.isNotEmpty()) folder.fetch(missing, FetchProfile().apply { add(FetchProfile.Item.ENVELOPE) })
                        for (msg in messages) {
                            val uid = folder.getUID(msg)
                            if (uid <= 0) continue
                            known[uid] = known[uid]?.copy(seen = msg.isSet(Flags.Flag.SEEN)) ?: MailHeader(
                                currentTarget, validity, uid, msg.subject.orEmpty().take(1000),
                                msg.from.orEmpty().joinToString(", ").take(1500),
                                msg.getRecipients(Message.RecipientType.TO).orEmpty().joinToString(", ").take(1500),
                                (msg.receivedDate ?: msg.sentDate)?.time ?: 0L, msg.isSet(Flags.Flag.SEEN),
                                messageId = msg.getHeader("Message-ID")?.firstOrNull().orEmpty().take(998),
                                replyTo = msg.replyTo.orEmpty().joinToString(", ").take(1500),
                                cc = msg.getRecipients(Message.RecipientType.CC).orEmpty().joinToString(", ").take(1500))
                        }
                        val now = System.currentTimeMillis()
                        next = MailSnapshot(next.folders.map { if (it.path == currentTarget) it.copy(syncedAt = now) else it },
                            (next.headers.filter { it.folder != currentTarget } + known.values).sortedByDescending { it.date }, now)
                        save(context, account, next, persisted)
                        persisted = next
                        end = range.first - 1
                    } while (scanAll && end > 0)
                    val now = System.currentTimeMillis()
                    next = next.copy(folders = next.folders.map { if (it.path == currentTarget) it.copy(syncedAt = now) else it }, updated = now)
                    save(context, account, next, persisted)
                        persisted = next
                } finally { if (folder.isOpen) folder.close(false) }
            }
            if (targets.isEmpty()) {
                next = next.copy(updated = System.currentTimeMillis())
                save(context, account, next, persisted)
                        persisted = next
            }
            next
        }
    }

    /** Sequence numbers can shift after deletion; find a boundary by monotonically increasing UID. */
    private fun imapPageEndBeforeUid(folder: IMAPFolder, count: Int, boundary: Long): Int {
        var low = 1
        var high = count
        var result = 0
        while (low <= high) {
            val mid = low + (high - low) / 2
            val uid = folder.getUID(folder.getMessage(mid))
            require(uid > 0) { "Nie można ustalić granicy UID. Odśwież folder." }
            if (uid < boundary) { result = mid; low = mid + 1 } else high = mid - 1
        }
        return result
    }

    @Synchronized
    fun read(context: Context, account: MailAccountConfig, password: String, header: MailHeader): MailBody {
        val bodyAccount = "body:" + account.cacheIdentity()
        MailIndexStore.readRecord(context, bodyAccount, header.key)?.let {
            return MailBody(it.getValue("text"), it["truncated"].toBoolean())
        }
        val existing = bodies.loadStrict(context)
        if (existing["meta"]?.get("account") == account.cacheIdentity()) {
            existing[header.key]?.let {
                MailIndexStore.putRecord(context, bodyAccount, header.key, it)
                return MailBody(it.getValue("text"), it["truncated"].toBoolean())
            }
        }
        val result = if (header.popUid.isNotEmpty()) connectedPop(account, password) { folder ->
            val msg = folder.messages.firstOrNull { folder.getUID(it) == header.popUid }
                ?: error("Wiadomość nie jest już dostępna.")
            extractBody(msg, 0) ?: MailBody("Brak obsługiwanej treści tekstowej.", false)
        } else connected(account, password) { store ->
            val folder = store.getFolder(header.folder) as IMAPFolder
            try {
                folder.open(Folder.READ_ONLY)
                require(folder.uidValidity == header.validity) { "Folder został zmieniony. Odśwież listę." }
                val msg = requireNotNull(folder.getMessageByUID(header.uid)) { "Wiadomość nie jest już dostępna." }
                extractBody(msg, 0) ?: MailBody("Brak obsługiwanej treści tekstowej.", false)
            } finally { if (folder.isOpen) folder.close(false) }
        }
        MailIndexStore.putRecord(context, bodyAccount, header.key,
            mapOf("text" to result.text, "truncated" to result.truncated.toString()))
        return result
    }

    private fun <T> connectedPop(account: MailAccountConfig, password: String, block: (com.sun.mail.pop3.POP3Folder) -> T): T {
        require(account.pop3Host.isNotBlank() && password.isNotEmpty()) { "Uzupełnij POP3 i hasło." }
        val props = Properties().apply {
            setProperty("mail.pop3s.ssl.enable", "true")
            setProperty("mail.pop3s.ssl.checkserveridentity", "true")
            setProperty("mail.pop3s.connectiontimeout", "15000")
            setProperty("mail.pop3s.timeout", "20000")
            setProperty("mail.pop3s.writetimeout", "20000")
        }
        val store = Session.getInstance(props).getStore("pop3s")
        try {
            val port = account.pop3Port.toInt()
            val protocol = DiagnosticProtocol.POP3_TLS
            val auth = DiagnosticAuth.POP_DEFAULT
            diagnoseMailStage(protocol, DiagnosticStage.CONNECT_AND_AUTH, auth, port) {
                withExactMailCredentials(account, password) { login, exact ->
                    store.connect(account.pop3Host, port, login, exact)
                }
            }
            val folder = diagnoseMailStage(protocol, DiagnosticStage.OPEN_INBOX, auth, port) {
                store.getFolder("INBOX") as com.sun.mail.pop3.POP3Folder
            }
            try {
                diagnoseMailStage(protocol, DiagnosticStage.OPEN_INBOX, auth, port) {
                    folder.open(Folder.READ_ONLY)
                }
                return block(folder)
            } finally { if (folder.isOpen) folder.close(false) }
        } finally { runCatching { store.close() } }
    }

    private fun syncPop(context: Context, account: MailAccountConfig, password: String, previous: MailSnapshot,
        older: Boolean, fullHistory: Boolean, checkCancelled: () -> Unit): MailSnapshot =
        connectedPop(account, password) { folder ->
            val count = folder.messageCount
            val known = previous.headers.filter { it.popUid.isNotBlank() }.associateBy { it.popUid }.toMutableMap()
            var end = if (older && !fullHistory && known.isNotEmpty()) {
                val oldest = folder.messages.firstOrNull { folder.getUID(it) in known }
                (oldest?.messageNumber ?: count + 1) - 1
            } else count
            var next = previous
            save(context, account, next)
            var persisted = next
            do {
                checkCancelled()
                val range = mailPageRange(end, WINDOW) ?: break
                val messages = folder.getMessages(range.first, range.last)
                folder.fetch(messages, FetchProfile().apply { add(UIDFolder.FetchProfileItem.UID) })
                for (msg in messages) {
                    val uid = folder.getUID(msg)?.takeIf { it.isNotBlank() && it.length <= 1024 } ?: continue
                    if (uid !in known) known[uid] = MailHeader("INBOX", 0L, 0L, msg.subject.orEmpty().take(1000),
                        msg.from.orEmpty().joinToString(", ").take(1500),
                        msg.getRecipients(Message.RecipientType.TO).orEmpty().joinToString(", ").take(1500),
                        (msg.receivedDate ?: msg.sentDate)?.time ?: 0L, false, uid,
                        msg.getHeader("Message-ID")?.firstOrNull().orEmpty().take(998),
                        msg.replyTo.orEmpty().joinToString(", ").take(1500),
                        msg.getRecipients(Message.RecipientType.CC).orEmpty().joinToString(", ").take(1500))
                }
                val now = System.currentTimeMillis()
                next = MailSnapshot(listOf(MailFolderEntry("INBOX", "INBOX", "inbox", now)), known.values.sortedByDescending { it.date }, now)
                save(context, account, next, persisted)
                        persisted = next
                end = range.first - 1
            } while (fullHistory && end > 0)
            val now = System.currentTimeMillis()
            next = MailSnapshot(listOf(MailFolderEntry("INBOX", "INBOX", "inbox", now)), known.values.sortedByDescending { it.date }, now)
            save(context, account, next, persisted)
                        persisted = next
            next
        }

    private fun <T> withMessage(account: MailAccountConfig, password: String, header: MailHeader, block: (Message) -> T): T =
        if (header.popUid.isNotEmpty()) connectedPop(account, password) { folder ->
            block(requireNotNull(folder.messages.firstOrNull { folder.getUID(it) == header.popUid }))
        } else connected(account, password) { store ->
            val folder = store.getFolder(header.folder) as IMAPFolder
            try {
                folder.open(Folder.READ_ONLY)
                require(folder.uidValidity == header.validity)
                block(requireNotNull(folder.getMessageByUID(header.uid)))
            } finally { if (folder.isOpen) folder.close(false) }
        }

    private fun walkAttachments(part: Part, path: String, depth: Int, result: MutableList<Pair<String, Part>>, strict: Boolean = false, onLimit: () -> Unit) {
        if (depth > 8 || result.size >= 40) {
            onLimit()
            require(!strict) { "Nie można bezpiecznie sprawdzić wszystkich załączników." }
            return
        }
        if (!part.fileName.isNullOrBlank() || Part.ATTACHMENT.equals(part.disposition, true)) {
            result.add(path to part)
        } else if (part.isMimeType("multipart/*")) {
            if (part.size !in 0..(32 * 1024 * 1024)) {
                onLimit()
                require(!strict) { "Nie można ustalić bezpiecznego rozmiaru wiadomości." }
                return
            }
            val multi = part.content as? Multipart
            if (multi == null) {
                require(!strict) { "Nieobsługiwany format MIME." }
                return
            }
            if (multi.count > 40) onLimit()
            require(!strict || multi.count <= 40) { "Zbyt wiele części wiadomości." }
            for (i in 0 until minOf(multi.count, 40)) walkAttachments(multi.getBodyPart(i), "$path.$i", depth + 1, result, strict, onLimit)
        } else if (strict && part.isMimeType("message/rfc822")) {
            result.add(path to part)
        }
    }

    private fun attachmentsOf(account: MailAccountConfig, message: Message, strict: Boolean = false): List<Pair<String, Part>> =
        observeMailData(account, DiagnosticStage.MAIL_ATTACHMENT_LIST) {
            var limited = false
            try {
                mutableListOf<Pair<String, Part>>().also {
                    walkAttachments(message, "0", 0, it, strict) { limited = true }
                }
            } finally {
                if (limited) recordMailAttachmentLimit(account)
            }
        }

    fun listAttachments(account: MailAccountConfig, password: String, header: MailHeader): List<MailAttachmentEntry> =
        withMessage(account, password, header) { message ->
            attachmentsOf(account, message).map { (id, part) ->
                MailAttachmentEntry(id, safeMailFileName(part.fileName ?: "zalacznik"), part.size)
            }
        }

    /** Download selected original attachments for an explicit forward; fail rather than silently omit files. */
    fun forwardAttachments(account: MailAccountConfig, password: String, header: MailHeader): List<OutgoingMailAttachment> =
        withMessage(account, password, header) { message ->
            val parts = attachmentsOf(account, message, strict = true)
            if (parts.size > 5) recordMailAttachmentLimit(account)
            require(parts.size <= 5) { "Przekroczono limit pięciu załączników." }
            var remaining = MAX_ATTACHMENT_BYTES
            parts.map { (_, part) ->
                val bytes = observeMailData(account, DiagnosticStage.MAIL_ATTACHMENT_READ) {
                    part.inputStream.use { readMailBytes(it, remaining) }
                }
                remaining -= bytes.size
                OutgoingMailAttachment(safeMailFileName(part.fileName ?: "zalacznik"), bytes, safeMailMimeType(part.contentType))
            }
        }

    fun downloadAttachment(context: Context, account: MailAccountConfig, password: String, header: MailHeader,
        id: String, destination: android.net.Uri) {
        withMessage(account, password, header) { message ->
            val part = requireNotNull(attachmentsOf(account, message).firstOrNull { it.first == id }?.second)
            val bytes = observeMailData(account, DiagnosticStage.MAIL_ATTACHMENT_READ) {
                part.inputStream.use { readMailBytes(it, MAX_ATTACHMENT_BYTES) }
            }
            observeMailData(account, DiagnosticStage.MAIL_ATTACHMENT_WRITE) {
                requireNotNull(context.contentResolver.openOutputStream(destination, "wt")).use { it.write(bytes) }
            }
        }
    }

    /** SMTP submission requires an explicit UI action. No automatic retries after uncertain delivery. */
    fun send(account: MailAccountConfig, password: String, to: String, subject: String, text: String,
        replyToMessageId: String? = null, attachments: List<OutgoingMailAttachment> = emptyList(),
        receipts: MailReceiptOptions = MailReceiptOptions(), cc: String = "", bcc: String = "",
        outboxDraftId: String? = null, onSubmissionStarted: () -> Unit = {}): MailSubmissionResult {
        require(account.smtpHost.isNotBlank() && password.isNotEmpty()) { "Uzupełnij SMTP i hasło." }
        require(subject.length <= 1000 && '\r' !in subject && '\n' !in subject)
        require(text.length <= 128 * 1024)
        fun parseRecipients(raw: String): Array<jakarta.mail.internet.InternetAddress> =
            if (raw.isBlank()) emptyArray() else jakarta.mail.internet.InternetAddress.parse(raw, true).also { list ->
                list.forEach { it.validate(); require(!it.isGroup) }
            }
        val recipients = parseRecipients(to)
        val ccRecipients = parseRecipients(cc)
        val bccRecipients = parseRecipients(bcc)
        require(recipients.size + ccRecipients.size + bccRecipients.size in 1..50)
        val protocol = smtpProtocol(account.smtpStartTls)
        val props = smtpConnectionProperties(account.smtpStartTls, account.smtpPasswordMode)
        val session = Session.getInstance(props)
        val stableId = outboxDraftId?.let(::mailOutboxMessageId)
        val message = (if (stableId == null) com.sun.mail.smtp.SMTPMessage(session)
            else object : com.sun.mail.smtp.SMTPMessage(session) {
                override fun updateMessageID() {
                    setHeader("Message-ID", stableId)
                }
            }).apply {
            setFrom(jakarta.mail.internet.InternetAddress(account.address, true))
            if (recipients.isNotEmpty()) setRecipients(Message.RecipientType.TO, recipients)
            if (ccRecipients.isNotEmpty()) setRecipients(Message.RecipientType.CC, ccRecipients)
            setSubject(subject, "UTF-8")
            if (attachments.isEmpty()) setText(text, "UTF-8") else {
                require(attachments.size <= 5 && attachments.sumOf { it.bytes.size.toLong() } <= MAX_ATTACHMENT_BYTES)
                val multi = jakarta.mail.internet.MimeMultipart("mixed")
                multi.addBodyPart(jakarta.mail.internet.MimeBodyPart().apply { setText(text, "UTF-8") })
                attachments.forEach { attachment ->
                    multi.addBodyPart(jakarta.mail.internet.MimeBodyPart().apply {
                        dataHandler = jakarta.activation.DataHandler(jakarta.mail.util.ByteArrayDataSource(attachment.bytes, safeMailMimeType(attachment.mimeType)))
                        fileName = safeMailFileName(attachment.name)
                        disposition = Part.ATTACHMENT
                    })
                }
                setContent(multi)
            }
            sentDate = java.util.Date()
            replyToMessageId?.takeIf { it.length <= 998 && it.matches(Regex("<[^<>\\s]+>")) }?.let {
                setHeader("In-Reply-To", it); setHeader("References", it)
            }
            applyMailReceiptOptions(this, account.address, receipts)
            saveChanges()
        }
        val transport = session.getTransport(protocol) as com.sun.mail.smtp.SMTPTransport
        try {
            val port = account.smtpPort.toInt()
            val diagnosticProtocol = if (account.smtpStartTls) DiagnosticProtocol.SMTP_STARTTLS else DiagnosticProtocol.SMTP_TLS
            val auth = smtpDiagnosticAuth(account.smtpPasswordMode)
            diagnoseMailStage(diagnosticProtocol, DiagnosticStage.CONNECT_AND_AUTH, auth, port) {
                withExactMailCredentials(account, password) { login, exact ->
                    transport.connect(account.smtpHost, port, login, exact)
                }
            }
            val dsnSupported = transport.supportsExtension("DSN")
            // BCC is envelope-only; it is deliberately absent from the MIME message.
            onSubmissionStarted()
            diagnoseMailStage(diagnosticProtocol, DiagnosticStage.SUBMIT, auth, port) {
                transport.sendMessage(message, recipients + ccRecipients + bccRecipients)
            }
            return MailSubmissionResult(receipts.delivery && dsnSupported, receipts.delivery && !dsnSupported, receipts.read)
        } finally { runCatching { transport.close() } }
    }

    /** Separate opt-in API for durable queue integration. Does not retry. */
    fun sendAttempt(account: MailAccountConfig, password: String, draft: MailDraft): MailSmtpAttempt<MailSubmissionResult> =
        mailSmtpAttempt { started ->
            send(account, password, draft.to, draft.subject, draft.text, draft.replyToMessageId,
                draft.attachments, draft.receipts, draft.cc, draft.bcc, outboxDraftId = draft.id, onSubmissionStarted = started)
        }

    @Synchronized
    fun setSeen(context: Context, account: MailAccountConfig, password: String, header: MailHeader, seen: Boolean): MailSnapshot {
        if (header.popUid.isEmpty()) connected(account, password) { store ->
            val folder = store.getFolder(header.folder) as IMAPFolder
            try {
                folder.open(Folder.READ_WRITE)
                require(folder.uidValidity == header.validity)
                requireNotNull(folder.getMessageByUID(header.uid)).setFlag(Flags.Flag.SEEN, seen)
            } finally { if (folder.isOpen) folder.close(false) }
        }
        // POP3 has no shared read flag; retain it locally by UIDL.
        val current = load(context, account)
        val next = current.copy(headers = current.headers.map { if (it.key == header.key) it.copy(seen = seen) else it })
        save(context, account, next)
        return next
    }

    /** MOVE is server-atomic when supported. Never emulate with global EXPUNGE. */
    @Synchronized
    fun move(context: Context, account: MailAccountConfig, password: String, header: MailHeader, destination: String) {
        require(destination != header.folder)
        connected(account, password) { store ->
            val source = store.getFolder(header.folder) as IMAPFolder
            val target = store.getFolder(destination)
            require(target.exists() && target.type and Folder.HOLDS_MESSAGES != 0)
            try {
                source.open(Folder.READ_WRITE)
                require(source.uidValidity == header.validity) { "Odśwież folder." }
                require((store as com.sun.mail.imap.IMAPStore).hasCapability("MOVE")) {
                    "Serwer nie obsługuje bezpiecznego IMAP MOVE."
                }
                val msg = requireNotNull(source.getMessageByUID(header.uid))
                source.moveMessages(arrayOf(msg), target)
            } finally { if (source.isOpen) source.close(false) }
        }
    val snapshot = load(context, account)
        save(context, account, snapshot.copy(
            headers = snapshot.headers.filterNot { it.key == header.key },
            folders = snapshot.folders.map { if (it.path == destination) it.copy(syncedAt = 0L) else it }
        ))
    }

    private fun extractBody(part: Part, depth: Int): MailBody? {
        if (depth > 8 || Part.ATTACHMENT.equals(part.disposition, true) || !part.fileName.isNullOrBlank()) return null
        if (part.isMimeType("text/plain") || part.isMimeType("text/html")) {
            val data = part.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                while (out.size() <= MAX_BODY) {
                    val n = input.read(buffer, 0, minOf(buffer.size, MAX_BODY + 1 - out.size()))
                    if (n <= 0) break
                    out.write(buffer, 0, n)
                }
                out.toByteArray()
            }
            val charset = runCatching { java.nio.charset.Charset.forName(MimeUtility.javaCharset(ContentType(part.contentType).getParameter("charset") ?: "UTF-8")) }.getOrDefault(Charsets.UTF_8)
            val decoded = String(data, 0, minOf(data.size, MAX_BODY), charset)
            val plain = if (part.isMimeType("text/html")) Html.fromHtml(decoded, Html.FROM_HTML_MODE_COMPACT).toString() else decoded
            return MailBody(plain.take(MAX_BODY), data.size > MAX_BODY || plain.length > MAX_BODY)
        }
        if (part.isMimeType("multipart/*")) {
            // Bound MIME traversal and refuse unusually large multipart containers.
            if (part.size > 16 * 1024 * 1024) return MailBody("Wiadomość wieloczęściowa przekracza limit podglądu.", true)
            val multi = part.content as? Multipart ?: return null
            val parts = (0 until minOf(multi.count, 40)).map { multi.getBodyPart(it) }
            val ordered = parts.sortedBy { if (it.isMimeType("text/plain")) 0 else if (it.isMimeType("text/html")) 1 else 2 }
            for (child in ordered) extractBody(child, depth + 1)?.let { return it }
        }
        return null
    }
}
