// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

internal data class DiagnosticRepeatedErrorGroup(val events: List<DiagnosticEvent>) {
    init { require(events.isNotEmpty()) }
    val count: Int get() = events.size
    val firstObservedMillis: Long get() = events.minBy { it.sequence }.timestampMillis
    val lastObservedMillis: Long get() = events.maxBy { it.sequence }.timestampMillis
}

/** Equal sanitized signatures, not proof of a shared root cause.
 * Non-error results remain separate. Sequence order determines first/last observation
 * even if the device wall clock changes. Raw events remain available for export.
 */
internal fun groupRepeatedDiagnosticErrors(events: List<DiagnosticEvent>): List<DiagnosticRepeatedErrorGroup> {
    val groups = linkedMapOf<Pair<Boolean, DiagnosticEvent>, MutableList<DiagnosticEvent>>()
    for (event in events) {
        val isError = event.outcome == DiagnosticOutcome.ERROR
        val signature = if (isError) event.copy(
            sequence = 0, timestampMillis = 0, elapsedMillis = null, operationId = null
        ) else event
        val key = isError to signature
        groups.getOrPut(key) { mutableListOf() }.add(event)
    }
    return groups.values.map { DiagnosticRepeatedErrorGroup(it.toList()) }
}
