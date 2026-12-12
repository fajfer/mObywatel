// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.*
import org.json.JSONObject
import pl.gov.obywatel.android.ai.catalog.StrictJsonObjectDecoder
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit

/** JSON snapshot authenticated with the local PIN, or a strong recovery secret if PIN is off. */
internal object RecoverySnapshotCodec {
    fun payload(fields: Map<String, String>): ByteArray {
        require(fields.isNotEmpty())
        val values = JSONObject()
        fields.toSortedMap().forEach { (key, value) -> values.put(key, value) }
        return JSONObject().put("schemaVersion", 1).put("fields", values).toString().toByteArray(Charsets.UTF_8)
            .also { require(it.size <= EncryptedArchiveCodec.MAX_PAYLOAD_BYTES) }
    }
    fun decode(bytes: ByteArray, password: CharArray): Map<String, String> {
        val plain = observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_DECRYPT) {
            EncryptedArchiveCodec.decrypt(bytes, password)
        }
        try {
            return observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_DECODE) {
            val root = StrictJsonObjectDecoder.decodeObject(plain, EncryptedArchiveCodec.MAX_PAYLOAD_BYTES, "kopia automatyczna")
            require(root.keys().asSequence().toSet() == setOf("schemaVersion", "fields") && root.get("schemaVersion") == 1)
            val fields = root.getJSONObject("fields")
            fields.keys().asSequence().associateWith { key ->
                require(key.isNotBlank() && key.length <= 512)
                fields.get(key) as? String ?: error("Nieprawidłowa wartość pola.")
            }.also { require(it.isNotEmpty()) }
            }
        } finally { plain.fill(0) }
    }
}

internal object AutomaticRecoveryStore {
    private const val CONFIG = "automatic_recovery"
    private const val STATUS = "automatic_recovery_status"
    private const val WORK = "automatic-recovery"
    private const val IMMEDIATE = "automatic-recovery-immediate"
    private val secret = EncryptedFieldMapStore("owd.recovery.configuration.v1", "automatic-recovery-config.enc")
    private val namePattern = Regex("owd-auto-[0-9]{13}-[a-f0-9-]{36}\\.owdb(?:\\.bin)?")
    private fun prefs(context: Context) = context.getSharedPreferences(STATUS, Context.MODE_PRIVATE)
    fun status(context: Context): String = prefs(context).getString("message", "Nie skonfigurowano automatycznej kopii.").orEmpty()
    fun enabled(context: Context): Boolean = prefs(context).getBoolean("enabled", false)
    private fun config(context: Context) = secret.loadStrict(context)[CONFIG].orEmpty()
    private fun directory(context: Context, uri: Uri): DocumentFile {
        // A local shared folder, not the app-specific directory or a cloud provider.
        require(uri.scheme == "content" && uri.authority == "com.android.externalstorage.documents")
        val id = android.provider.DocumentsContract.getTreeDocumentId(uri)
        require(id.substringAfter(':', "").startsWith("Documents/") ||
            id.substringAfter(':', "") == "Documents") { "Wybierz folder w Dokumentach." }
        return requireNotNull(DocumentFile.fromTreeUri(context, uri)).also { require(it.isDirectory && it.canRead()) }
    }
    private fun generations(dir: DocumentFile) = dir.listFiles().filter {
        it.isFile && it.name?.let(namePattern::matches) == true
    }.sortedByDescending { it.name }
    internal fun validRecoverySecret(password: CharArray): Boolean =
        (password.size in 1..8 && password.all { it in '0'..'9' }) ||
            (password.size in 12..1024 && password.any { !it.isWhitespace() })
    private fun passwordCheck(password: CharArray) { require(validRecoverySecret(password)) }

    private fun strongRecoverySecret(password: CharArray): Boolean =
        password.size in 12..1024 && password.any { !it.isWhitespace() }

