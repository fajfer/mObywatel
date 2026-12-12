// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory

internal data class MailCardDavSnapshot(val contacts: List<MailContact>, val token: String?)

internal class MailCardDavClient(endpoint: String, private val login: String, private val password: String) {
    private val base = requireNotNull(endpoint.trim().toHttpUrlOrNull()).also {
        require(it.isHttps && it.username.isEmpty() && it.password.isEmpty() && it.query == null && it.fragment == null)
    }.let { it.newBuilder().encodedPath(it.encodedPath.trimEnd('/') + "/").build() }
    private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .retryOnConnectionFailure(false).connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .eventListenerFactory(IntegrationNetworkEvents.factory(DiagnosticComponent.CARDDAV))
        .addInterceptor(IntegrationDiagnosticInterceptor(DiagnosticComponent.CARDDAV)).build()

    val source: String get() = "carddav:" + MessageDigest.getInstance("SHA-256")
        .digest((base.toString() + "\u0000" + login).toByteArray()).joinToString("") { "%02x".format(it.toInt() and 255) }

    private fun allowed(url: HttpUrl) = url.scheme == base.scheme && url.host == base.host &&
        url.port == base.port && url.username.isEmpty() && url.password.isEmpty() &&
        (url.encodedPath.startsWith(base.encodedPath) || url.encodedPath == base.encodedPath.trimEnd('/')) && url.query == null && url.fragment == null

    private fun request(url: HttpUrl, method: String, xml: String): List<Element> {
        require(allowed(url) && login.isNotBlank() && password.isNotBlank() && ':' !in login)
        val req = Request.Builder().url(url).header("Authorization", Credentials.basic(login, password, Charsets.UTF_8))
            .header("Depth", "1").header("Accept", "application/xml").header("Cache-Control", "no-store")
            .method(method, xml.toRequestBody("application/xml; charset=utf-8".toMediaType())).build()
        return http.newCall(req).execute().use { response ->
            require(response.code == 207) { "CardDAV: HTTP ${response.code}" }
            val body = requireNotNull(response.body)
            val bytes = body.byteStream().use { readMailBytes(it, MailContactCodec.MAX_IMPORT_BYTES) }
            observeServicePayload(DiagnosticComponent.CARDDAV) { parseCardDavResponses(String(bytes, Charsets.UTF_8)) }
        }
    }

    /** RFC 6578 sync-collection: a token is committed only after every changed card was read. */
    fun readIncremental(previous: List<MailContact>, token: String?): MailCardDavSnapshot =
        observeCommunication(DiagnosticComponent.CARDDAV, DiagnosticProtocol.HTTPS, DiagnosticStage.CARDDAV_INCREMENTAL) {
            readIncrementalInternal(previous, token)
        }

