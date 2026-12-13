// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONObject
import org.json.JSONArray
import java.util.concurrent.TimeUnit
import java.io.ByteArrayOutputStream
import java.io.StringReader
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

internal enum class NextcloudModule(val title: String, val path: String, val protocol: String) {
    FILES("Menedżer plików", "files", "WebDAV"),
    PASSWORDS("Menedżer haseł", "passwords", "Passwords API"),
    CALENDAR("Kalendarz", "calendar", "CalDAV / VEVENT"),
    TASKS("Lista spraw i zadań", "tasks", "CalDAV / VTODO"),
    NOTES("Notatnik", "notes", "Notes API"),
    TABLES("Tabele", "tables", "Tables API / OCS")
}

internal object NextcloudUrls {
    fun base(value: String): HttpUrl {
        val url = requireNotNull(value.trim().toHttpUrlOrNull()) { "Nieprawidłowy adres serwera." }
        require(url.isHttps && url.username.isEmpty() && url.password.isEmpty() &&
            url.query == null && url.fragment == null) { "Podaj adres HTTPS bez danych logowania, parametrów i fragmentu." }
        return url.newBuilder().encodedPath(url.encodedPath.trimEnd('/') + "/").build()
    }
    fun endpoint(base: HttpUrl, vararg segments: String): HttpUrl = base.newBuilder().apply {
        segments.forEach { segment ->
            require(segment.isNotBlank() && segment != "." && segment != ".." && '/' !in segment && '\\' !in segment)
            addPathSegment(segment)
        }
    }.build()
    fun web(base: HttpUrl, module: NextcloudModule): HttpUrl =
        endpoint(base, "index.php", "apps", module.path)
}

// Redact secrets from implicit logging. No credentials in URLs or exported backups.
internal class NextcloudAccount(val server: String, val login: String, val appPassword: String) {
    override fun toString() = "NextcloudAccount(redacted)"
    init {
        NextcloudUrls.base(server)
        require(login.isNotBlank() && login.length <= 256 && ':' !in login && login.none { it.isISOControl() })
        require(appPassword.isNotBlank() && appPassword.length <= 512 && appPassword.none { it.isISOControl() })
    }
}

internal object NextcloudAccountStore {
    private val encrypted = EncryptedFieldMapStore("owd.nextcloud.account.v1", "nextcloud-account.enc")
    @Synchronized fun load(context: Context): NextcloudAccount? =
        encrypted.loadStrict(context)["account"]?.let {
            NextcloudAccount(it.getValue("server"), it.getValue("login"), it.getValue("appPassword"))
        }
    @Synchronized fun save(context: Context, account: NextcloudAccount) =
        encrypted.save(context, mapOf("account" to mapOf("server" to NextcloudUrls.base(account.server).toString(),
            "login" to account.login, "appPassword" to account.appPassword)))
    @Synchronized fun clear(context: Context) = encrypted.save(context, emptyMap())
}

