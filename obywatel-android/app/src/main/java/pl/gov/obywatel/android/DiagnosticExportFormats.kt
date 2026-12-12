// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject

internal enum class DiagnosticExportFormat(val extension: String, val mimeType: String) {
    TXT("txt", "text/plain"),
    JSON("json", "application/json"),
    CSV("csv", "text/csv")
}

internal enum class DiagnosticExportScope(val label: String) {
    VISIBLE("Wszystkie zdarzenia zgodne z filtrami"),
    ALL_DEBUG_ERROR("Wszystkie zachowane DEBUG i ERROR")
}

internal data class DiagnosticExportSnapshot(
    val scope: DiagnosticExportScope,
    val events: List<DiagnosticEvent>,
    val eventBufferEvictions: Long,
    val notificationBufferEvictions: Long
) {
    init {
        require(eventBufferEvictions >= 0 && notificationBufferEvictions >= 0)
        require(events.size <= 3000)
    }
}

private const val DIAGNOSTIC_EXPORT_VERSION = 2
private const val MAX_DIAGNOSTIC_EXPORT_BYTES = 8 * 1024 * 1024

/** Export only the existing typed, sanitized process-local diagnostic records. */
internal fun encodeDiagnosticExport(snapshot: DiagnosticExportSnapshot, format: DiagnosticExportFormat): ByteArray {
    val events = snapshot.events.sortedBy { it.sequence }
    val encoded = when (format) {
        DiagnosticExportFormat.TXT -> diagnosticExportText(snapshot, events)
        DiagnosticExportFormat.JSON -> diagnosticExportJson(snapshot, events)
        DiagnosticExportFormat.CSV -> diagnosticExportCsv(snapshot, events)
    }.toByteArray(Charsets.UTF_8)
    if (encoded.size > MAX_DIAGNOSTIC_EXPORT_BYTES) {
        encoded.fill(0)
        error("Diagnostic export exceeds size limit")
    }
    return encoded
}

private fun diagnosticExportText(snapshot: DiagnosticExportSnapshot, events: List<DiagnosticEvent>): String =
    buildString {
        appendLine("Diagnostic report v" + DIAGNOSTIC_EXPORT_VERSION)
        appendLine("Scope: " + snapshot.scope.name)
        appendLine("Events: " + events.size)
        appendLine("Event buffer evictions: " + snapshot.eventBufferEvictions)
        appendLine("Notification buffer evictions: " + snapshot.notificationBufferEvictions)
        appendLine("Timestamps: UTC; bounded process-local history")
        appendLine()
        events.forEach { appendLine(it.reportLine()) }
    }

private fun diagnosticExportJson(snapshot: DiagnosticExportSnapshot, events: List<DiagnosticEvent>): String {
    val rows = JSONArray()
    events.forEach { event ->
        rows.put(JSONObject().apply {
            put("sequence", event.sequence)
            put("timestampMillis", event.timestampMillis)
            put("timestampUtc", Instant.ofEpochMilli(event.timestampMillis).toString())
            put("level", event.level.name)
            put("component", event.component.name)
            put("protocol", event.protocol.name)
            put("stage", event.stage.name)
            put("outcome", event.outcome.name)
            put("auth", event.auth.name)
            put("port", event.port ?: JSONObject.NULL)
            put("elapsedMillis", event.elapsedMillis ?: JSONObject.NULL)
            put("error", event.error?.name ?: JSONObject.NULL)
            put("httpStatus", event.httpStatus ?: JSONObject.NULL)
            put("operationId", event.operationId ?: JSONObject.NULL)
            put("network", event.network?.let(DiagnosticMetricJson::network) ?: JSONObject.NULL)
            put("llmMetrics", event.llmMetrics?.let(DiagnosticMetricJson::llm) ?: JSONObject.NULL)
            put("memorySample", event.memorySample?.let(DiagnosticMetricJson::memory) ?: JSONObject.NULL)
            put("reportLine", event.reportLine())
        })
    }
    return JSONObject().apply {
        put("version", DIAGNOSTIC_EXPORT_VERSION)
        put("scope", snapshot.scope.name)
        put("eventCount", events.size)
        put("eventBufferEvictions", snapshot.eventBufferEvictions)
        put("notificationBufferEvictions", snapshot.notificationBufferEvictions)
        put("events", rows)
    }.toString()
}

/** Quote every cell, double embedded quotes, and neutralize spreadsheet formulas. */
internal fun diagnosticCsvCell(value: String): String {
    val trimmed = value.trimStart { it.isWhitespace() || it == '\uFEFF' }
    val formula = trimmed.firstOrNull() in listOf('=', '+', '-', '@') ||
        value.firstOrNull() in listOf('\t', '\r', '\n')
    val safe = if (formula) "'" + value else value
    return "\"" + safe.replace("\"", "\"\"") + "\""
}

private fun diagnosticExportCsv(snapshot: DiagnosticExportSnapshot, events: List<DiagnosticEvent>): String =
    buildString {
        fun row(values: List<String>) {
            append(values.joinToString(",") { diagnosticCsvCell(it) })
            append("\r\n")
        }
        row(listOf("version", "scope", "event_buffer_evictions", "notification_buffer_evictions",
            "sequence", "timestamp_millis", "timestamp_utc", "level", "component", "protocol",
            "stage", "outcome", "auth", "port", "elapsed_millis", "error", "http_status",
            "operation_id", "network_availability", "network_transports", "output_tokens",
            "generation_wall_ms", "first_native_token_ms", "managed_used_bytes", "managed_limit_bytes",
            "native_allocated_bytes", "process_pss_kib", "report_line"))
        events.forEach { event ->
            row(listOf(DIAGNOSTIC_EXPORT_VERSION.toString(), snapshot.scope.name,
                snapshot.eventBufferEvictions.toString(), snapshot.notificationBufferEvictions.toString(),
                event.sequence.toString(), event.timestampMillis.toString(),
                Instant.ofEpochMilli(event.timestampMillis).toString(), event.level.name,
                event.component.name, event.protocol.name, event.stage.name, event.outcome.name,
                event.auth.name, event.port?.toString().orEmpty(), event.elapsedMillis?.toString().orEmpty(),
                event.error?.name.orEmpty(), event.httpStatus?.toString().orEmpty(),
                event.operationId?.toString().orEmpty(), event.network?.availability?.name.orEmpty(),
                event.network?.transports?.map { it.name }?.sorted()?.joinToString(",").orEmpty(),
                event.llmMetrics?.outputTokens?.toString().orEmpty(), event.llmMetrics?.generationMillis?.toString().orEmpty(),
                event.llmMetrics?.firstTokenMillis?.toString().orEmpty(), event.memorySample?.managedUsedBytes?.toString().orEmpty(),
                event.memorySample?.managedLimitBytes?.toString().orEmpty(), event.memorySample?.nativeAllocatedBytes?.toString().orEmpty(),
                event.memorySample?.processPssKiB?.toString().orEmpty(), event.reportLine()))
        }
    }
