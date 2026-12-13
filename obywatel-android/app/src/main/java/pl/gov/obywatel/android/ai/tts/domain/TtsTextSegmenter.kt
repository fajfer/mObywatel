// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.tts.domain

/** A speech-ready slice mapped to a half-open UTF-16 range in the original source text. */
data class TtsTextSegment(
    val index: Int,
    val text: String,
    val sourceStartUtf16: Int,
    val sourceEndUtf16: Int
) {
    init {
        require(index >= 0)
        require(text.isNotBlank())
        require(sourceStartUtf16 >= 0)
        require(sourceEndUtf16 > sourceStartUtf16)
        require(sourceEndUtf16 - sourceStartUtf16 == text.length) {
            "Zakres źródłowy musi odpowiadać długości tekstu segmentu w jednostkach UTF-16."
        }
    }

}

/**
 * Splits text without rewriting words, punctuation, numbers or Polish diacritics.
 *
 * Whitespace between segments is intentionally omitted from speech input; every
 * segment retains its exact half-open source range so a reader can map playback
 * back to the original page/paragraph text. The configured limit is measured in
 * Unicode code points, not UTF-16 code units. A single unbroken token longer than
 * the limit is split at a code-point boundary.
 */
object TtsTextSegmenter {
    const val DEFAULT_MAX_CODE_POINTS = 420

    fun segment(
        source: String,
        maxCodePoints: Int = DEFAULT_MAX_CODE_POINTS
    ): List<TtsTextSegment> = segmentSequence(source, maxCodePoints).toList()

    /** Validate the entire source before yielding any text, then retain only the current slice. */
    fun segmentSequence(
        source: String,
        maxCodePoints: Int = DEFAULT_MAX_CODE_POINTS
    ): Sequence<TtsTextSegment> {
        require(maxCodePoints > 0) { "Maksymalna długość segmentu musi być dodatnia." }
        validateUtf16(source)
        return sequence {
            var index = 0
            var cursor = 0
            while (cursor < source.length) {
                cursor = skipWhitespace(source, cursor)
                if (cursor >= source.length) break

                val start = cursor
                var end = advanceCodePoints(source, start, maxCodePoints)

                if (end < source.length && !isWhitespace(source.codePointAt(end))) {
                    val whitespaceBoundary = findPreviousWhitespace(source, start, end)
                    if (whitespaceBoundary >= 0) end = whitespaceBoundary
                }

                // Omit trailing separators without losing any non-whitespace source characters.
                while (end > start) {
                    val previous = source.offsetByCodePoints(end, -1)
                    if (!isWhitespace(source.codePointAt(previous))) break
                    end = previous
                }

                // start is non-whitespace and maxCodePoints is positive, so end must advance.
                check(end > start) { "Segmenter nie przesunął pozycji źródłowej." }
                yield(TtsTextSegment(
                    index = index++,
                    text = source.substring(start, end),
                    sourceStartUtf16 = start,
                    sourceEndUtf16 = end
                ))
                cursor = end
            }
        }
    }

    private fun advanceCodePoints(source: String, start: Int, count: Int): Int {
        var offset = start
        var remaining = count
        while (remaining > 0 && offset < source.length) {
            offset += Character.charCount(source.codePointAt(offset))
            remaining--
        }
        return offset
    }

    private fun findPreviousWhitespace(source: String, start: Int, end: Int): Int {
        var offset = end
        while (offset > start) {
            val previous = source.offsetByCodePoints(offset, -1)
            if (isWhitespace(source.codePointAt(previous))) return previous
            offset = previous
        }
        return -1
    }

    private fun skipWhitespace(source: String, start: Int): Int {
        var offset = start
        while (offset < source.length) {
            val codePoint = source.codePointAt(offset)
            if (!isWhitespace(codePoint)) break
            offset += Character.charCount(codePoint)
        }
        return offset
    }

    private fun isWhitespace(codePoint: Int): Boolean =
        Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint)

    private fun validateUtf16(source: String) {
        var index = 0
        while (index < source.length) {
            val character = source[index]
            when {
                Character.isHighSurrogate(character) -> {
                    require(index + 1 < source.length && Character.isLowSurrogate(source[index + 1])) {
                        "Tekst zawiera nieprawidłową parę surogatów UTF-16."
                    }
                    index += 2
                }
                Character.isLowSurrogate(character) ->
                    throw IllegalArgumentException("Tekst zawiera osamotniony surogat UTF-16.")
                else -> index++
            }
        }
    }
}