internal data class NextcloudItem(val label: String, val detail: String)
internal data class NextcloudUser(val uid: String)
internal data class NextcloudTable(val id: Long, val title: String, val rowsCount: Int)
internal data class NextcloudSelectionOption(val id: Long, val label: String)
internal data class NextcloudTableColumn(val id: Long, val title: String, val type: String, val subtype: String = "",
    val options: List<NextcloudSelectionOption> = emptyList()) {
    val isSingleChoice: Boolean get() = type == "selection" && subtype.isEmpty() && options.isNotEmpty()
    val isMultiChoice: Boolean get() = type == "selection" && subtype == "selection-multi" && options.isNotEmpty()
    fun selectedIds(value: String): Set<Long> {
        if (value.isBlank()) return emptySet()
        if (isSingleChoice) return setOf(requireNotNull(value.toLongOrNull()))
        require(isMultiChoice)
        val a = JSONArray(value)
        require(a.length() <= options.size)
        val ids = (0 until a.length()).map { i ->
            requireNotNull(a.get(i).toString().toLongOrNull())
        }
        require(ids.distinct().size == ids.size)
        return ids.toSet()
    }
    fun displayValue(value: String): String {
        if (!isSingleChoice && !isMultiChoice) return value
        return runCatching { selectedIds(value).joinToString(", ") { id ->
            options.firstOrNull { it.id == id }?.label ?: "ID $id"
        } }.getOrDefault(value)
    }
    val supportsNativeEdit: Boolean get() = when (type) {
        "text" -> subtype == "line"
        "number" -> subtype.isEmpty()
        "datetime" -> subtype in setOf("", "date", "time")
        "selection" -> subtype == "check" || isSingleChoice || isMultiChoice
        else -> false
    }
    val inputHint: String get() = when (type) {
        "number" -> "Liczba (kropka lub przecinek dziesiętny)"
        "datetime" -> when (subtype) {
            "date" -> "RRRR-MM-DD"
            "time" -> "GG:MM"
            else -> "RRRR-MM-DD GG:MM"
        }
        "selection" -> "true / false"
        else -> "Tekst"
    }
    fun encodeInput(value: String): Any {
        require(supportsNativeEdit && value.length <= 4000)
        if (type == "text") return value
        val input = value.trim()
        if (isSingleChoice || isMultiChoice) {
            val ids = selectedIds(input)
            require(ids.all { id -> options.any { it.id == id } }) { "Nieznana opcja." }
            return if (isSingleChoice) ids.singleOrNull() ?: JSONObject.NULL
                else JSONArray(ids.sorted())
        }
        if (input.isEmpty()) {
            require(type == "number" || (type == "datetime" && subtype.isEmpty())) { "To pole wymaga wartości." }
            return ""
        }
        return when (type) {
            "number" -> {
                require(input.matches(Regex("[+-]?[0-9]+([.,][0-9]+)?"))) { "Nieprawidłowa liczba." }
                val decimal = input.replace(',', '.').toBigDecimal()
                require(decimal.precision() <= 15 && decimal.scale() <= 12) { "Przekroczono bezpieczną precyzję liczby." }
                decimal
            }
            "datetime" -> {
                when (subtype) {
                    "date" -> java.time.LocalDate.parse(input, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE)
                    "time" -> java.time.LocalTime.parse(input, java.time.format.DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(java.time.format.ResolverStyle.STRICT))
                    else -> java.time.LocalDateTime.parse(input, java.time.format.DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(java.time.format.ResolverStyle.STRICT))
                }
                require(input.matches(when (subtype) {
                    "date" -> Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")
                    "time" -> Regex("[0-9]{2}:[0-9]{2}")
                    else -> Regex("[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}")
                })) { "Nieprawidłowy format daty lub godziny." }
                input
            }
            "selection" -> when (input.lowercase(java.util.Locale.ROOT)) {
                "true" -> true
                "false" -> false
                else -> error("Wybierz prawda albo fałsz.")
            }
            else -> error("Nieobsługiwany typ kolumny.")
        }
    }
}
internal data class NextcloudTableRow(val id: Long, val cells: Map<Long, String>)
internal const val NEXTCLOUD_TABLE_PAGE_SIZE = 50

private val NEXTCLOUD_SEARCH_WHITESPACE = Regex("[\\s\\p{Z}]+")

private fun foldNextcloudPolishSearch(value: String): String {
    val normalized = if (value.all { it.code < 128 }) value else java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFC)
    if (normalized.none { it in "ąćęłńóśźżĄĆĘŁŃÓŚŹŻ" }) return normalized
    return buildString(normalized.length) {
        normalized.forEach { ch -> append(when (ch) {
            'ą', 'Ą' -> 'a'; 'ć', 'Ć' -> 'c'; 'ę', 'Ę' -> 'e'; 'ł', 'Ł' -> 'l'
            'ń', 'Ń' -> 'n'; 'ó', 'Ó' -> 'o'; 'ś', 'Ś' -> 's'; 'ź', 'Ź', 'ż', 'Ż' -> 'z'
            else -> ch
        }) }
    }
}

