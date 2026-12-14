// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.tts.domain

import java.util.Locale

/** Reading context changes pacing policy, not the semantic content of the source text. */
enum class TtsProsodyProfile {
    GENERAL,
    EDUCATIONAL,
    MEDICAL,
    LEGAL,
    CONVERSATIONAL
}

enum class TtsSpeechRate(val multiplier: Float) {
    SLOW(0.88f),
    NORMAL(1.0f),
    FAST(1.08f)
}

/** Pitch-range labels are model controls, not claims of a particular human emotion. */
enum class TtsPitchRange {
    FLAT,
    MID,
    WIDE
}

enum class TtsProsodyStyle {
    NEUTRAL,
    CALM,
    ENUNCIATED,
    QUESTION_RISING
}

data class TtsProsodyEmphasis(
    val startUtf16: Int,
    val endUtf16: Int
) {
    init {
        require(startUtf16 >= 0 && endUtf16 > startUtf16)
    }
}

/**
 * One clause-sized synthesis unit. Offsets are half-open UTF-16 ranges in the
 * normalized text and original source respectively. The text includes its
 * terminal punctuation, while inter-unit whitespace is deliberately omitted.
 */
data class TtsProsodySegment(
    val index: Int,
    val text: String,
    val outputStartUtf16: Int,
    val outputEndUtf16: Int,
    val sourceStartUtf16: Int,
    val sourceEndUtf16: Int,
    val rate: TtsSpeechRate,
    val pitchRange: TtsPitchRange,
    val style: TtsProsodyStyle,
    val pauseAfterMs: Int,
    val emphasis: List<TtsProsodyEmphasis>
) {
    init {
        require(index >= 0)
        require(text.isNotBlank())
        require(outputStartUtf16 >= 0 && outputEndUtf16 > outputStartUtf16)
        require(outputEndUtf16 - outputStartUtf16 == text.length)
        require(sourceStartUtf16 >= 0 && sourceEndUtf16 > sourceStartUtf16)
        require(pauseAfterMs in 0..1_500)
        emphasis.forEach {
            require(it.startUtf16 >= outputStartUtf16)
            require(it.endUtf16 <= outputEndUtf16)
        }
    }
}

data class TtsProsodyPlan(
    val normalizedTextLengthUtf16: Int,
    val sourceLengthUtf16: Int,
    val segments: List<TtsProsodySegment>
) {
    init {
        require(normalizedTextLengthUtf16 >= 0)
        require(sourceLengthUtf16 >= 0)
        var previousOutputEnd = -1
        var previousSourceStart = -1
        segments.forEachIndexed { index, segment ->
            require(segment.index == index)
            require(segment.outputEndUtf16 <= normalizedTextLengthUtf16)
            require(segment.sourceEndUtf16 <= sourceLengthUtf16)
            require(segment.outputStartUtf16 >= previousOutputEnd)
            require(segment.sourceStartUtf16 >= previousSourceStart)
            previousOutputEnd = segment.outputEndUtf16
            previousSourceStart = segment.sourceStartUtf16
        }
    }

    companion object {
        val EMPTY = TtsProsodyPlan(0, 0, emptyList())

        fun empty(normalizedTextLengthUtf16: Int, sourceLengthUtf16: Int) =
            TtsProsodyPlan(normalizedTextLengthUtf16, sourceLengthUtf16, emptyList())
    }
}

/**
 * Conservative Polish prosody planner. It does not infer unrestricted grammar
 * or fabricate emotions. It adds clause boundaries, pause timing, cautious
 * pacing, emphasis hints and question contour hints while retaining source maps.
 */
object TtsProsodyAnalyzer {
    private data class Boundary(val endExclusive: Int, val pauseAfterMs: Int)

    private val abbreviationTokens = setOf(
        "dr", "prof", "mgr", "inż", "lek", "ul", "al", "pl", "os", "nr",
        "godz", "min", "sek", "itd", "itp", "np", "tj", "tzn", "m.in",
        "r", "w", "św", "ks", "p", "z"
    )

