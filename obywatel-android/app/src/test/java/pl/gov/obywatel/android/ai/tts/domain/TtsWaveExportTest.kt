// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.tts.domain

import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TtsWaveExportTest {
    @get:Rule val folder = TemporaryFolder()

    private val first = TtsPcmChunk(7, 16_000, 2, byteArrayOf(1, 2, 3, 4))
    private fun render(chunks: Flow<TtsPcmChunk>, budget: Int = 8): File = runBlocking {
        renderDocument("Próba", budget) { chunks }
    }

    private suspend fun renderDocument(
        text: String, budget: Int, cacheDirectory: File = folder.root,
        audio: (String) -> Flow<TtsPcmChunk>
    ): File {
        val engine = object : TtsEngine {
            override val engineId = "synthetic"
            override suspend fun load(voice: TtsVoiceDescriptor): TtsLoadResult = error("unused")
            override fun synthesize(text: String, options: TtsOptions) = audio(text)
            override suspend fun release() = Unit
        }
        return engine.renderWavePreview(text, TtsOptions(), cacheDirectory, budget)
    }

    @Test fun exactBudgetProducesAnInterleavedLittleEndianStereoWave() {
        val second = first.copy(sequence = 8, pcmS16Le = byteArrayOf(5, 6, 7, 8))
        val expected = "524946462c00000057415645666d74201000000001000200" +
            "803e000000fa00000400100064617461080000000102030405060708"
        assertArrayEquals(expected.chunked(2).map { it.toInt(16).toByte() }.toByteArray(),
            render(flowOf(first, second)).readBytes())
    }

    @Test fun joinsOrderedSegmentsIntoOneWaveAndRestartsSequencePerRequest() = runBlocking {
        val paragraph = "ą".repeat(TtsTextSegmenter.DEFAULT_MAX_CODE_POINTS)
        val requests = mutableListOf<String>()
        val file = renderDocument(paragraph + "\n🧪 koniec", 8) { segment ->
            requests += segment
            flowOf(first.copy(pcmS16Le = ByteArray(4) { requests.size.toByte() }))
        }
        assertEquals(listOf(paragraph, "🧪 koniec"), requests)
        assertEquals(52L, file.length())
        assertArrayEquals(byteArrayOf(1, 1, 1, 1, 2, 2, 2, 2), file.readBytes().drop(44).toByteArray())
    }

    @Test fun rejectsIncompleteOrIncompatibleSecondSegmentAndRemovesThePreview() {
        val paragraph = "a".repeat(TtsTextSegmenter.DEFAULT_MAX_CODE_POINTS)
        for (invalid in listOf(flowOf<TtsPcmChunk>(), flowOf(first.copy(sampleRateHz = 8_000)),
            flowOf(first, first.copy(sequence = 9)))) {
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    renderDocument(paragraph + " koniec", 16) { if (it == paragraph) flowOf(first) else invalid }
                }
            }
            assertEquals(0, folder.root.listFiles()!!.size)
        }
    }

    @Test fun byteBudgetAppliesAcrossSegmentsAndStopsBeforeThirdSegment() {
        val paragraph = "a".repeat(TtsTextSegmenter.DEFAULT_MAX_CODE_POINTS)
        val second = "b".repeat(TtsTextSegmenter.DEFAULT_MAX_CODE_POINTS)
        val requests = mutableListOf<String>()
        val existing = folder.newFile("existing.wav").apply { writeText("fixture") }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                renderDocument("$paragraph $second koniec", 7) { segment ->
                    requests += segment
                    flowOf(first)
                }
            }
        }
        assertEquals(listOf(paragraph, second), requests)
        assertEquals(listOf(existing), folder.root.listFiles()!!.toList())
        assertEquals("fixture", existing.readText())
    }

    @Test fun cancellationDuringSecondSegmentStopsSynthesisAndRemovesPartialFile() {
        val paragraph = "a".repeat(TtsTextSegmenter.DEFAULT_MAX_CODE_POINTS)
        val second = "b".repeat(TtsTextSegmenter.DEFAULT_MAX_CODE_POINTS)
        val requests = mutableListOf<String>()
        assertThrows(CancellationException::class.java) {
            runBlocking {
                renderDocument("$paragraph $second koniec", 16) { segment ->
                    requests += segment
                    if (segment == second) flow {
                        emit(first)
                        throw CancellationException("fixture")
                    } else flowOf(first)
                }
            }
        }
        assertEquals(listOf(paragraph, second), requests)
        assertEquals(0, folder.root.listFiles()!!.size)
    }

    @Test fun emptyOrWhitespaceOnlyDocumentDoesNotSynthesizeOrLeavePreview() {
        val existing = folder.newFile("existing.wav").apply { writeText("fixture") }
        val requests = mutableListOf<String>()
        for (text in listOf("", " \t\r\n\u00A0\u2003 ")) {
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    renderDocument(text, 8) { segment ->
                        requests += segment
                        flowOf(first)
                    }
                }
            }
            assertEquals(emptyList<String>(), requests)
            assertEquals(listOf(existing), folder.root.listFiles()!!.toList())
            assertEquals("fixture", existing.readText())
        }
    }

    @Test fun malformedTrailingUtf16IsRejectedBeforeAnySynthesis() {
        val requests = mutableListOf<String>()
        val prefix = "a".repeat(TtsTextSegmenter.DEFAULT_MAX_CODE_POINTS)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                renderDocument(prefix + " \uD83D", 8) { segment ->
                    requests += segment
                    flowOf(first)
                }
            }
        }
        assertEquals(emptyList<String>(), requests)
        assertEquals(0, folder.root.listFiles()!!.size)
    }

    @Test fun invalidStreamsLeaveNoPartialPreviewAndPreserveExistingFiles() {
        val existing = folder.newFile("existing.wav").apply { writeText("fixture") }
        for (invalid in listOf(first.copy(sequence = 7), first.copy(sequence = 9),
            first.copy(sequence = 8, sampleRateHz = 8_000), first.copy(sequence = 8, channelCount = 1))) {
            assertThrows(IllegalArgumentException::class.java) { render(flowOf(first, invalid)) }
        }
        assertThrows(IllegalArgumentException::class.java) { render(flowOf(first), budget = 3) }
        assertThrows(IllegalArgumentException::class.java) { render(flowOf()) }
        assertThrows(CancellationException::class.java) {
            render(flow { emit(first); throw CancellationException("fixture") })
        }
        assertEquals(listOf(existing), folder.root.listFiles()!!.toList())
        assertEquals("fixture", existing.readText())
    }

    @Test fun invalidInputIsRejectedBeforeOpeningAnyTemporaryFile() {
        val nonDirectory = folder.newFile("not-a-directory").apply { writeText("fixture") }
        val requests = mutableListOf<String>()
        for (text in listOf("", " \t\r\n", "Tekst \uD83D")) {
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    renderDocument(text, 8, cacheDirectory = nonDirectory) { segment ->
                        requests += segment
                        flowOf(first)
                    }
                }
            }
        }
        assertEquals(emptyList<String>(), requests)
        assertEquals(listOf(nonDirectory), folder.root.listFiles()!!.toList())
        assertEquals("fixture", nonDirectory.readText())
    }
}
