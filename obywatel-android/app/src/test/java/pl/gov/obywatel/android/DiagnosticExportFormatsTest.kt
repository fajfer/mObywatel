// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DiagnosticExportFormatsTest {
    private val first = DiagnosticEvent(
        1, 0, DiagnosticLevel.DEBUG, DiagnosticComponent.APP, DiagnosticProtocol.LOCAL,
        DiagnosticStage.APPLICATION, DiagnosticOutcome.OK, DiagnosticAuth.NONE,
        null, null, null
    )
    private val second = first.copy(
        sequence = 2, timestampMillis = 1000, level = DiagnosticLevel.ERROR,
        outcome = DiagnosticOutcome.ERROR, error = DiagnosticError.TIMEOUT,
        port = 443, elapsedMillis = 123, operationId = 5
    )
    private val snapshot = DiagnosticExportSnapshot(DiagnosticExportScope.VISIBLE, listOf(second, first), 3, 4)

    private fun export(format: DiagnosticExportFormat): String =
        String(encodeDiagnosticExport(snapshot, format), Charsets.UTF_8)

    @Test fun textContainsEverySelectedEventInCanonicalOrder() {
        val lines = export(DiagnosticExportFormat.TXT).lines()
        assertTrue(lines.contains("Scope: VISIBLE"))
        assertTrue(lines.contains("Event buffer evictions: 3"))
        assertTrue(lines.contains("Notification buffer evictions: 4"))
        assertTrue(lines.indexOf(first.reportLine()) in 0 until lines.indexOf(second.reportLine()))
        assertTrue(lines.contains(second.reportLine()))
    }

    @Test fun jsonRoundTripPreservesTypedFieldsNullsAndCanonicalReport() {
        val root = JSONObject(export(DiagnosticExportFormat.JSON))
        val decoded = JSONObject(root.toString())
        assertEquals(2, decoded.getInt("version"))
        assertEquals("VISIBLE", decoded.getString("scope"))
        assertEquals(2, decoded.getInt("eventCount"))
        assertEquals(3L, decoded.getLong("eventBufferEvictions"))
        assertEquals(4L, decoded.getLong("notificationBufferEvictions"))
        val rows = decoded.getJSONArray("events")
        assertEquals(2, rows.length())
        val a = rows.getJSONObject(0)
        val b = rows.getJSONObject(1)
        assertEquals(1L, a.getLong("sequence"))
        assertTrue(a.isNull("port"))
        assertTrue(a.isNull("operationId"))
        assertEquals("1970-01-01T00:00:00Z", a.getString("timestampUtc"))
        assertEquals(2L, b.getLong("sequence"))
        assertEquals(443, b.getInt("port"))
        assertEquals(123L, b.getLong("elapsedMillis"))
        assertEquals(5L, b.getLong("operationId"))
        assertEquals("TIMEOUT", b.getString("error"))
        assertEquals(second.reportLine(), b.getString("reportLine"))
    }

    @Test fun newMetricsHaveTypedJsonAndSeparateCsvColumns() {
        val record = first.copy(component = DiagnosticComponent.AI, stage = DiagnosticStage.LLM_TOKEN_GENERATION,
            llmMetrics = DiagnosticLlmMetrics(8, 200, 30))
        val data = snapshot.copy(events = listOf(record))
        val json = JSONObject(String(encodeDiagnosticExport(data, DiagnosticExportFormat.JSON), Charsets.UTF_8))
        val metrics = json.getJSONArray("events").getJSONObject(0).getJSONObject("llmMetrics")
        assertEquals(8, metrics.getInt("outputTokens"))
        assertEquals(30, metrics.getInt("firstTokenMillis"))
        val csv = String(encodeDiagnosticExport(data, DiagnosticExportFormat.CSV), Charsets.UTF_8)
        assertTrue(csv.contains("\"first_native_token_ms\""))
        assertTrue(csv.contains("\"8\",\"200\",\"30\""))
    }

    @Test fun csvQuotesAndNeutralizesSpreadsheetFormulas() {
        assertEquals("\"a,b\"", diagnosticCsvCell("a,b"))
        assertEquals("\"a\"\"b\"", diagnosticCsvCell("a\"b"))
        assertEquals("\"'=1+1\"", diagnosticCsvCell("=1+1"))
        assertEquals("\"'  +1\"", diagnosticCsvCell("  +1"))
        assertEquals("\"'\t@value\"", diagnosticCsvCell("\t@value"))
        assertEquals("\"ordinary\"", diagnosticCsvCell("ordinary"))
    }

    @Test fun csvIncludesHeaderAndBothRecordsWithoutLosingReportLines() {
        val rows = export(DiagnosticExportFormat.CSV).split("\r\n").filter { it.isNotEmpty() }
        assertEquals(3, rows.size)
        assertTrue(rows[0].contains("\"timestamp_utc\""))
        assertTrue(rows[1].contains(diagnosticCsvCell(first.reportLine())))
        assertTrue(rows[2].contains(diagnosticCsvCell(second.reportLine())))
    }
}