    private val importancePattern = Regex(
        "(?iu)(?<![\\p{L}\\p{N}])(?:uwaga|ważne|ostrzeżenie|przeciwwskazania|" +
            "niezwłocznie|natychmiast|nie wolno|należy|dawka|dawkowanie|objawy|" +
            "zagrożenie|alarm|pilne|koniecznie|zakaz)(?![\\p{L}\\p{N}])"
    )
    private val medicalValuePattern = Regex(
        "(?iu)(?<![\\p{L}\\p{N}])\\d+(?:[,.]\\d+)?\\s*" +
            "(?:µg|μg|mcg|mg|kg|ml|mmhg|mm|cm|°c|g|l|" +
            "mikrogram(?:u|y|ów)?|miligram(?:u|y|ów)?|kilogram(?:u|y|ów)?|" +
            "mililitr(?:a|y|ów)?|litr(?:a|y|ów)?|centymetr(?:a|y|ów)?|" +
            "milimetr(?:a|y|ów)?)(?![\\p{L}\\p{N}])"
    )
    private val yesNoQuestionPattern = Regex(
        "(?iu)^\\s*(?:czy\\b|a\\s+czy\\b)"
    )
    private val emphasisPattern = importancePattern

    fun analyze(
        normalized: TtsTextNormalizationResult,
        profile: TtsProsodyProfile = TtsProsodyProfile.GENERAL
    ): TtsProsodyPlan {
        val text = normalized.text
        if (text.isEmpty()) return TtsProsodyPlan.EMPTY

        val segments = ArrayList<TtsProsodySegment>()
        var cursor = 0
        while (cursor < text.length) {
            while (cursor < text.length && text[cursor].isWhitespace()) cursor++
            if (cursor >= text.length) break

            val boundary = findNextBoundary(text, cursor)
            val end = boundary?.endExclusive ?: text.length
            if (end <= cursor) {
                cursor++
                continue
            }

            // Keep layout whitespace out of synthesis units without losing
            // the original normalized text or its half-open source ranges.
            var spokenEnd = end
            while (spokenEnd > cursor && text[spokenEnd - 1].isWhitespace()) spokenEnd--
            val phrase = text.substring(cursor, spokenEnd)
            if (phrase.isNotBlank()) {
                val sourceRange = normalized.sourceRangeForOutput(cursor, spokenEnd)
                val questionRising = isYesNoQuestion(phrase)
                val important = importancePattern.containsMatchIn(phrase) ||
                    (profile == TtsProsodyProfile.MEDICAL && medicalValuePattern.containsMatchIn(phrase)) ||
                    (profile == TtsProsodyProfile.LEGAL && importancePattern.containsMatchIn(phrase))
                val rate = when {
                    important -> TtsSpeechRate.SLOW
                    phrase.codePointCount(0, phrase.length) >= 180 -> TtsSpeechRate.FAST
                    else -> TtsSpeechRate.NORMAL
                }
                val style = when {
                    questionRising -> TtsProsodyStyle.QUESTION_RISING
                    important -> TtsProsodyStyle.ENUNCIATED
                    profile == TtsProsodyProfile.MEDICAL ||
                        profile == TtsProsodyProfile.LEGAL -> TtsProsodyStyle.CALM
                    else -> TtsProsodyStyle.NEUTRAL
                }
                val pitchRange = when (style) {
                    TtsProsodyStyle.ENUNCIATED,
                    TtsProsodyStyle.QUESTION_RISING -> TtsPitchRange.WIDE
                    TtsProsodyStyle.CALM -> TtsPitchRange.FLAT
                    TtsProsodyStyle.NEUTRAL -> TtsPitchRange.MID
                }
                val emphasis = emphasisPattern.findAll(phrase).map {
                    TtsProsodyEmphasis(cursor + it.range.first, cursor + it.range.last + 1)
                }.toList()

                segments += TtsProsodySegment(
                    index = segments.size,
                    text = phrase,
                    outputStartUtf16 = cursor,
                    outputEndUtf16 = spokenEnd,
                    sourceStartUtf16 = sourceRange.first,
                    sourceEndUtf16 = sourceRange.last + 1,
                    rate = rate,
                    pitchRange = pitchRange,
                    style = style,
                    pauseAfterMs = boundary?.pauseAfterMs ?: 0,
                    emphasis = emphasis
                )
            }
            cursor = end
            if (boundary == null) break
        }

        return TtsProsodyPlan(text.length, normalized.sourceLengthUtf16, segments)
    }