private fun nextcloudSearchTerms(query: String): List<String> =
    foldNextcloudPolishSearch(query.trim()).split(NEXTCLOUD_SEARCH_WHITESPACE).filter { it.isNotEmpty() }.distinct()

/** Keep the server order and match all search terms against the table title. */
internal fun filterNextcloudTables(tables: List<NextcloudTable>, query: String): List<NextcloudTable> {
    val terms = nextcloudSearchTerms(query)
    if (terms.isEmpty()) return tables
    return tables.filter { table ->
        val title = foldNextcloudPolishSearch(table.title)
        terms.all { term -> title.contains(term, ignoreCase = true) }
    }
}

internal fun filterNextcloudTablePage(rows: List<NextcloudTableRow>, query: String, column: Long?, descending: Boolean, numericSort: Boolean = false): List<NextcloudTableRow> {
    val terms = nextcloudSearchTerms(query)
    val matching = if (terms.isEmpty()) rows else rows.filter { row ->
        val values = row.cells.values.map(::foldNextcloudPolishSearch)
        terms.all { term -> values.any { it.contains(term, ignoreCase = true) } }
    }
    if (column == null) return matching
    if (numericSort) {
        val keyed = matching.map { row -> row to row.cells[column]?.trim()?.replace(',', '.')?.toBigDecimalOrNull() }
        val missingLast = compareBy<Pair<NextcloudTableRow, java.math.BigDecimal?>> { it.second == null }
        val comparator = if (descending) missingLast.thenByDescending { it.second }.thenByDescending { it.first.id }
            else missingLast.thenBy { it.second }.thenBy { it.first.id }
        return keyed.sortedWith(comparator).map { it.first }
    }
    val comparator = compareBy<NextcloudTableRow> { it.cells[column].orEmpty().lowercase(java.util.Locale.ROOT) }
        .thenBy { it.id }
    return matching.sortedWith(if (descending) comparator.reversed() else comparator)
}


internal object NextcloudTablesCodec {
    fun array(raw: String): JSONArray {
        if (raw.trimStart().startsWith("[")) return JSONArray(raw)
        val ocs = JSONObject(raw).getJSONObject("ocs")
        val meta = ocs.getJSONObject("meta")
        check(meta.optString("status") == "ok") { "Serwer nie potwierdził odczytu Tables." }
        return ocs.getJSONArray("data")
    }
    fun tables(raw: String): List<NextcloudTable> {
        val a = array(raw)
        return (0 until minOf(a.length(), 200)).map { i ->
            val t = a.getJSONObject(i)
            val id = t.getLong("id").also { require(it > 0) }
            NextcloudTable(id, t.optString("title", "Tabela $id").take(200), t.optInt("rowsCount", -1))
        }.distinctBy { it.id }
    }
    fun columns(raw: String): List<NextcloudTableColumn> {
        val a = array(raw)
        require(a.length() <= 200) { "Tabela przekracza limit kolumn." }
        return (0 until a.length()).map { i ->
            val c = a.getJSONObject(i)
            val options = c.optJSONArray("selectionOptions")?.let { values ->
                require(values.length() <= 500)
                (0 until values.length()).map { j ->
                    val option = values.getJSONObject(j)
                    NextcloudSelectionOption(option.getLong("id"), option.getString("label").take(400))
                }.also { list -> require(list.map { it.id }.distinct().size == list.size) }
            }.orEmpty()
            NextcloudTableColumn(c.getLong("id"), c.optString("title").take(200), c.optString("type").take(80), c.optString("subtype").take(80), options)
        }.distinctBy { it.id }
    }
    fun textChanges(columns: List<NextcloudTableColumn>, changes: Map<Long, String>): String {
        require(changes.isNotEmpty() && changes.size <= 200)
        val allowed = columns.filter { it.supportsNativeEdit }.associateBy { it.id }
        val data = JSONObject()
        changes.forEach { (id, value) ->
            require(id > 0 && id in allowed && value.length <= 4000)
            data.put(id.toString(), allowed.getValue(id).encodeInput(value))
        }
        // API v1 accepts a column-ID keyed map in the data parameter.
        return JSONObject().put("data", data).toString()
    }

