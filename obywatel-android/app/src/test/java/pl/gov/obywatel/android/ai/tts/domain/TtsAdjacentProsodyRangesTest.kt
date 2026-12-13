// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.tts.domain

import org.junit.Assert.*
import org.junit.Test

class TtsAdjacentProsodyRangesTest {
    @Test fun consecutivePunctuationDoesNotRequireWhitespace() {
        val text = "A!B?"
        val normalized = TtsTextNormalizationResult(text, text.length,
            listOf(TtsTextSourceMapping(0, text.length, 0, text.length, true)),
            TtsProsodyPlan.empty(text.length, text.length))
        val segments = TtsProsodyAnalyzer.analyze(normalized).segments
        assertEquals(listOf("A!", "B?"), segments.map { it.text })
        assertEquals(segments.first().outputEndUtf16, segments.last().outputStartUtf16)
    }

    @Test fun terminalPunctuationClustersStayWithTheClause() {
        val text = "Czy to działa?! Następne zdanie!! Naprawdę??"
        val plan = TtsPolishTextNormalizer.normalize(text).prosodyPlan
        assertEquals(listOf("Czy to działa?!", "Następne zdanie!!", "Naprawdę??"), plan.segments.map { it.text })
        assertEquals(listOf(420, 340, 420), plan.segments.map { it.pauseAfterMs })
        assertEquals(TtsProsodyStyle.QUESTION_RISING, plan.segments.first().style)
        assertEquals(TtsProsodyStyle.NEUTRAL, plan.segments.last().style)
        plan.segments.forEach { segment ->
            assertEquals(segment.text, text.substring(segment.sourceStartUtf16, segment.sourceEndUtf16))
        }
    }

    @Test fun overlappingRangesStillFail() {
        val first = TtsProsodySegment(0, "AB", 0, 2, 0, 2, TtsSpeechRate.NORMAL,
            TtsPitchRange.MID, TtsProsodyStyle.NEUTRAL, 0, emptyList())
        val second = first.copy(index = 1, outputStartUtf16 = 1, outputEndUtf16 = 3)
        assertTrue(runCatching { TtsProsodyPlan(4, 4, listOf(first, second)) }.isFailure)
        assertEquals(2, TtsProsodyPlan(4, 4, listOf(first, second.copy(
            outputStartUtf16 = 2, outputEndUtf16 = 4))).segments.size)
    }
}