    private fun readIncrementalInternal(previous: List<MailContact>, token: String?): MailCardDavSnapshot {
        require(token == null || token.length <= 8192)
        val escaped = token.orEmpty().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val xml = """<?xml version="1.0"?><d:sync-collection xmlns:d="DAV:"><d:sync-token>$escaped</d:sync-token><d:sync-level>1</d:sync-level><d:prop><d:getetag/></d:prop></d:sync-collection>"""
        require(login.isNotBlank() && password.isNotBlank() && ':' !in login)
        val req = Request.Builder().url(base).header("Authorization", Credentials.basic(login, password, Charsets.UTF_8))
            .header("Depth", "0").header("Accept", "application/xml").header("Cache-Control", "no-store")
            .method("REPORT", xml.toRequestBody("application/xml; charset=utf-8".toMediaType())).build()
        val report = http.newCall(req).execute().use { response ->
            // Unsupported REPORT or expired sync token: obtain a complete ETag snapshot instead.
            if (response.code in setOf(400, 403, 405, 409, 501)) {
                // This records a strategy change, not a successful synchronization.
                AppDiagnostics.log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.CARDDAV, DiagnosticProtocol.HTTPS,
                    DiagnosticStage.CARDDAV_FALLBACK, DiagnosticOutcome.START, httpStatus = response.code)
                null
            } else {
                require(response.code == 207) { "CardDAV: HTTP ${response.code}" }
                val bytes = requireNotNull(response.body).byteStream().use { readMailBytes(it, MailContactCodec.MAX_IMPORT_BYTES) }
                observeServicePayload(DiagnosticComponent.CARDDAV) { parseCardDavSyncReport(String(bytes, Charsets.UTF_8)) }
            }
        } ?: return if (token != null) readIncrementalInternal(previous, null) else MailCardDavSnapshot(readBook(previous), null)
        val cached = previous.filter { it.source == source }.associateBy { it.href }
        val result = if (token == null) linkedMapOf<String, MailContact>() else cached.toMutableMap()
        val seen = mutableSetOf<String>()
        for (change in report.changes) {
            val url = requireNotNull(base.resolve(change.href))
            require(allowed(url) && url.encodedPath.trimEnd('/') != base.encodedPath.trimEnd('/'))
            val key = url.toString()
            require(seen.add(key)) { "Powtórzony zasób CardDAV." }
            if (change.deleted) result.remove(key) else {
                val old = cached[key]
                result[key] = if (old != null && old.etag == change.etag) old else download(url, old?.id, change.etag)
            }
        }
        require(result.size <= 10000)
        return MailCardDavSnapshot(result.values.toList(), report.token)
    }

    /** List ETags and download only changed/new cards. No server deletion is inferred from a failed listing. */
    fun readBook(previous: List<MailContact> = emptyList()): List<MailContact> = readBook(base, previous)

    private fun readBook(url: HttpUrl, previous: List<MailContact>): List<MailContact> =
        observeCommunication(DiagnosticComponent.CARDDAV, DiagnosticProtocol.HTTPS, DiagnosticStage.CARDDAV_BOOK) {
            readBookInternal(url, previous)
        }

    private fun readBookInternal(url: HttpUrl, previous: List<MailContact>): List<MailContact> {
        val xml = """<?xml version="1.0"?><d:propfind xmlns:d="DAV:"><d:prop><d:getetag/><d:resourcetype/></d:prop></d:propfind>"""
        val entries = request(url, "PROPFIND", xml)
        require(entries.isNotEmpty()) { "Niepełna lista CardDAV." }
        // A complete Depth:1 PROPFIND includes the collection itself; reject partial listings.
        require(entries.any { response ->
            val href = response.children("DAV:", "href").singleOrNull()?.textContent ?: return@any false
            val resource = url.resolve(href) ?: return@any false
            allowed(resource) && resource.encodedPath.trimEnd('/') == url.encodedPath.trimEnd('/') &&
                successfulProperties(response).flatMap { it.children("DAV:", "resourcetype") }
                    .any { it.children("DAV:", "collection").isNotEmpty() || it.children("urn:ietf:params:xml:ns:carddav", "addressbook").isNotEmpty() }
        }) { "Brak potwierdzenia pełnej książki CardDAV." }
        val cached = previous.filter { it.source == source }.associateBy { it.href }
        return entries.mapNotNull { response ->
            val href = response.children("DAV:", "href").single().textContent
            val resource = requireNotNull(url.resolve(href))
            require(allowed(resource))
            val properties = successfulProperties(response)
            require(properties.isNotEmpty()) { "Niepełna odpowiedź CardDAV." }
            val collection = properties.flatMap { it.children("DAV:", "resourcetype") }
                .any { it.children("DAV:", "collection").isNotEmpty() || it.children("urn:ietf:params:xml:ns:carddav", "addressbook").isNotEmpty() }
            if (collection || resource.encodedPath.trimEnd('/') == url.encodedPath.trimEnd('/')) return@mapNotNull null
            val tag = properties.flatMap { it.children("DAV:", "getetag") }.singleOrNull()?.textContent.orEmpty()
            val old = cached[resource.toString()]
            if (old != null && tag.isNotBlank() && old.etag == tag) old
            else download(resource, old?.id, tag)
        }.also { require(it.size <= 10000 && it.map { contact -> contact.href }.distinct().size == it.size) }
    }

    private fun download(url: HttpUrl, id: String?, listedTag: String): MailContact =
        observeCommunication(DiagnosticComponent.CARDDAV, DiagnosticProtocol.HTTPS, DiagnosticStage.CARDDAV_DOWNLOAD) {
            downloadInternal(url, id, listedTag)
        }

    private fun downloadInternal(url: HttpUrl, id: String?, listedTag: String): MailContact {
        require(allowed(url))
        val req = Request.Builder().url(url).header("Authorization", Credentials.basic(login, password, Charsets.UTF_8))
            .header("Accept", "text/vcard").header("Cache-Control", "no-store").get().build()
        return http.newCall(req).execute().use { response ->
            require(response.isSuccessful) { "CardDAV: HTTP ${response.code}" }
            val bytes = requireNotNull(response.body).byteStream().use { readMailBytes(it, 256 * 1024) }
            val parsed = observeServicePayload(DiagnosticComponent.CARDDAV) {
                MailContactCodec.parse(String(bytes, Charsets.UTF_8), source).single()
            }
            parsed.copy(id = id ?: parsed.id, href = url.toString(), etag = response.header("ETag") ?: listedTag)
        }
    }

    /** Explicitly selected contact upload. New resources never overwrite existing resources. */
    fun upload(contact: MailContact): MailContact =
        observeCommunication(DiagnosticComponent.CARDDAV, DiagnosticProtocol.HTTPS, DiagnosticStage.CARDDAV_UPLOAD) {
            uploadInternal(contact)
        }

    private fun uploadInternal(contact: MailContact): MailContact {
        val updating = contact.source == source && contact.href.isNotBlank()
        val url = if (updating) requireNotNull(contact.href.toHttpUrlOrNull()) else
            base.newBuilder().addPathSegment(java.util.UUID.nameUUIDFromBytes(contact.id.toByteArray(Charsets.UTF_8)).toString() + ".vcf").build()
        require(allowed(url))
        if (updating) require(contact.etag.isNotBlank() && !contact.etag.startsWith("W/") && contact.etag.startsWith('"')) {
            "Brak silnego ETag. Najpierw odśwież kontakt."
        }
        // vCard 3.0 is broadly interoperable with CardDAV servers.
        val card = requireNotNull(ezvcard.Ezvcard.parse(contact.vcard).first())
        if (card.uid == null) card.setUid(ezvcard.property.Uid("urn:uuid:" + java.util.UUID.nameUUIDFromBytes(contact.id.toByteArray(Charsets.UTF_8))))
        val payload = ezvcard.Ezvcard.write(card).version(ezvcard.VCardVersion.V3_0).go()
        val req = Request.Builder().url(url).header("Authorization", Credentials.basic(login, password, Charsets.UTF_8))
            .header(if (updating) "If-Match" else "If-None-Match", if (updating) contact.etag else "*")
            .put(payload.toRequestBody("text/vcard; charset=utf-8".toMediaType())).build()
        http.newCall(req).execute().use { response ->
            mailCheckCardDavUploadStatus(response.code)
        }
        return download(url, if (updating) contact.id else null, "")
    }

    /** The Nextcloud addressbook home contains individual collections. */
    fun readHome(previous: List<MailContact> = emptyList()): List<MailContact> =
        observeCommunication(DiagnosticComponent.CARDDAV, DiagnosticProtocol.HTTPS, DiagnosticStage.CARDDAV_HOME) {
            readHomeInternal(previous)
        }

    private fun readHomeInternal(previous: List<MailContact>): List<MailContact> {
        val xml = """<?xml version="1.0"?><d:propfind xmlns:d="DAV:"><d:prop><d:resourcetype/><d:displayname/></d:prop></d:propfind>"""
        val books = request(base, "PROPFIND", xml).mapNotNull { response ->
            val property = successfulProperties(response)
            val isBook = property.flatMap { it.children("DAV:", "resourcetype") }
                .any { it.children("urn:ietf:params:xml:ns:carddav", "addressbook").isNotEmpty() }
            if (!isBook) null else {
                val href = response.children("DAV:", "href").single().textContent
                requireNotNull(base.resolve(href)).also { require(allowed(it)) }
            }
        }.distinct()
        require(books.size <= 100)
        return books.flatMap { readBook(it, previous) }.also { require(it.size <= 10000) }
    }

    companion object {
        fun nextcloud(account: NextcloudAccount): MailCardDavClient {
            val uid = NextcloudClient(account).test().uid
            val endpoint = NextcloudUrls.endpoint(NextcloudUrls.base(account.server),
                "remote.php", "dav", "addressbooks", "users", uid).newBuilder().addPathSegment("").build()
            return MailCardDavClient(endpoint.toString(), account.login, account.appPassword)
        }
    }
}