    fun rows(raw: String): List<NextcloudTableRow> {
        val a = array(raw)
        require(a.length() <= NEXTCLOUD_TABLE_PAGE_SIZE) { "Serwer nie zastosował limitu wierszy." }
        val rowIds = HashSet<Long>()
        return (0 until a.length()).map { i ->
            val row = a.getJSONObject(i)
            val id = row.getLong("id")
            require(id > 0 && rowIds.add(id)) { "Nieprawidłowy lub powtórzony identyfikator wiersza." }
            val cells = row.optJSONArray("data") ?: JSONArray()
            require(cells.length() <= 200)
            NextcloudTableRow(id, buildMap {
                for (j in 0 until cells.length()) {
                    val cell = cells.getJSONObject(j)
                    val columnId = cell.getLong("columnId")
                    require(columnId > 0 && !containsKey(columnId)) { "Nieprawidłowy lub powtórzony identyfikator kolumny w wierszu." }
                    val value = cell.opt("value")
                    put(columnId, if (value == null || value == JSONObject.NULL) "" else value.toString().take(4000))
                }
            })
        }
    }
}
internal interface NextcloudGateway {
    fun test(): NextcloudUser
    fun files(): List<NextcloudItem>
    fun calendars(): List<NextcloudItem>
    fun notes(): List<NextcloudItem>
}

/** Initial read-only integration. Passwords session/E2EE and VEVENT/VTODO sync remain separate adapters. */
internal class NextcloudClient(private val account: NextcloudAccount) : NextcloudGateway {
    private val base = NextcloudUrls.base(account.server)
    private val http = OkHttpClient.Builder()
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .eventListenerFactory(IntegrationNetworkEvents.factory(DiagnosticComponent.NEXTCLOUD))
        .addInterceptor(IntegrationDiagnosticInterceptor(DiagnosticComponent.NEXTCLOUD)).build()

