// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.tts.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class TtsTextSegmenterTest {
    @Test
    fun emptyAndWhitespaceOnlySourcesProduceNoSegments() {
        assertTrue(TtsTextSegmenter.segment("").isEmpty())
        assertTrue(TtsTextSegmenter.segment(" \t\n\u00A0 ").isEmpty())
    }

    @Test
    fun splitsOnWordBoundariesAndPreservesExactSourceRanges() {
        val source = "Zażółć gęślą jaźń"
        val segments = TtsTextSegmenter.segment(source, maxCodePoints = 8)

        assertEquals(listOf("Zażółć", "gęślą", "jaźń"), segments.map { it.text })
        segments.forEachIndexed { index, segment ->
            assertEquals(index, segment.index)
            assertEquals(
                segment.text,
                source.substring(segment.sourceStartUtf16, segment.sourceEndUtf16)
            )
        }
        assertTrue(segments.zipWithNext().all { (left, right) ->
            left.sourceEndUtf16 <= right.sourceStartUtf16
        })
    }

    @Test
    fun splitsLongUnbrokenTokensWithoutExceedingCodePointLimit() {
        val segments = TtsTextSegmenter.segment("abcdefghij", maxCodePoints = 3)

        assertEquals(listOf("abc", "def", "ghi", "j"), segments.map { it.text })
        assertTrue(segments.all { it.text.codePointCount(0, it.text.length) <= 3 })
    }

    @Test
    fun neverSplitsSurrogatePairsAndUsesUtf16OffsetsForSourceMapping() {
        val source = "ab🦊cd"
        val segments = TtsTextSegmenter.segment(source, maxCodePoints = 3)

        assertEquals(listOf("ab🦊", "cd"), segments.map { it.text })
        assertEquals(4, segments.first().sourceEndUtf16)
        assertEquals("ab🦊", source.substring(
            segments.first().sourceStartUtf16,
            segments.first().sourceEndUtf16
        ))
    }

    @Test
    fun recognizesNonBreakingSpaceAsASeparator() {
        val source = "Ala\u00A0ma kota"
        val segments = TtsTextSegmenter.segment(source, maxCodePoints = 3)

        assertEquals(listOf("Ala", "ma", "kot", "a"), segments.map { it.text })
    }

    @Test
    fun omitsOnlyBoundaryWhitespaceAndPreservesOriginalUtf16Ranges() {
        val source = "Ala  ma\u00A0\u00A0🦊 \t"
        val expected = mapOf(
            4 to listOf("Ala", "ma", "🦊"),
            5 to listOf("Ala", "ma\u00A0\u00A0🦊"),
            Int.MAX_VALUE to listOf("Ala  ma\u00A0\u00A0🦊")
        )
        expected.forEach { (limit, texts) ->
            val segments = TtsTextSegmenter.segment(source, limit)
            assertEquals(texts, segments.map { it.text })
            assertTrue(segments.all { segment ->
                segment.text == source.substring(segment.sourceStartUtf16, segment.sourceEndUtf16) &&
                    segment.text.codePointCount(0, segment.text.length) <= limit
            })
            assertTrue(segments.zipWithNext().all { (left, right) -> left.sourceEndUtf16 <= right.sourceStartUtf16 })
        }
    }

    @Test
    fun incrementalSegmentsPreserveRangesAndCanBeReadIndependently() {
        val source = "  Ala 🦊 ma\u00A0kota  "
        val sequence = TtsTextSegmenter.segmentSequence(source, 4)
        val first = sequence.iterator()
        assertEquals(TtsTextSegment(0, "Ala", 2, 5), first.next())
        assertEquals(TtsTextSegment(1, "🦊", 6, 8), first.next())
        assertEquals(listOf("Ala", "🦊", "ma", "kota"), sequence.map { it.text }.toList())
        assertEquals(TtsTextSegment(2, "ma", 9, 11), first.next())
        assertEquals(TtsTextSegment(3, "kota", 12, 16), first.next())
        assertTrue(!first.hasNext())
        assertThrows(IllegalArgumentException::class.java) {
            TtsTextSegmenter.segmentSequence("valid prefix\uD83D", 4)
        }
    }

    @Test
    fun rejectsInvalidMaximumAndMalformedUtf16() {
        assertThrows(IllegalArgumentException::class.java) {
            TtsTextSegmenter.segment("tekst", maxCodePoints = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TtsTextSegmenter.segment("niepoprawny\uD83D")
        }
        assertThrows(IllegalArgumentException::class.java) {
            TtsTextSegmenter.segment("\uDC00")
        }
    }
}
