// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import android.util.AtomicFile
import androidx.work.*
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.json.JSONArray
import pl.gov.obywatel.android.ai.catalog.StrictJsonObjectDecoder
import java.io.File
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object DocumentCatalogUpdatePolicy {
    const val REPO = "bartoszruta26-droid/mObywatel-2.0"
    const val PATH = "obywatel-android/app/src/main/assets/content/documents/official"
    const val MAX_FILE = 128 * 1024
    const val MAX_SNAPSHOT = 8 * 1024 * 1024
    val shaPattern = Regex("[0-9a-f]{40}")
    val idPattern = Regex("[a-zA-Z0-9_-]{1,120}")

    fun gitBlobSha(bytes: ByteArray): String = MessageDigest.getInstance("SHA-1").run {
        update("blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8))
        digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
    }
    fun manifest(root: JSONObject): Set<String> {
        require(root.getInt("schemaVersion") == 5 && root.getString("locale") == "pl-PL")
        val ids = root.getJSONArray("documents")
        require(ids.length() in 1..1000)
        val result = (0 until ids.length()).map { ids.getString(it).also { id -> require(idPattern.matches(id)) } }
        require(result.distinct().size == result.size)
        return result.toSet()
    }

    /** Positional storage keys cannot be reinterpreted by a remote schema change.
     * Titles and labels remain those reviewed in the installed APK; changes to
     * those, new documents, routes and legal notices require an APK update. */
    fun compatible(candidate: JSONObject, shipped: JSONObject): JSONObject {
        require(candidate.keys().asSequence().all { it in setOf("title", "fields", "defaults", "suggestions") })
        require(candidate.get("title") == shipped.get("title"))
        val fields = shipped.getJSONArray("fields")
        val incoming = candidate.getJSONArray("fields")
        require(incoming.length() == fields.length() && (0 until fields.length()).all { incoming.get(it) == fields.get(it) })
        val keys = (0 until fields.length()).map { "f$it" }.toSet()
        val defaults = candidate.optJSONObject("defaults") ?: JSONObject()
        require(!candidate.has("defaults") || candidate.get("defaults") is JSONObject)
        defaults.keys().forEach { key ->
            require(key in keys)
            val value = defaults.get(key)
            require(value is String && value.length <= 32768)
        }
        val suggestions = candidate.optJSONObject("suggestions") ?: JSONObject()
        require(!candidate.has("suggestions") || candidate.get("suggestions") is JSONObject)
        suggestions.keys().forEach { key ->
            require(key in keys)
            val values = suggestions.getJSONArray(key)
            require(values.length() <= 256)
            for (i in 0 until values.length()) {
                val value = values.get(i)
                require(value is String && value.length <= 4096)
            }
        }
        return candidate
    }
}

internal object DownloadedOfficialCatalog {
    private fun prefs(context: Context) = context.getSharedPreferences("catalog_update_v1", Context.MODE_PRIVATE)
    fun enabled(context: Context) = prefs(context).getBoolean("enabled", false)
    fun wifiOnly(context: Context) = prefs(context).getBoolean("wifi", true)
    fun status(context: Context) = prefs(context).getString("status", "Nie sprawdzano aktualizacji.").orEmpty()
    fun checkedAt(context: Context) = prefs(context).getLong("checkedAt", 0)
    @Synchronized fun configure(context: Context, enabled: Boolean, wifi: Boolean) {
        check(prefs(context).edit().putBoolean("enabled", enabled).putBoolean("wifi", wifi).commit())
        DocumentCatalogUpdateScheduler.schedule(context, replace = true)
    }
    private fun file(context: Context) = AtomicFile(File(context.noBackupFilesDir, "official-catalog-update-v1.json"))
    private var generation = 0L
    private var loaded = false
    private var snapshot: JSONObject? = null

    @Synchronized private fun snapshot(context: Context): JSONObject? {
        if (!loaded) {
            snapshot = runCatching {
                val target = file(context)
                if (!target.baseFile.exists()) return@runCatching null
                require(target.baseFile.length() <= DocumentCatalogUpdatePolicy.MAX_SNAPSHOT)
                val root = observeCommunication(DiagnosticComponent.JSON_CATALOG, DiagnosticProtocol.LOCAL, DiagnosticStage.CATALOG_CACHE_LOAD) {
                    StrictJsonObjectDecoder.decodeObject(target.readFully(), DocumentCatalogUpdatePolicy.MAX_SNAPSHOT, "katalog JSON")
                }
                require(DocumentCatalogUpdatePolicy.shaPattern.matches(root.getString("commit")))
                val docs = root.getJSONObject("documents")
                val shipped = BundledOfficialContent.documents(context)
                require(docs.keys().asSequence().toSet() == shipped.keys().asSequence().toSet())
                docs.keys().forEach { id ->
                    DocumentCatalogUpdatePolicy.compatible(docs.getJSONObject(id), shipped.getJSONObject(id))
                    require(DocumentCatalogUpdatePolicy.shaPattern.matches(root.getJSONObject("blobs").getString(id)))
                }
                root
            }.getOrNull()
            loaded = true
        }
        return snapshot
    }
    @Synchronized fun entry(context: Context, id: String): JSONObject? =
        snapshot(context)?.optJSONObject("documents")?.optJSONObject(id)
    @Synchronized fun commit(context: Context): String? = snapshot(context)?.optString("commit")
    @Synchronized fun restoreBundled(context: Context) {
        generation++
        check(prefs(context).edit().putBoolean("enabled", false).putString("status", "Przywrócono katalog z aplikacji.").commit())
        file(context).delete()
        snapshot = null
        loaded = true
        WorkManager.getInstance(context).cancelUniqueWork(DocumentCatalogUpdateScheduler.PERIODIC)
        WorkManager.getInstance(context).cancelUniqueWork(DocumentCatalogUpdateScheduler.MANUAL)
    }
    private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .eventListenerFactory(IntegrationNetworkEvents.factory(DiagnosticComponent.JSON_CATALOG))
        .addInterceptor(IntegrationDiagnosticInterceptor(DiagnosticComponent.JSON_CATALOG)).build()
    private fun fetch(url: String, limit: Int): ByteArray {
        val request = Request.Builder().url(url).header("Accept", "application/json")
            .header("User-Agent", "DocumentCatalogUpdater/1").build()
        http.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            val body = requireNotNull(response.body)
            require(body.contentLength() <= limit)
            val out = ByteArrayOutputStream()
            body.byteStream().use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(out.size() + count <= limit)
                    out.write(buffer, 0, count)
                }
            }
            return out.toByteArray()
        }
    }

    // Only one candidate can be assembled at a time; all network operations
    // are on the worker thread and publication is one atomic file replacement.
    private val updateLock = Any()
    fun update(context: Context, manual: Boolean): Boolean = synchronized(updateLock) {
        val p = prefs(context)
        val startingGeneration = synchronized(this) { generation }
        if (!manual && !enabled(context)) {
            recordLocalDecision(LocalOperationDecision.CATALOG_DISABLED)
            return@synchronized true
        }
        try {
            val policy = DocumentCatalogUpdatePolicy
            val api = "https://api.github.com/repos/${policy.REPO}"
            val revisionPayload = fetch("$api/commits/main", 2 * 1024 * 1024)
            val revision = observeCommunication(DiagnosticComponent.JSON_CATALOG, DiagnosticProtocol.LOCAL, DiagnosticStage.CATALOG_REVISION) {
                JSONObject(revisionPayload.toString(Charsets.UTF_8)).getString("sha").also { require(policy.shaPattern.matches(it)) }
            }
            val old = snapshot(context)
            if (old?.optString("commit") == revision) {
                synchronized(this) {
                    if (startingGeneration == generation) p.edit().putLong("checkedAt", System.currentTimeMillis()).apply()
                }
                recordLocalDecision(LocalOperationDecision.CATALOG_UNCHANGED)
                return@synchronized true
            }
            val listingPayload = fetch("$api/contents/${policy.PATH}?ref=$revision", 2 * 1024 * 1024)
            val hashes = observeCommunication(DiagnosticComponent.JSON_CATALOG, DiagnosticProtocol.LOCAL, DiagnosticStage.CATALOG_LISTING) {
                val listing = JSONArray(listingPayload.toString(Charsets.UTF_8))
                require(listing.length() <= 1000)
                val result = mutableMapOf<String, String>()
                for (i in 0 until listing.length()) {
                val item = listing.getJSONObject(i)
                val name = item.getString("name")
                if (item.getString("type") == "file" && name.endsWith(".json")) {
                    val id = name.removeSuffix(".json")
                    require(policy.idPattern.matches(id) && item.getString("path") == "${policy.PATH}/$name")
                    val hash = item.getString("sha")
                    require(policy.shaPattern.matches(hash) && result.put(id, hash) == null)
                }
                }
                result
            }
            fun raw(id: String): ByteArray {
                val bytes = fetch("https://raw.githubusercontent.com/${policy.REPO}/$revision/${policy.PATH}/$id.json", policy.MAX_FILE)
                observeCommunication(DiagnosticComponent.JSON_CATALOG, DiagnosticProtocol.LOCAL, DiagnosticStage.CATALOG_BLOB_VERIFY) {
                    require(policy.gitBlobSha(bytes) == hashes[id]) { "Niezgodny skrót pliku." }
                }
                return bytes
            }
            val manifestBytes = raw("index")
            val shipped = BundledOfficialContent.documents(context)
            val known = shipped.keys().asSequence().toSet()
            val ids = observeCommunication(DiagnosticComponent.JSON_CATALOG, DiagnosticProtocol.LOCAL, DiagnosticStage.CATALOG_MANIFEST) {
                policy.manifest(StrictJsonObjectDecoder.decodeObject(manifestBytes, policy.MAX_FILE, "indeks")).also {
                    require(hashes.keys - "index" == it)
                    require(it.containsAll(known)) { "Niekompletny katalog." }
                }
            }
            val docs = JSONObject()
            val blobs = JSONObject()
            var incompatible = 0
            val compatibility = CommunicationObservation(DiagnosticComponent.JSON_CATALOG, DiagnosticProtocol.LOCAL, DiagnosticStage.CATALOG_COMPATIBILITY)
            try {
            known.forEach { id ->
                val baseline = shipped.getJSONObject(id)
                val bytes = context.assets.open("content/documents/official/$id.json").use { it.readBytes() }
                val hash = hashes.getValue(id)
                val candidate = when {
                    policy.gitBlobSha(bytes) == hash -> baseline
                    old?.optJSONObject("blobs")?.optString(id) == hash -> requireNotNull(old).getJSONObject("documents").getJSONObject(id)
                    else -> StrictJsonObjectDecoder.decodeObject(raw(id), policy.MAX_FILE, "dokument JSON")
                }
                val checked = runCatching { policy.compatible(candidate, baseline) }.getOrElse {
                    incompatible++; old?.optJSONObject("documents")?.optJSONObject(id) ?: baseline
                }
                docs.put(id, checked)
                require(docs.length() <= 1000)
                // Do not cache rejected remote hashes as if their bytes were accepted.
                blobs.put(id, when {
                    checked === baseline -> policy.gitBlobSha(bytes)
                    checked !== candidate -> old?.optJSONObject("blobs")?.optString(id) ?: policy.gitBlobSha(bytes)
                    else -> hash
                })
            }
            compatibility.success()
            } catch (failure: Exception) {
                compatibility.failed(failure)
                throw failure
            }
            if (incompatible > 0) recordLocalDecision(LocalOperationDecision.CATALOG_INCOMPATIBLE)
            val next = JSONObject().put("commit", revision).put("documents", docs).put("blobs", blobs)
            val data = next.toString().toByteArray(Charsets.UTF_8)
            require(data.size <= policy.MAX_SNAPSHOT)
            synchronized(this) publish@{
                // A user reset during download wins, even for an explicit refresh.
                if (startingGeneration != generation || (!manual && !enabled(context))) {
                    recordLocalDecision(LocalOperationDecision.CATALOG_SUPERSEDED)
                    return@publish
                }
                observeCommunication(DiagnosticComponent.JSON_CATALOG, DiagnosticProtocol.LOCAL, DiagnosticStage.CATALOG_COMMIT) {
                    val target = file(context)
                    val output = target.startWrite()
                    try { output.write(data); target.finishWrite(output) }
                    catch (failure: Exception) { target.failWrite(output); throw failure }
                    snapshot = next; loaded = true
                }
                p.edit().putString("status", "Sprawdzono ${known.size} dokumentów. Pominięto ${incompatible + (ids - known).size} zmian wymagających nowej wersji aplikacji.")
                    .putLong("checkedAt", System.currentTimeMillis()).apply()
            }
            true
        } catch (_: Exception) {
            synchronized(this) {
                if (startingGeneration == generation) p.edit().putString("status", "Aktualizacja nie powiodła się. Zachowano ostatni działający katalog.")
                    .putLong("checkedAt", System.currentTimeMillis()).apply()
            }
            false
        }
    }
}

class DocumentCatalogUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (DownloadedOfficialCatalog.update(applicationContext, inputData.getBoolean("manual", false))) Result.success()
        else Result.failure()
    }
}

internal object DocumentCatalogUpdateScheduler {
    const val PERIODIC = "official-json-catalog-periodic"
    const val MANUAL = "official-json-catalog-manual"
    fun schedule(context: Context, replace: Boolean = false) {
        val manager = WorkManager.getInstance(context)
        if (!DownloadedOfficialCatalog.enabled(context)) {
            manager.cancelUniqueWork(PERIODIC)
            return
        }
        val constraints = Constraints.Builder().setRequiredNetworkType(
            if (DownloadedOfficialCatalog.wifiOnly(context)) NetworkType.UNMETERED else NetworkType.CONNECTED
        ).build()
        val request = PeriodicWorkRequestBuilder<DocumentCatalogUpdateWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints).build()
        observeCommunication(DiagnosticComponent.JSON_CATALOG, DiagnosticProtocol.LOCAL, DiagnosticStage.CATALOG_SCHEDULE) {
            manager.enqueueUniquePeriodicWork(PERIODIC,
                if (replace) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
    fun request(context: Context) {
        val constraints = Constraints.Builder().setRequiredNetworkType(
            if (DownloadedOfficialCatalog.wifiOnly(context)) NetworkType.UNMETERED else NetworkType.CONNECTED
        ).build()
        observeCommunication(DiagnosticComponent.JSON_CATALOG, DiagnosticProtocol.LOCAL, DiagnosticStage.CATALOG_SCHEDULE) {
            WorkManager.getInstance(context).enqueueUniqueWork(MANUAL, ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<DocumentCatalogUpdateWorker>()
                    .setInputData(workDataOf("manual" to true)).setConstraints(constraints).build())
        }
    }
}