    private fun get(url: HttpUrl, method: String = "GET", xml: String? = null, ocs: Boolean = false, json: String? = null): String {
        require(url.scheme == base.scheme && url.host == base.host && url.port == base.port &&
            url.encodedPath.startsWith(base.encodedPath))
        val builder = Request.Builder().url(url)
            .header("Authorization", Credentials.basic(account.login, account.appPassword, Charsets.UTF_8))
            .header("Accept", if (xml == null) "application/json" else "application/xml")
            .header("Cache-Control", "no-store")
        if (ocs) builder.header("OCS-APIRequest", "true")
        if (xml != null) builder.header("Depth", "1")
        require(xml == null || json == null)
        builder.method(method, json?.toRequestBody("application/json; charset=utf-8".toMediaType())
            ?: xml?.toRequestBody("application/xml; charset=utf-8".toMediaType()))
        http.newCall(builder.build()).execute().use { response ->
            check(response.isSuccessful) { "Serwer odpowiedział HTTP ${response.code}. Sprawdź adres, uprawnienia i dostępność modułu." }
            val body = requireNotNull(response.body)
            val maximum = 2 * 1024 * 1024
            check(body.contentLength() <= maximum) { "Odpowiedź przekracza limit." }
            val out = ByteArrayOutputStream()
            body.byteStream().use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    check(out.size() + count <= maximum) { "Odpowiedź przekracza limit." }
                    out.write(buffer, 0, count)
                }
            }
            return out.toString("UTF-8")
        }
    }

    override fun test(): NextcloudUser =
        observeCommunication(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS, DiagnosticStage.NEXTCLOUD_ACCOUNT_CHECK) { testAccount() }

    private fun testAccount(): NextcloudUser {
        val url = NextcloudUrls.endpoint(base, "ocs", "v2.php", "cloud", "user").newBuilder()
            .addQueryParameter("format", "json").build()
        val payload = get(url, ocs = true)
        return observeServicePayload(DiagnosticComponent.NEXTCLOUD) {
            val ocs = JSONObject(payload).getJSONObject("ocs")
            check(ocs.getJSONObject("meta").getString("status") == "ok") { "Nie potwierdzono sesji Nextcloud." }
            val uid = ocs.getJSONObject("data").getString("id")
            require(uid.isNotBlank() && uid.length <= 256)
            NextcloudUser(uid)
        }
    }

    override fun files(): List<NextcloudItem> =
        observeCommunication(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS, DiagnosticStage.FILE_LIST) { dav("files", test().uid) }
    override fun calendars(): List<NextcloudItem> =
        observeCommunication(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS, DiagnosticStage.CALENDAR) { dav("calendars", test().uid) }
    private fun dav(kind: String, uid: String): List<NextcloudItem> {
        val url = NextcloudUrls.endpoint(base, "remote.php", "dav", kind, uid).newBuilder().addPathSegment("").build()
        val xml = """<?xml version="1.0"?><d:propfind xmlns:d="DAV:"><d:prop><d:displayname/><d:resourcetype/></d:prop></d:propfind>"""
        val payload = get(url, "PROPFIND", xml)
        return observeServicePayload(DiagnosticComponent.NEXTCLOUD) { parseDavNames(payload, url.encodedPath) }
    }

    override fun notes(): List<NextcloudItem> =
        observeCommunication(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS, DiagnosticStage.NOTES) { readNotes() }

    private fun readNotes(): List<NextcloudItem> {
        val url = NextcloudUrls.endpoint(base, "index.php", "apps", "notes", "api", "v1", "notes")
            .newBuilder().addQueryParameter("exclude", "content").build()
        val payload = get(url)
        return observeServicePayload(DiagnosticComponent.NEXTCLOUD) {
            val array = JSONArray(payload)
            (0 until minOf(array.length(), 200)).map { i ->
                val item = array.getJSONObject(i)
                NextcloudItem(item.optString("title", "Notatka").take(200), item.optString("category").take(200))
            }
        }
    }

    fun tables(): List<NextcloudTable> =
        observeCommunication(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS, DiagnosticStage.TABLE_LIST) { readTables() }

    private fun readTables(): List<NextcloudTable> {
        val url = NextcloudUrls.endpoint(base, "ocs", "v2.php", "apps", "tables", "api", "2", "tables")
            .newBuilder().addQueryParameter("format", "json").build()
        val payload = get(url, ocs = true)
        return observeServicePayload(DiagnosticComponent.NEXTCLOUD) { NextcloudTablesCodec.tables(payload) }
    }

    fun tableColumns(id: Long): List<NextcloudTableColumn> =
        observeCommunication(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS, DiagnosticStage.TABLE_COLUMNS) { readTableColumns(id) }

    private fun readTableColumns(id: Long): List<NextcloudTableColumn> {
        require(id > 0)
        val url = NextcloudUrls.endpoint(base, "ocs", "v2.php", "apps", "tables", "api", "2", "columns", "table", id.toString())
            .newBuilder().addQueryParameter("format", "json").build()
        val payload = get(url, ocs = true)
        return observeServicePayload(DiagnosticComponent.NEXTCLOUD) { NextcloudTablesCodec.columns(payload) }
    }

    fun tableRows(id: Long, offset: Int): List<NextcloudTableRow> =
        observeCommunication(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS, DiagnosticStage.TABLE_ROWS) { readTableRows(id, offset) }

    private fun readTableRows(id: Long, offset: Int): List<NextcloudTableRow> {
        require(id > 0 && offset >= 0)
        val url = NextcloudUrls.endpoint(base, "index.php", "apps", "tables", "api", "1", "tables", id.toString(), "rows")
            .newBuilder().addQueryParameter("limit", NEXTCLOUD_TABLE_PAGE_SIZE.toString())
            .addQueryParameter("offset", offset.toString()).build()
        val payload = get(url)
        return observeServicePayload(DiagnosticComponent.NEXTCLOUD) { NextcloudTablesCodec.rows(payload) }
    }

    fun createTableRow(tableId: Long, columns: List<NextcloudTableColumn>, changes: Map<Long, String>) =
        observeCommunication(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS, DiagnosticStage.TABLE_CREATE) { performCreateTableRow(tableId, columns, changes) }

    private fun performCreateTableRow(tableId: Long, columns: List<NextcloudTableColumn>, changes: Map<Long, String>) {
        require(tableId > 0)
        val url = NextcloudUrls.endpoint(base, "index.php", "apps", "tables", "api", "1", "tables", tableId.toString(), "rows")
        val response = JSONObject(get(url, method = "POST", json = NextcloudTablesCodec.textChanges(columns, changes)))
        check(response.getLong("id") > 0 && response.getLong("tableId") == tableId)
    }

    fun updateTableRow(tableId: Long, rowId: Long, columns: List<NextcloudTableColumn>, changes: Map<Long, String>) =
        observeCommunication(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS, DiagnosticStage.TABLE_UPDATE) { performUpdateTableRow(tableId, rowId, columns, changes) }

    private fun performUpdateTableRow(tableId: Long, rowId: Long, columns: List<NextcloudTableColumn>, changes: Map<Long, String>) {
        require(tableId > 0 && rowId > 0)
        val url = NextcloudUrls.endpoint(base, "index.php", "apps", "tables", "api", "1", "rows", rowId.toString())
        val current = JSONObject(get(url))
        check(current.getLong("id") == rowId && current.getLong("tableId") == tableId)
        val response = JSONObject(get(url, method = "PUT", json = NextcloudTablesCodec.textChanges(columns, changes)))
        check(response.getLong("id") == rowId && response.getLong("tableId") == tableId)
    }

    fun deleteTableRow(tableId: Long, rowId: Long) =
        observeCommunication(DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS, DiagnosticStage.TABLE_DELETE) { performDeleteTableRow(tableId, rowId) }

    private fun performDeleteTableRow(tableId: Long, rowId: Long) {
        require(tableId > 0 && rowId > 0)
        val url = NextcloudUrls.endpoint(base, "index.php", "apps", "tables", "api", "1", "rows", rowId.toString())
        val current = JSONObject(get(url))
        check(current.getLong("id") == rowId && current.getLong("tableId") == tableId)
        get(url, method = "DELETE")
    }

    companion object {
        internal fun parseDavNames(xml: String, rootPath: String): List<NextcloudItem> {
            // Reject DTD/entity declarations before parsing, never resolve server-supplied hrefs.
            require(!xml.contains("<!DOCTYPE", ignoreCase = true) && !xml.contains("<!ENTITY", ignoreCase = true))
            val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            parser.setInput(StringReader(xml))
            val result = mutableListOf<NextcloudItem>()
            var href = ""; var name = ""; var collection = false; var inResponse = false
            while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.namespace == "DAV:") {
                    when (parser.name) {
                        "response" -> { href = ""; name = ""; collection = false; inResponse = true }
                        "href" -> if (inResponse) href = parser.nextText()
                        "displayname" -> if (inResponse) name = parser.nextText()
                        "collection" -> if (inResponse) collection = true
                    }
                } else if (parser.eventType == XmlPullParser.END_TAG && parser.namespace == "DAV:" && parser.name == "response") {
                    if (href.isNotBlank() && href.trimEnd('/') != rootPath.trimEnd('/') && result.size < 200) {
                        val label = name.ifBlank { href.trimEnd('/').substringAfterLast('/') }.take(200)
                        result.add(NextcloudItem(label, if (collection) "Folder / kolekcja" else "Plik"))
                    }
                    inResponse = false
                }
                parser.next()
            }
            return result
        }
    }
}
