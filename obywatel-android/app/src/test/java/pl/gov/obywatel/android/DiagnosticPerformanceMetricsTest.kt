// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticPerformanceMetricsTest {
    @Test fun rateUsesMeasuredDurationAndAvoidsDivisionByZero() {
        assertEquals(20.0, DiagnosticLlmMetrics(10, 500, 100).observedTokensPerSecond()!!, 0.0001)
        assertNull(DiagnosticLlmMetrics(1, 0, 0).observedTokensPerSecond())
        assertNull(DiagnosticLlmMetrics(0, 0, null).firstTokenMillis)
        assertTrue(runCatching { DiagnosticLlmMetrics(0, 10, 1) }.isFailure)
        assertTrue(runCatching { DiagnosticLlmMetrics(1, 10, 11) }.isFailure)
    }

    @Test fun memorySampleRejectsImpossibleMeasurements() {
        assertTrue(runCatching { DiagnosticMemorySample(11, 10, 0, 0) }.isFailure)
        assertTrue(runCatching { DiagnosticMemorySample(0, 10, -1, 0) }.isFailure)
        assertTrue(runCatching { DiagnosticMemorySample(0, 10, 0, -1) }.isFailure)
    }

    @Test fun samplesAreOnlyAttachedToSuccessfulMatchingStage() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val llm = DiagnosticLlmMetrics(10, 500, 100)
        val memory = DiagnosticMemorySample(1024, 4096, 2048, 8)
        log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.AI, DiagnosticProtocol.LOCAL,
            DiagnosticStage.LLM_TOKEN_GENERATION, DiagnosticOutcome.OK, llmMetrics = llm, memorySample = memory)
        log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.APP, DiagnosticProtocol.LOCAL,
            DiagnosticStage.APP_MEMORY_SAMPLE, DiagnosticOutcome.OK, llmMetrics = llm, memorySample = memory)
        log.record(DiagnosticLevel.ERROR, DiagnosticComponent.APP, DiagnosticProtocol.LOCAL,
            DiagnosticStage.APP_MEMORY_SAMPLE, DiagnosticOutcome.ERROR, memorySample = memory)
        val events = log.state.value.notificationEvents
        assertEquals(llm, events[0].llmMetrics)
        assertNull(events[0].memorySample)
        assertEquals(memory, events[1].memorySample)
        assertNull(events[1].llmMetrics)
        assertNull(events[2].memorySample)
        assertTrue(log.report().contains("outputTokens=10 generationWallMs=500 firstNativeTokenMs=100"))
        assertTrue(log.report().contains("managedUsedBytes=1024"))
    }
}
