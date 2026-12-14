// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.tts.domain

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import pl.gov.obywatel.android.DiagnosticComponent
import pl.gov.obywatel.android.DiagnosticProtocol
import pl.gov.obywatel.android.DiagnosticStage
import pl.gov.obywatel.android.observeCommunication

/** Renders a new private preview. The caller owns the returned file and its cleanup. */
internal suspend fun TtsEngine.renderWavePreview(
    text: String,
    options: TtsOptions,
    cacheDirectory: File,
    maxPcmBytes: Int = 128 * 1024 * 1024
): File {
    require(maxPcmBytes in 1..Int.MAX_VALUE - 36)
    var pending: File? = null
    try {
        return withContext(Dispatchers.IO) {
            val segments = observeCommunication(DiagnosticComponent.TTS, DiagnosticProtocol.LOCAL, DiagnosticStage.TTS_SEGMENT) {
                TtsTextSegmenter.segmentSequence(text).iterator().also {
                    require(it.hasNext()) { "Dokument nie zawiera tekstu do odczytu." }
                }
            }
            currentCoroutineContext().ensureActive()
            val file = File.createTempFile("tts-", ".wav", cacheDirectory)
            pending = file
            RandomAccessFile(file, "rw").use { out ->
                out.seek(44)
                var bytes = 0
                var sampleRate = 0
                var channels = 0
                observeCommunication(DiagnosticComponent.TTS, DiagnosticProtocol.LOCAL, DiagnosticStage.TTS_SYNTHESIZE) {
                while (segments.hasNext()) {
                    currentCoroutineContext().ensureActive()
                    val segment = segments.next()
                    var previous: Long? = null
                    synthesize(segment.text, options).collect { chunk ->
                        currentCoroutineContext().ensureActive()
                        val last = previous
                        if (last != null) require(chunk.sequence > last && chunk.sequence - last == 1L)
                        if (bytes == 0) {
                            sampleRate = chunk.sampleRateHz
                            channels = chunk.channelCount
                        } else {
                            require(chunk.sampleRateHz == sampleRate && chunk.channelCount == channels)
                        }
                        require(chunk.pcmS16Le.size <= maxPcmBytes - bytes)
                        out.write(chunk.pcmS16Le)
                        bytes += chunk.pcmS16Le.size
                        previous = chunk.sequence
                    }
                    require(previous != null) { "Silnik nie zwrócił próbek audio dla fragmentu dokumentu." }
                }
                }
                observeCommunication(DiagnosticComponent.TTS, DiagnosticProtocol.LOCAL, DiagnosticStage.TTS_WAVE_WRITE) {
                currentCoroutineContext().ensureActive()
                val frameBytes = channels * TtsPcmChunk.BYTES_PER_SAMPLE
                val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                    put("RIFF".toByteArray(Charsets.US_ASCII))
                    putInt(36 + bytes)
                    put("WAVEfmt ".toByteArray(Charsets.US_ASCII))
                    putInt(16)
                    putShort(1)
                    putShort(channels.toShort())
                    putInt(sampleRate)
                    putInt(sampleRate * frameBytes)
                    putShort(frameBytes.toShort())
                    putShort(16)
                    put("data".toByteArray(Charsets.US_ASCII))
                    putInt(bytes)
                }
                out.seek(0)
                out.write(header.array())
                }
            }
            file
        }.also { pending = null }
    } finally {
        pending?.let { Files.deleteIfExists(it.toPath()) }
    }
}
