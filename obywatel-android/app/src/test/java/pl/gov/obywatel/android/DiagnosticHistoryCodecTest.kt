// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.util.UUID
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DiagnosticHistoryCodecTest {
    private val sessionA = UUID.fromString("12345678-0000-4000-8000-000000000001")
    private val sessionB = UUID.fromString("12345678-0000-4000-8000-000000000002")

    private fun event(session: UUID = sessionA, sequence: Long = 1) = StoredDiagnosticEvent(
        DiagnosticHistoryIdentity(session, sequence), 1700000000000L,
        DiagnosticLevel.ERROR, DiagnosticComponent.MAIL, DiagnosticProtocol.IMAP_TLS,
        DiagnosticStage.CONNECT_AND_AUTH, DiagnosticOutcome.ERROR, DiagnosticAuth.AUTO,
        993, 12, DiagnosticError.AUTHENTICATION, null, 5
    )

    @Test fun roundTripDeduplicatesOnlyIdenticalSessionSequence() {
        val a = event()
        val b = event(sessionB)
        assertEquals(listOf(a, b), DiagnosticHistoryCodec.decode(DiagnosticHistoryCodec.encode(listOf(a, b, a))))
        assertNotEquals(a.operationIdentity, b.operationIdentity)
    }

    @Test fun conflictingIdentityIsRejected() {
        val a = event()
        assertTrue(runCatching { mergeDiagnosticHistory(listOf(a), listOf(a.copy(elapsedMillis = 13))) }.isFailure)
    }

    @Test fun rejectsUnknownVersionUnexpectedFieldsAndWrongTypes() {
        val root = JSONObject(String(DiagnosticHistoryCodec.encode(listOf(event())), Charsets.UTF_8))
        root.put("version", 9)
        assertTrue(runCatching { DiagnosticHistoryCodec.decode(root.toString().toByteArray()) }.isFailure)
        root.put("version", 2)
        val row = root.getJSONArray("events").getJSONObject(0)
        row.put("sequence", "1")
        assertTrue(runCatching { DiagnosticHistoryCodec.decode(root.toString().toByteArray()) }.isFailure)
        row.put("sequence", 1)
        row.put("rawMessage", "synthetic rejected field")
        assertTrue(runCatching { DiagnosticHistoryCodec.decode(root.toString().toByteArray()) }.isFailure)
    }

    @Test fun invalidPortAndNonpositiveIdentifiersCannotBeConstructed() {
        val a = event()
        assertTrue(runCatching { a.copy(port = 65536) }.isFailure)
        assertTrue(runCatching { a.copy(operationId = 0) }.isFailure)
        assertTrue(runCatching { a.copy(identity = a.identity.copy(sequence = 0)) }.isFailure)
    }

    @Test fun rejectsMalformedUtf8AndTrailingInput() {
        assertTrue(runCatching { DiagnosticHistoryCodec.decode(byteArrayOf(0xc3.toByte(), 0x28)) }.isFailure)
        val valid = DiagnosticHistoryCodec.encode(emptyList())
        assertTrue(runCatching { DiagnosticHistoryCodec.decode(valid + "x".toByteArray()) }.isFailure)
        assertEquals(emptyList<StoredDiagnosticEvent>(), DiagnosticHistoryCodec.decode(valid))
    }

    @Test fun legacyVersionOneDecodesWithoutInventingMetrics() {
        val root = JSONObject(String(DiagnosticHistoryCodec.encode(listOf(event())), Charsets.UTF_8))
        root.put("version", 1)
        val row = root.getJSONArray("events").getJSONObject(0)
        listOf("network", "llmMetrics", "memorySample").forEach { row.remove(it) }
        assertEquals(listOf(event()), DiagnosticHistoryCodec.decode(root.toString().toByteArray()))
    }

    @Test fun versionTwoRoundTripPreservesAllTypedMetrics() {
        val network = event().copy(component = DiagnosticComponent.APP, protocol = DiagnosticProtocol.LOCAL,
            stage = DiagnosticStage.NETWORK_OBSERVATION, outcome = DiagnosticOutcome.OK,
            network = DiagnosticNetworkSnapshot(DiagnosticNetworkAvailability.VALIDATED,
                setOf(DiagnosticNetworkTransport.WIFI, DiagnosticNetworkTransport.VPN)))
        val llm = event(sequence = 2).copy(component = DiagnosticComponent.AI, protocol = DiagnosticProtocol.LOCAL,
            stage = DiagnosticStage.LLM_TOKEN_GENERATION, outcome = DiagnosticOutcome.OK,
            llmMetrics = DiagnosticLlmMetrics(8, 200, 30))
        val memory = event(sequence = 3).copy(component = DiagnosticComponent.APP, protocol = DiagnosticProtocol.LOCAL,
            stage = DiagnosticStage.APP_MEMORY_SAMPLE, outcome = DiagnosticOutcome.OK,
            memorySample = DiagnosticMemorySample(1024, 4096, 2048, 10))
        val noTokens = llm.copy(identity = llm.identity.copy(sequence = 4),
            llmMetrics = DiagnosticLlmMetrics(0, 200, null))
        val events = listOf(network, llm, memory, noTokens)
        assertEquals(events, DiagnosticHistoryCodec.decode(DiagnosticHistoryCodec.encode(events)))
    }

    @Test fun rejectsMissingFirstTokenObservationForPositiveTokenCount() {
        val metrics = DiagnosticMetricJson.llm(DiagnosticLlmMetrics(8, 200, 30))
        metrics.put("firstTokenMillis", JSONObject.NULL)
        assertTrue(runCatching { DiagnosticMetricJson.readLlm(metrics) }.isFailure)
    }

    @Test fun rejectsUnexpectedMetricFieldsAndCoercedNumbers() {
        val metrics = DiagnosticMetricJson.llm(DiagnosticLlmMetrics(8, 200, 30))
        metrics.put("outputTokens", "8")
        assertTrue(runCatching { DiagnosticMetricJson.readLlm(metrics) }.isFailure)
        metrics.put("outputTokens", 8).put("prompt", "synthetic")
        assertTrue(runCatching { DiagnosticMetricJson.readLlm(metrics) }.isFailure)
    }

    @Test fun eventCountIsBoundedBeforeEncoding() {
        val events = (1..DiagnosticHistoryCodec.MAX_EVENTS + 1).map { event(sequence = it.toLong()) }
        assertTrue(runCatching { DiagnosticHistoryCodec.encode(events) }.isFailure)
    }
}