    /** Configure only an empty recovery folder; never supersede a prior installation silently. */
    @Synchronized fun enable(context: Context, uri: Uri, password: CharArray, recovered: Boolean = false) {
        passwordCheck(password)
        val mode = LocalAccessCredentialStore.mode(context)
        if (mode == LocalAccessMode.PIN) {
            require(LocalAccessCredentialStore.verify(context, password) == LocalAccessResult.SUCCESS)
            require(LocalAccessCredentialStore.archivePin(context) == String(password))
        } else {
            require(mode == null && strongRecoverySecret(password)) { "Bez PIN-u wymagany jest osobny sekret odzyskiwania." }
        }
        val dir = directory(context, uri)
        require(dir.canWrite())
        if (generations(dir).isNotEmpty()) {
            require(recovered) { "W folderze istnieje kopia. Najpierw ją odzyskaj." }
            recover(context, uri, password) // Verify password against the existing generation before enabling.
        }
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        secret.save(context, mapOf(CONFIG to buildMap {
            put("uri", uri.toString())
            if (mode == null) put("password", String(password))
        }))
        check(prefs(context).edit().putBoolean("enabled", true).remove("digest")
            .putString("message", "Kopia włączona — oczekuje na pierwszy zweryfikowany zapis.").commit())
        schedule(context)
        request(context)
    }
    @Synchronized fun disable(context: Context) {
        check(prefs(context).edit().putBoolean("enabled", false).remove("digest")
            .putString("message", "Wyłączono automatyczne kopie. Pliki pozostały w folderze.").commit())
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
        WorkManager.getInstance(context).cancelUniqueWork(IMMEDIATE)
        secret.save(context, emptyMap())
    }
    fun schedule(context: Context) {
        if (!enabled(context)) return
        val periodic = PeriodicWorkRequestBuilder<AutomaticRecoveryWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, periodic)
    }
    fun request(context: Context) {
        if (!enabled(context)) return
        // Coalesce bursts. The periodic worker catches writes concurrent with a running backup.
        val work = OneTimeWorkRequestBuilder<AutomaticRecoveryWorker>().setInitialDelay(3, TimeUnit.SECONDS).build()
        WorkManager.getInstance(context).enqueueUniqueWork(IMMEDIATE, ExistingWorkPolicy.KEEP, work)
    }
    @Synchronized fun saveLatest(context: Context) {
        if (!enabled(context)) return
        check(RestoreProgressJournal.warning(context) == null) { "Przerwane odzyskiwanie." }
        val config = config(context)
        val mode = LocalAccessCredentialStore.mode(context)
        val pin = LocalAccessCredentialStore.archivePin(context)
        val password = when (mode) {
            LocalAccessMode.PIN -> requireNotNull(pin) { "Potwierdź aktualny PIN przy logowaniu." }.toCharArray()
            null -> requireNotNull(config["password"]) { "PIN wyłączony: ustaw osobny sekret odzyskiwania." }.toCharArray()
            else -> error("Zmień starsze hasło aplikacji na PIN.")
        }
        if (mode == null) require(strongRecoverySecret(password))
        try {
            val dir = directory(context, Uri.parse(requireNotNull(config["uri"])))
            val fields = observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_COLLECT) { collectAutomaticRecoveryFields(context) }
            require(fields[LocalAccessCredentialStore.ARCHIVE_PIN] == pin) { "PIN zmienił się podczas zapisu." }
            RestoreArchivePreflight.validate(fields)
            check(RestoreProgressJournal.warning(context) == null)
            val payload = observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_SERIALIZE) { RecoverySnapshotCodec.payload(fields) }
            try {
                val digest = MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it.toInt() and 255) }
                val previous = generations(dir).firstOrNull()
                if (prefs(context).getString("digest", null) == digest && previous != null &&
                    runCatching { readGeneration(context, previous, password) == fields }.getOrDefault(false)) return
                val encrypted = observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_ENCRYPT) { EncryptedArchiveCodec.encrypt(payload, password) }
                try {
                    // Immutable generations preserve the previous recovery point on failed writes.
                    val previousTime = previous?.name?.substringAfter("owd-auto-")?.substringBefore('-')?.toLongOrNull() ?: 0L
                    val timestamp = maxOf(System.currentTimeMillis(), previousTime + 1)
                    require(timestamp in 1_000_000_000_000L..9_999_999_999_999L)
                    val token = "$timestamp-${UUID.randomUUID()}"
                    val name = "owd-auto-$token.owdb"
                    val target = requireNotNull(dir.createFile("application/octet-stream", "owd-pending-$token.bin"))
                    try {
                        require(target.name == "owd-pending-$token.bin") { "Dostawca zmienił nazwę pliku." }
                        check(RestoreProgressJournal.warning(context) == null)
                        observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_WRITE) {
                            requireNotNull(context.contentResolver.openOutputStream(target.uri, "w")).use { it.write(encrypted); it.flush() }
                        }
                        val saved = observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_READ) {
                            requireNotNull(context.contentResolver.openInputStream(target.uri)).use {
                                PortableArchiveIO.readBounded(it, encrypted.size)
                            }
                        }
                        try {
                            observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_VERIFY) {
                                require(saved.contentEquals(encrypted))
                                require(RecoverySnapshotCodec.decode(saved, password) == fields)
                            }
                        } finally { saved.fill(0) }
                        check(RestoreProgressJournal.warning(context) == null)
                        observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_COMMIT) {
                            require(target.renameTo(name)) { "Nie zatwierdzono nazwy kopii." }
                            require(target.name == name || target.name == "$name.bin")
                        }
                    } catch (failure: Exception) {
                        runCatching { target.delete() }
                        throw failure
                    }
                    check(prefs(context).edit().putString("digest", digest)
                        .putString("message", "Ostatnia zweryfikowana kopia: " + java.util.Date().toString()).commit())
                } finally { encrypted.fill(0) }
            } finally { payload.fill(0) }
        } finally { password.fill(0.toChar()) }
    }
    @Synchronized fun recover(context: Context, uri: Uri, password: CharArray): Map<String, String> {
        passwordCheck(password)
        val latest = generations(directory(context, uri)).firstOrNull() ?: error("Brak kopii.")
        // Do not silently restore an older generation if the newest is corrupted or the password is wrong.
        return readGeneration(context, latest, password)
    }
    private fun readGeneration(context: Context, latest: DocumentFile, password: CharArray): Map<String, String> {
        val bytes = observeCommunication(DiagnosticComponent.BACKUP, DiagnosticProtocol.LOCAL, DiagnosticStage.BACKUP_READ) {
            requireNotNull(context.contentResolver.openInputStream(latest.uri)).use {
                PortableArchiveIO.readBounded(it, EncryptedArchiveCodec.MAX_ENVELOPE_BYTES)
            }
        }
        try { return RecoverySnapshotCodec.decode(bytes, password) } finally { bytes.fill(0) }
    }
    fun failed(context: Context) {
        if (enabled(context)) prefs(context).edit().putString("message", "Nie potwierdzono nowej kopii. Poprzednie pliki nie zostały usunięte.").apply()
    }
}

