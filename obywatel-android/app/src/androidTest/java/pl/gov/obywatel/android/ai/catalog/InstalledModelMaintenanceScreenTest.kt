// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.catalog

import android.os.Looper
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import pl.gov.obywatel.android.AiSettingsScreen
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest

class InstalledModelMaintenanceScreenTest {
    @get:Rule val composeRule = createComposeRule()
    private lateinit var directory: File
    private lateinit var registryFile: File
    private lateinit var registry: FileInstalledModelRegistry
    private lateinit var store: FileModelArtifactStore
    private lateinit var maintenance: InstalledModelMaintenance
    private val bytes = "model data for UI maintenance".toByteArray()
    private val sha = MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }

    @Before
    fun prepare() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        directory = File(context.cacheDir, "model-maintenance-${System.nanoTime()}")
        check(directory.mkdirs())
        registryFile = File(directory, "ai-models/installed-models.json")
        registry = FileInstalledModelRegistry(registryFile)
        store = FileModelArtifactStore(File(directory, "ai-models/artifacts"))
        val delegate = FileInstalledModelMaintenance.forAppFiles(directory)
        maintenance = object : InstalledModelMaintenance {
            private fun requireBackgroundThread() {
                check(Looper.myLooper() != Looper.getMainLooper()) {
                    "Model maintenance accessed disk on the UI thread"
                }
            }
            override fun installed(): List<InstalledModelRecord> {
                requireBackgroundThread()
                return delegate.installed()
            }
            override fun remove(modelId: String, version: String): Boolean {
                requireBackgroundThread()
                return delegate.remove(modelId, version)
            }
        }
    }

    @After
    fun cleanUp() {
        directory.deleteRecursively()
    }

    private fun install(version: String): InstalledModelRecord {
        val model = AiModelDescriptor(
            "demo", version, AiModelTask.LLM, "Demo", setOf("pl"), "test-runtime", "GGUF",
            bytes.size.toLong(), sha, null, emptySet(), "Apache-2.0",
            "https://models.example.org/model.gguf", emptySet()
        )
        val artifact = store.install(model, ByteArrayInputStream(bytes))
        return InstalledModelRecord(model.id, version, artifact.absolutePath, sha, 123L, AiModelTask.LLM)
            .also(registry::upsert)
    }

    private fun showCatalog(throughSettings: Boolean = false) {
        composeRule.setContent {
            MaterialTheme {
                if (throughSettings) AiSettingsScreen(onBack = {}, maintenance = maintenance)
                else AiModelCatalogScreen(maintenance = maintenance, onBack = {})
            }
        }
        if (throughSettings) {
            composeRule.onNodeWithText("Instalacja i aktywacja modeli").performScrollTo().performClick()
            composeRule.onNodeWithText("Zainstalowane modele AI").performScrollTo().performClick()
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("model-catalog-list").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun requestRemoval(record: InstalledModelRecord) {
        composeRule.onNodeWithTag("model-remove:${record.id}:${record.version}").performClick()
        composeRule.onNodeWithTag("model-remove-dialog").assertIsDisplayed()
    }

    private fun awaitOperation(expectedError: Boolean? = null, disabledRemoval: Boolean = false) {
        // The list/dialog can be observed before the background registry read
        // and the corresponding lazy-row semantics have settled. Wait for the
        // required postcondition, not just for the list container to reappear.
        // Keep a finite wall-clock bound for the shared, loaded CI emulator.
        composeRule.waitUntil(30_000) {
            val listReady = composeRule.onAllNodesWithTag("model-catalog-list").fetchSemanticsNodes().isNotEmpty()
            val dialogClosed = composeRule.onAllNodesWithTag("model-remove-dialog").fetchSemanticsNodes().isEmpty()
            val errorVisible = composeRule.onAllNodesWithTag("model-operation-error").fetchSemanticsNodes().isNotEmpty()
            listReady && dialogClosed && (expectedError == null || errorVisible == expectedError)
        }
        if (disabledRemoval) {
            // LazyColumn only exposes composed rows. Explicitly bring the
            // required keyed row into view before checking its disabled state.
            composeRule.onNodeWithTag("model-catalog-list").performScrollToKey("installed:demo:1.0")
            composeRule.onNodeWithTag("model-remove:demo:1.0").assertIsNotEnabled()
        }
    }

    @Test
    fun settingsExposeMaintenanceAndCancellationPreservesTheSelectedVersion() {
        val selected = install("1.0")
        val remaining = install("2.0")
        val registryBefore = registryFile.readBytes()
        showCatalog(throughSettings = true)

        requestRemoval(selected)
        assertArrayEquals(registryBefore, registryFile.readBytes())
        composeRule.onNodeWithTag("model-remove-cancel").performClick()
        composeRule.onNodeWithTag("model-remove-dialog").assertDoesNotExist()
        assertArrayEquals(registryBefore, registryFile.readBytes())
        assertArrayEquals(bytes, File(selected.artifactPath).readBytes())

        requestRemoval(selected)
        composeRule.onNodeWithTag("model-remove-confirm").performClick()
        awaitOperation()
        // The confirmation dialog can disappear before the asynchronous list refresh is visible.
        // Wait for the actual removal result, not just for the list container to exist.
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("model-remove:demo:1.0").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag("model-remove:demo:2.0").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("model-remove:demo:1.0").assertDoesNotExist()
        assertFalse(File(selected.artifactPath).exists())
        assertArrayEquals(bytes, File(remaining.artifactPath).readBytes())
        assertEquals(listOf(remaining), registry.list())
    }

    @Test
    fun activeVersionCannotOpenTheRemovalDialog() {
        val selected = install("1.0")
        registry.setActive(selected.id, selected.version)
        showCatalog()

        composeRule.onNodeWithTag("model-remove:demo:1.0").assertIsNotEnabled()
        composeRule.onNodeWithTag("model-remove-dialog").assertDoesNotExist()
        assertArrayEquals(bytes, File(selected.artifactPath).readBytes())
        assertTrue(registry.list().single().active)
    }

    @Test
    fun activationAfterConfirmationOpenedIsRecheckedBeforeDeletingFiles() {
        val selected = install("1.0")
        showCatalog()
        requestRemoval(selected)
        registry.setActive(selected.id, selected.version)
        val registryBefore = registryFile.readBytes()

        composeRule.onNodeWithTag("model-remove-confirm").performClick()
        awaitOperation(expectedError = true, disabledRemoval = true)

        composeRule.onNodeWithTag("model-operation-error").assertIsDisplayed()
        composeRule.onNodeWithTag("model-remove:demo:1.0").assertIsNotEnabled()
        assertArrayEquals(registryBefore, registryFile.readBytes())
        assertArrayEquals(bytes, File(selected.artifactPath).readBytes())
    }

    @Test
    fun failedRegistryRefreshDisablesStaleRemovalControlUntilSuccessfulRefresh() {
        val selected = install("1.0")
        val delegate = maintenance
        val failReads = java.util.concurrent.atomic.AtomicBoolean(false)
        maintenance = object : InstalledModelMaintenance {
            override fun installed(): List<InstalledModelRecord> {
                check(!failReads.get()) { "Synthetic registry read failure" }
                return delegate.installed()
            }
            override fun remove(modelId: String, version: String): Boolean =
                delegate.remove(modelId, version)
        }
        showCatalog()
        requestRemoval(selected)
        registry.setActive(selected.id, selected.version)
        val registryBefore = registryFile.readBytes()
        failReads.set(true)

        composeRule.onNodeWithTag("model-remove-confirm").performClick()
        awaitOperation(expectedError = true, disabledRemoval = true)
        composeRule.onNodeWithTag("model-operation-error").assertIsDisplayed()
        composeRule.onNodeWithTag("model-remove:demo:1.0").assertIsNotEnabled()
        assertArrayEquals(registryBefore, registryFile.readBytes())
        assertArrayEquals(bytes, File(selected.artifactPath).readBytes())

        failReads.set(false)
        composeRule.onNodeWithText("Odśwież").performClick()
        awaitOperation(expectedError = false, disabledRemoval = true)
        composeRule.onNodeWithTag("model-remove:demo:1.0").assertIsNotEnabled()
        assertTrue(registry.list().single().active)
    }

    @Test
    fun deletionFailureIsVisibleAndDoesNotRemoveTheRegistryEntry() {
        val selected = install("1.0")
        val versionDirectory = File(selected.artifactPath).parentFile!!
        val displaced = File(versionDirectory.parentFile, "preserved-version")
        assertTrue(versionDirectory.renameTo(displaced))
        versionDirectory.writeText("not a directory")
        val registryBefore = registryFile.readBytes()
        showCatalog()
        requestRemoval(selected)

        composeRule.onNodeWithTag("model-remove-confirm").performClick()
        awaitOperation(expectedError = true)

        composeRule.onNodeWithTag("model-operation-error").assertIsDisplayed()
        assertArrayEquals(registryBefore, registryFile.readBytes())
        assertEquals(listOf(selected), registry.list())
        assertArrayEquals(bytes, File(displaced, "model.bin").readBytes())
    }
}
