// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/** Historical identities are never merged into the live process sequence. */
internal data class DiagnosticHistoryIdentity(val sessionId: UUID, val sequence: Long)

internal data class StoredDiagnosticEvent(
    val identity: DiagnosticHistoryIdentity,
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
    val httpStatus: Int?,
    val operationId: Long?,
    val network: DiagnosticNetworkSnapshot? = null,
    val llmMetrics: DiagnosticLlmMetrics? = null,
    val memorySample: DiagnosticMemorySample? = null
) {
    init {
        require(identity.sequence > 0 && timestampMillis >= 0)
        require(level != DiagnosticLevel.OFF)
        require(port == null || port in 1..65535)
        require(elapsedMillis == null || elapsedMillis >= 0)
        require(httpStatus == null || httpStatus in 100..599)
        require(operationId == null || operationId > 0)
        require(network == null || (component == DiagnosticComponent.APP && stage in setOf(DiagnosticStage.NETWORK_OBSERVATION, DiagnosticStage.NETWORK_TRANSPORT_CHANGE) && outcome == DiagnosticOutcome.OK))
        require(llmMetrics == null || (component == DiagnosticComponent.AI && stage == DiagnosticStage.LLM_TOKEN_GENERATION && outcome == DiagnosticOutcome.OK))
        require(memorySample == null || (component == DiagnosticComponent.APP && stage == DiagnosticStage.APP_MEMORY_SAMPLE && outcome == DiagnosticOutcome.OK))
    }
    val operationIdentity: Pair<UUID, Long>? get() = operationId?.let { identity.sessionId to it }
}

/** Explicit allowlist; only approved typed metrics, no report text or user content. */
internal fun historicalDiagnosticEvent(sessionId: UUID, event: DiagnosticEvent) = StoredDiagnosticEvent(
    DiagnosticHistoryIdentity(sessionId, event.sequence), event.timestampMillis,
    event.level, event.component, event.protocol, event.stage, event.outcome,
    event.auth, event.port, event.elapsedMillis, event.error, event.httpStatus, event.operationId,
    event.network?.copy(transports = event.network.transports.toSet()), event.llmMetrics, event.memorySample
)

internal fun mergeDiagnosticHistory(vararg snapshots: List<StoredDiagnosticEvent>): List<StoredDiagnosticEvent> {
    val result = linkedMapOf<DiagnosticHistoryIdentity, StoredDiagnosticEvent>()
    for (snapshot in snapshots) for (event in snapshot) {
        val existing = result[event.identity]
        require(existing == null || existing == event) { "Conflicting diagnostic history identity" }
        if (existing == null) result[event.identity] = event
    }
    return result.values.toList()
}

internal data class DiagnosticHistorySnapshot(
    val observedAtMillis: Long,
    val events: List<StoredDiagnosticEvent>
) {
    init { require(observedAtMillis >= 0) }
}

internal object DiagnosticHistoryCodec {
    const val MAX_EVENTS = 2000
    private const val VERSION = 2
    private val version1Fields = setOf("session", "sequence", "timestamp", "level", "component",
        "protocol", "stage", "outcome", "auth", "port", "elapsed", "error", "http", "operation")
    private val version2Fields = version1Fields + setOf("network", "llmMetrics", "memorySample")

    fun encode(events: List<StoredDiagnosticEvent>): ByteArray =
        encodeSnapshot(DiagnosticHistorySnapshot(events.maxOfOrNull { it.timestampMillis } ?: 0L, events))

    fun encodeSnapshot(snapshot: DiagnosticHistorySnapshot): ByteArray {
        require(snapshot.events.size <= MAX_EVENTS)
        val rows = JSONArray()
        mergeDiagnosticHistory(snapshot.events).forEach { e ->
            rows.put(JSONObject().apply {
                put("session", e.identity.sessionId.toString())
                put("sequence", e.identity.sequence)
                put("timestamp", e.timestampMillis)
                put("level", e.level.name)
                put("component", e.component.name)
                put("protocol", e.protocol.name)
                put("stage", e.stage.name)
                put("outcome", e.outcome.name)
                put("auth", e.auth.name)
                put("port", e.port ?: JSONObject.NULL)
                put("elapsed", e.elapsedMillis ?: JSONObject.NULL)
                put("error", e.error?.name ?: JSONObject.NULL)
                put("http", e.httpStatus ?: JSONObject.NULL)
                put("operation", e.operationId ?: JSONObject.NULL)
                put("network", e.network?.let(DiagnosticMetricJson::network) ?: JSONObject.NULL)
                put("llmMetrics", e.llmMetrics?.let(DiagnosticMetricJson::llm) ?: JSONObject.NULL)
                put("memorySample", e.memorySample?.let(DiagnosticMetricJson::memory) ?: JSONObject.NULL)
            })
        }
        val bytes = JSONObject().put("version", VERSION).put("observedAt", snapshot.observedAtMillis)
            .put("events", rows).toString().toByteArray(Charsets.UTF_8)
        if (bytes.size > DiagnosticHistoryStore.MAX_PLAIN_BYTES) {
            bytes.fill(0)
            error("Diagnostic history too large")
        }
        return bytes
    }