private fun Element.children(namespace: String, name: String): List<Element> =
    (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }
        .filter { it.namespaceURI == namespace && it.localName == name }

private fun successfulProperties(response: Element): List<Element> =
    response.children("DAV:", "propstat").filter { state ->
        state.children("DAV:", "status").singleOrNull()?.textContent?.trim()?.matches(Regex("HTTP/\\d(?:\\.\\d)? 200(?: .*)?")) == true
    }.flatMap { it.children("DAV:", "prop") }

private fun parseCardDavRoot(xml: String): Element {
    require(!xml.contains("<!DOCTYPE", ignoreCase = true) && !xml.contains("<!ENTITY", ignoreCase = true))
    val factory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        isExpandEntityReferences = false
    }
    val builder = factory.newDocumentBuilder()
    builder.setEntityResolver { _, _ -> throw org.xml.sax.SAXException("External entity forbidden") }
    val root = builder.parse(InputSource(StringReader(xml))).documentElement
    require(root.namespaceURI == "DAV:" && root.localName == "multistatus")
    return root
}

internal fun parseCardDavResponses(xml: String): List<Element> = parseCardDavRoot(xml).children("DAV:", "response")

internal data class MailCardDavChange(val href: String, val deleted: Boolean, val etag: String = "")
internal data class MailCardDavReport(val token: String, val changes: List<MailCardDavChange>)

internal fun parseCardDavSyncReport(xml: String): MailCardDavReport {
    val root = parseCardDavRoot(xml)
    val token = root.children("DAV:", "sync-token").single().textContent
    require(token.isNotBlank() && token.length <= 8192)
    val changes = root.children("DAV:", "response").map { response ->
        val href = response.children("DAV:", "href").single().textContent
        require(href.isNotBlank())
        val status = response.children("DAV:", "status").singleOrNull()?.textContent?.trim()
        val deleted = status?.matches(Regex("HTTP/\\d(?:\\.\\d)? 404(?: .*)?")) == true
        if (deleted) MailCardDavChange(href, true) else {
            // Reject 507/truncated reports and unexpected per-resource failures.
            require(status == null || status.matches(Regex("HTTP/\\d(?:\\.\\d)? 200(?: .*)?")))
            val tag = successfulProperties(response).flatMap { it.children("DAV:", "getetag") }.single().textContent
            require(tag.isNotBlank())
            MailCardDavChange(href, false, tag)
        }
    }
    require(changes.size <= 10000 && changes.map { it.href }.distinct().size == changes.size)
    return MailCardDavReport(token, changes)
}
