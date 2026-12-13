// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class MedicalArchiveFailClosedTest {
    private fun withArchive(name: String, block: (Context, File) -> Unit) {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(base.cacheDir, "medical-test-" + UUID.randomUUID())
        check(dir.mkdirs())
        val context = object : ContextWrapper(base) {
            override fun getNoBackupFilesDir(): File = dir
        }
        try { block(context, File(dir, name)) } finally { dir.deleteRecursively() }
    }

    @Test fun brokenMedicalArchiveCannotBeExportedAsEmptyOrOverwrittenByImport() {
        withArchive("medical_history_archive.enc") { context, file ->
            val broken = byteArrayOf(1, 2, 3)
            file.writeBytes(broken)
            assertTrue(runCatching { exportMedicalHistoryArchive(context) }.isFailure)
            assertTrue(runCatching {
                importMedicalHistoryArchive(context, """{"version":1,"entries":[]}""")
            }.isFailure)
            assertArrayEquals(broken, file.readBytes())
        }
    }

    @Test fun brokenFamilyArchiveRemainsUnchangedAfterFailedImportAndExport() {
        withArchive("family_health_records.enc") { context, file ->
            val broken = byteArrayOf(4, 5, 6)
            file.writeBytes(broken)
            assertTrue(runCatching { exportFamilyHealthArchive(context) }.isFailure)
            assertTrue(runCatching {
                importFamilyHealthArchive(context, """{"version":1,"children":[]}""")
            }.isFailure)
            assertArrayEquals(broken, file.readBytes())
        }
    }

    @Test fun absentArchivesCanBeExportedWithoutCreatingFilesOrKeys() {
        withArchive("medical_history_archive.enc") { context, file ->
            assertEquals(0, org.json.JSONObject(exportMedicalHistoryArchive(context)).getJSONArray("entries").length())
            assertFalse(file.exists())
        }
        withArchive("family_health_records.enc") { context, file ->
            assertEquals(0, org.json.JSONObject(exportFamilyHealthArchive(context)).getJSONArray("children").length())
            assertFalse(file.exists())
        }
    }

    @Test fun missingRequiredImportArrayIsNotAnEmptyArchive() {
        withArchive("medical_history_archive.enc") { context, file ->
            assertTrue(runCatching { importMedicalHistoryArchive(context, """{"version":1}""") }.isFailure)
            assertFalse(file.exists())
        }
        withArchive("family_health_records.enc") { context, file ->
            assertTrue(runCatching { importFamilyHealthArchive(context, """{"version":1}""") }.isFailure)
            assertFalse(file.exists())
        }
    }
}