class AutomaticRecoveryWorker(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {
    override fun doWork(): Result = try {
        AutomaticRecoveryStore.saveLatest(applicationContext)
        Result.success()
    } catch (_: Exception) {
        AutomaticRecoveryStore.failed(applicationContext)
        if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
}

// Keep a typed allowlist. Do not copy arbitrary SharedPreferences or authentication material.
internal object RecoveryAppearanceCodec {
    fun encode(value: ApplicationAppearance): String = JSONObject()
        .put("theme", value.theme).put("introEmblem", value.introEmblem)
        .put("welcomeBackground", value.welcomeBackground).put("loginBackground", value.loginBackground)
        .put("headerEmblem", value.headerEmblem).put("launcherIcon", value.launcherIcon)
        .put("documentTileMotionEnabled", value.documentTileMotionEnabled).toString()
    fun decode(raw: String): ApplicationAppearance {
        val j = JSONObject(raw)
        fun text(key: String) = (j.get(key) as? String ?: error("Nieprawidłowe ustawienie.")).also { require(it.length <= 256) }
        val theme = text("theme")
        require(theme in setOf("system", "light", "dark"))
        val icon = text("launcherIcon")
        require(icon == "default" || icon in launcherIconResources)
        return ApplicationAppearance(theme, text("introEmblem"), text("welcomeBackground"),
            text("loginBackground"), text("headerEmblem"), icon, j.get("documentTileMotionEnabled") as Boolean)
    }
}
