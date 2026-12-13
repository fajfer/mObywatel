// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import android.util.AtomicFile
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiagnosticHistoryStoreTest {
    private val key = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
    private val testKeys = DiagnosticHistoryKeyProvider { key }

    private fun withFile(block: (File) -> Unit) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(context.cacheDir, "diagnostic-history-test-" + UUID.randomUUID())
        check(dir.mkdirs())
        try { block(File(dir, "history.enc")) } finally { dir.deleteRecursively() }
    }

    @Test fun absentFileDoesNotAccessOrGenerateKey() = withFile { file ->
        val store = DiagnosticHistoryStore(file, DiagnosticHistoryKeyProvider { error("unexpected key access") })
        assertNull(store.read())
        assertFalse(file.exists())
    }

    @Test fun roundTripUsesFreshIvForIdenticalData() = withFile { file ->
        val store = DiagnosticHistoryStore(file, testKeys)
        val data = "synthetic diagnostic metadata".toByteArray()
        store.write(data)
        val first = file.readBytes()
        assertArrayEquals(data, store.read())
        store.write(data)
        val second = file.readBytes()
        assertFalse(first.copyOfRange(4, 16).contentEquals(second.copyOfRange(4, 16)))
        assertArrayEquals(data, store.read())
    }

    @Test fun tamperedCiphertextIsNotOverwritten() = withFile { file ->
        val store = DiagnosticHistoryStore(file, testKeys)
        store.write(byteArrayOf(1, 2, 3))
        val damaged = file.readBytes()
        damaged[damaged.lastIndex] = (damaged.last().toInt() xor 1).toByte()
        file.writeBytes(damaged)
        assertTrue(runCatching { store.read() }.isFailure)
        assertTrue(runCatching { store.write(byteArrayOf(9)) }.isFailure)
        assertArrayEquals(damaged, file.readBytes())
    }

    @Test fun missingKeyDoesNotGenerateReplacementForExistingHistory() = withFile { file ->
        DiagnosticHistoryStore(file, testKeys).write(byteArrayOf(7))
        val before = file.readBytes()
        var createCalls = 0
        val missing = DiagnosticHistoryStore(file, DiagnosticHistoryKeyProvider { create ->
            if (create) createCalls++
            error("missing key")
        })
        assertTrue(runCatching { missing.read() }.isFailure)
        assertTrue(runCatching { missing.write(byteArrayOf(8)) }.isFailure)
        assertEquals(0, createCalls)
        assertArrayEquals(before, file.readBytes())
    }

    @Test fun oversizedInputAndOversizedExistingFileAreRejected() = withFile { file ->
        val store = DiagnosticHistoryStore(file, testKeys)
        assertTrue(runCatching { store.write(ByteArray(DiagnosticHistoryStore.MAX_PLAIN_BYTES + 1)) }.isFailure)
        assertFalse(file.exists())
        file.writeBytes(ByteArray(DiagnosticHistoryStore.MAX_PLAIN_BYTES + 33))
        assertTrue(runCatching { store.read() }.isFailure)
        assertTrue(runCatching { store.write(byteArrayOf(1)) }.isFailure)
        assertEquals((DiagnosticHistoryStore.MAX_PLAIN_BYTES + 33).toLong(), file.length())
    }

    @Test fun interruptedAtomicWriteRetainsCommittedSnapshot() = withFile { file ->
        val store = DiagnosticHistoryStore(file, testKeys)
        val previous = byteArrayOf(1, 2, 3)
        store.write(previous)
        AtomicFile(file).startWrite().use { it.write(byteArrayOf(9, 8)) }
        assertArrayEquals(previous, store.read())
    }

    @Test fun androidKeystoreRoundTripUsesIsolatedTestAlias() = withFile { file ->
        val alias = "diagnostic_history_test_" + UUID.randomUUID()
        val provider = AndroidDiagnosticHistoryKeyProvider(alias)
        try {
            val store = DiagnosticHistoryStore(file, provider)
            assertNull(store.read())
            assertTrue(runCatching { provider.key(false) }.isFailure)
            store.write(byteArrayOf(11, 12))
            assertArrayEquals(byteArrayOf(11, 12), store.read())
            assertArrayEquals(byteArrayOf(11, 12), DiagnosticHistoryStore(file, AndroidDiagnosticHistoryKeyProvider(alias)).read())
        } finally {
            KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry(alias) }
        }
    }
}