    private fun findNextBoundary(text: String, start: Int): Boundary? {
        var index = start
        while (index < text.length) {
            val current = text[index]
            when (current) {
                ',' -> {
                    if (!isDecimalComma(text, index)) return punctuationBoundary(text, index + 1, 140)
                }
                ';' -> return punctuationBoundary(text, index + 1, 260)
                ':' -> {
                    if (!isClockColon(text, index)) return punctuationBoundary(text, index + 1, 190)
                }
                '?', '!' -> {
                    var end = index
                    var hasQuestion = false
                    while (end < text.length && (text[end] == '?' || text[end] == '!')) {
                        if (text[end] == '?') hasQuestion = true
                        end++
                    }
                    return punctuationBoundary(text, end, if (hasQuestion) 420 else 340)
                }
                '.' -> {
                    if (isSentencePeriod(text, index)) {
                        return punctuationBoundary(text, index + 1, 320)
                    }
                }
                '\n', '\r' -> {
                    return Boundary(index, if (countLineBreaks(text, index) >= 2) 620 else 360)
                }
            }
            index++
        }
        return null
    }

    private fun isDecimalComma(text: String, index: Int): Boolean =
        index > 0 && index + 1 < text.length &&
            text[index - 1].isDigit() && text[index + 1].isDigit()

    private fun isClockColon(text: String, index: Int): Boolean =
        index > 0 && index + 1 < text.length &&
            text[index - 1].isDigit() && text[index + 1].isDigit()

    private fun isSentencePeriod(text: String, index: Int): Boolean {
        if (index > 0 && index + 1 < text.length &&
            text[index - 1].isDigit() && text[index + 1].isDigit()
        ) return false
        if (index + 1 < text.length && !text[index + 1].isWhitespace()) return false

        var tokenStart = index
        while (tokenStart > 0 && !text[tokenStart - 1].isWhitespace()) tokenStart--
        val token = text.substring(tokenStart, index).trimEnd('.', ',').lowercase(Locale.ROOT)
        if (token in abbreviationTokens) return false
        return true
    }

    // A structural break may lengthen a punctuation pause, never shorten it.
    private fun punctuationBoundary(text: String, end: Int, punctuationPause: Int): Boundary {
        val pause = when (countLineBreaks(text, end)) {
            0 -> punctuationPause
            1 -> maxOf(punctuationPause, 360)
            else -> 620
        }
        return Boundary(end, pause)
    }

    // CRLF is one logical line break, not an empty line. Preserve the
    // original UTF-16 indices; only the pause classification changes.
    private fun countLineBreaks(text: String, index: Int): Int {
        var cursor = index
        var count = 0
        while (cursor < text.length) {
            when (text[cursor]) {
                '\r' -> {
                    cursor++
                    if (text.getOrNull(cursor) == '\n') cursor++
                }
                '\n' -> cursor++
                ' ', '\t' -> {
                    cursor++
                    continue
                }
                else -> break
            }
            count++
        }
        return count
    }

    private fun isYesNoQuestion(phrase: String): Boolean =
        phrase.takeLastWhile { it == '?' || it == '!' }.contains('?') &&
            yesNoQuestionPattern.containsMatchIn(phrase)
}

/**
 * Maps the explicit 18-token style table documented by the Polish Matcha-TTS-PL
 * ONNX model card: pitch range × rate × rising yes/no-question contour.
 * Do not use this mapping with another checkpoint unless its metadata agrees.
 */
object TtsMatchaStyleTokenMapper {
    fun tokenFor(segment: TtsProsodySegment): Int {
        val pitchIndex = when (segment.pitchRange) {
            TtsPitchRange.FLAT -> 0
            TtsPitchRange.MID -> 1
            TtsPitchRange.WIDE -> 2
        }
        val rateIndex = when (segment.rate) {
            TtsSpeechRate.SLOW -> 0
            TtsSpeechRate.NORMAL -> 1
            TtsSpeechRate.FAST -> 2
        }
        val questionOffset =
            if (segment.style == TtsProsodyStyle.QUESTION_RISING) 1 else 0
        return pitchIndex * 6 + rateIndex * 2 + questionOffset
    }
}


/** Convert a planned clause into runtime options; pauseAfterMs is handled by the audio scheduler. */
fun TtsProsodySegment.toTtsOptions(
    volume: Float = 1.0f,
    speakerId: Int? = null
): TtsOptions = TtsOptions(
    speed = rate.multiplier,
    volume = volume,
    speakerId = speakerId,
    prosodyStyle = style,
    pitchRange = pitchRange
)
