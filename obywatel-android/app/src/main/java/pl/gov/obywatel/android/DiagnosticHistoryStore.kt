// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal fun interface DiagnosticHistoryKeyProvider {
    fun key(create: Boolean): SecretKey
}

/** Separate key for diagnostic metadata. A read never creates a key. */
internal class AndroidDiagnosticHistoryKeyProvider(
    private val alias: String = "obywatel_diagnostic_history_v1"
) : DiagnosticHistoryKeyProvider {
    @Synchronized
    override fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        check(create && !store.containsAlias(alias)) { "Diagnostic history key unavailable" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build())
        }.generateKey()
    }
}

/**
 * Storage primitive only; not connected to the diagnostic buffer or application startup.
 * Caller must provide explicitly opted-in, schema-validated sanitized metadata from
 * a single owner on an IO dispatcher, and use a private no-backup directory.
 */
internal class DiagnosticHistoryStore(
    private val file: File,
    private val keys: DiagnosticHistoryKeyProvider = AndroidDiagnosticHistoryKeyProvider()
) {
    companion object {
        internal const val MAX_PLAIN_BYTES = 2 * 1024 * 1024
        private val HEADER = byteArrayOf(0x44, 0x48, 0x53, 0x01)
        private const val IV_BYTES = 12
        private const val TAG_BYTES = 16
        private const val OVERHEAD = 4 + IV_BYTES + TAG_BYTES
    }

    private val atomic = AtomicFile(file)

    private fun artifactsExist(): Boolean =
        file.exists() || File(file.path + ".bak").exists() || File(file.path + ".new").exists()

    @Synchronized
    fun read(): ByteArray? {
        if (!artifactsExist()) return null
        val encoded = atomic.openRead().use { boundedRead(it, MAX_PLAIN_BYTES + OVERHEAD) }
        require(encoded.size >= OVERHEAD && encoded.copyOfRange(0, HEADER.size).contentEquals(HEADER)) {
            "Invalid diagnostic history format"
        }
        val iv = encoded.copyOfRange(HEADER.size, HEADER.size + IV_BYTES)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keys.key(false), GCMParameterSpec(TAG_BYTES * 8, iv))
        cipher.updateAAD(HEADER)
        val plain = cipher.doFinal(encoded, HEADER.size + IV_BYTES, encoded.size - HEADER.size - IV_BYTES)
        if (plain.size > MAX_PLAIN_BYTES) {
            plain.fill(0)
            error("Diagnostic history too large")
        }
        return plain
    }

    /** Fail closed on existing unreadable data. Verify the committed bytes independently. */
    @Synchronized
    fun write(plain: ByteArray) {
        require(plain.size <= MAX_PLAIN_BYTES) { "Diagnostic history too large" }
        read()?.fill(0)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keys.key(true))
        val iv = cipher.iv
        require(iv.size == IV_BYTES) { "Unexpected diagnostic history IV length" }
        cipher.updateAAD(HEADER)
        val encoded = HEADER + iv + cipher.doFinal(plain)
        val output = atomic.startWrite()
        try {
            output.write(encoded)
            atomic.finishWrite(output)
        } catch (failure: Throwable) {
            atomic.failWrite(output)
            throw failure
        }
        val verified = checkNotNull(read()) { "Diagnostic history write not observed" }
        try {
            check(verified.contentEquals(plain)) { "Diagnostic history readback mismatch" }
        } finally {
            verified.fill(0)
        }
    }

    /** Logical deletion; does not claim secure physical erasure of flash storage. */
    @Synchronized
    fun clear() {
        atomic.delete()
        check(!artifactsExist()) { "Diagnostic history deletion not observed" }
    }

    private fun boundedRead(input: InputStream, limit: Int): ByteArray {
        val bytes = ByteArrayOutputStream()
        val chunk = ByteArray(8192)
        while (true) {
            val count = input.read(chunk)
            if (count < 0) break
            if (count == 0) continue
            require(count <= limit - bytes.size()) { "Diagnostic history too large" }
            bytes.write(chunk, 0, count)
        }
        return bytes.toByteArray()
    }
}