    fun decode(bytes: ByteArray): List<StoredDiagnosticEvent> = decodeSnapshot(bytes).events

    fun decodeSnapshot(bytes: ByteArray): DiagnosticHistorySnapshot {
        require(bytes.size <= DiagnosticHistoryStore.MAX_PLAIN_BYTES)
        val raw = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes)).toString()
        val tokener = JSONTokener(raw)
        val root = tokener.nextValue() as? JSONObject ?: error("Invalid diagnostic history")
        require(tokener.nextClean().code == 0)
        require(root.keys().asSequence().toSet() == setOf("version", "observedAt", "events"))
        val version = integer(root, "version")
        require(version == 1L || version == VERSION.toLong())
        val rows = root.get("events") as? JSONArray ?: error("Invalid diagnostic history events")
        require(rows.length() <= MAX_EVENTS)
        val events = mergeDiagnosticHistory((0 until rows.length()).map { index ->
            val row = rows.get(index) as? JSONObject ?: error("Invalid diagnostic history event")
            require(row.keys().asSequence().toSet() == if (version == 1L) version1Fields else version2Fields)
            val sessionText = string(row, "session")
            val session = UUID.fromString(sessionText)
            require(session.toString() == sessionText)
            StoredDiagnosticEvent(
                DiagnosticHistoryIdentity(session, integer(row, "sequence")),
                integer(row, "timestamp"),
                DiagnosticLevel.valueOf(string(row, "level")),
                DiagnosticComponent.valueOf(string(row, "component")),
                DiagnosticProtocol.valueOf(string(row, "protocol")),
                DiagnosticStage.valueOf(string(row, "stage")),
                DiagnosticOutcome.valueOf(string(row, "outcome")),
                DiagnosticAuth.valueOf(string(row, "auth")),
                optionalInt(row, "port", 1..65535),
                optionalLong(row, "elapsed"),
                if (row.isNull("error")) null else DiagnosticError.valueOf(string(row, "error")),
                optionalInt(row, "http", 100..599),
                optionalLong(row, "operation"),
                optionalObject(row, "network")?.let(DiagnosticMetricJson::readNetwork),
                optionalObject(row, "llmMetrics")?.let(DiagnosticMetricJson::readLlm),
                optionalObject(row, "memorySample")?.let(DiagnosticMetricJson::readMemory)
            )
        })
        return DiagnosticHistorySnapshot(integer(root, "observedAt"), events)
    }

    private fun optionalObject(row: JSONObject, field: String): JSONObject? =
        if (!row.has(field) || row.isNull(field)) null else row.get(field) as? JSONObject
            ?: error("Invalid diagnostic metric object")

    private fun string(row: JSONObject, field: String): String =
        row.get(field) as? String ?: error("Invalid diagnostic history string")

    private fun integer(row: JSONObject, field: String): Long = when (val value = row.get(field)) {
        is Int -> value.toLong()
        is Long -> value
        else -> error("Invalid diagnostic history integer")
    }

    private fun optionalLong(row: JSONObject, field: String): Long? =
        if (row.isNull(field)) null else integer(row, field)

    private fun optionalInt(row: JSONObject, field: String, range: IntRange): Int? =
        optionalLong(row, field)?.let {
            require(it >= range.first.toLong() && it <= range.last.toLong())
            it.toInt()
        }
}

internal fun restoreDiagnosticHistorySnapshot(store: DiagnosticHistoryStore): DiagnosticHistorySnapshot {
    val bytes = store.read() ?: return DiagnosticHistorySnapshot(0L, emptyList())
    return try { DiagnosticHistoryCodec.decodeSnapshot(bytes) } finally { bytes.fill(0) }
}

internal fun restoreDiagnosticHistory(store: DiagnosticHistoryStore): List<StoredDiagnosticEvent> =
    restoreDiagnosticHistorySnapshot(store).events
