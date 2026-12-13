// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.speech.dictation
/** Draft contents must never appear in incidental diagnostic representations. */
internal data class DictationInsertionTarget(val source: String, val start: Int, val end: Int) {
    override fun toString(): String = "DictationInsertionTarget(redacted)"
}

internal data class DictationInsertion(val text: String, val cursor: Int) {
    override fun toString(): String = "DictationInsertion(redacted)"
}
internal fun insertDictationSuggestion(source: String, start: Int, end: Int, target: DictationInsertionTarget?, suggestion: String): DictationInsertion {
    val anchor = target?.takeIf { it.source == source }
    val first = anchor?.start ?: start
    val last = anchor?.end ?: end
    var from = minOf(first, last).coerceIn(0, source.length)
    var to = maxOf(first, last).coerceIn(from, source.length)
    fun splitsPair(index: Int): Boolean = index > 0 && index < source.length &&
        source[index - 1].isHighSurrogate() && source[index].isLowSurrogate()
    if (from == to) {
        if (splitsPair(from)) { from++; to++ }
    } else {
        if (splitsPair(from)) from--
        if (splitsPair(to)) to++
    }
    return DictationInsertion(source.replaceRange(from, to, suggestion), from + suggestion.length)
}
