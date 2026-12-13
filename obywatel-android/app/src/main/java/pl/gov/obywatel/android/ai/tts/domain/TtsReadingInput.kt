// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.tts.domain

internal const val READING_INPUT_LIMIT_UTF16 = 10_000

internal data class BoundedReadingInput(val text: String, val truncated: Boolean)

/** Bound preview work without splitting a valid supplementary code point. */
internal fun limitReadingInput(
    source: String,
    maxUtf16: Int = READING_INPUT_LIMIT_UTF16
): BoundedReadingInput {
    require(maxUtf16 > 0)
    if (source.length <= maxUtf16) return BoundedReadingInput(source, false)
    val end = if (Character.isHighSurrogate(source[maxUtf16 - 1]) &&
        Character.isLowSurrogate(source[maxUtf16])) maxUtf16 - 1 else maxUtf16
    return BoundedReadingInput(source.substring(0, end), true)
}
