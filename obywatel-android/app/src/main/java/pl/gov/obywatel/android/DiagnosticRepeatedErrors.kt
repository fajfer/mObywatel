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
    val groups = mutableListOf<MutableList<DiagnosticEvent>>()
    val errors = mutableMapOf<DiagnosticEvent, MutableList<DiagnosticEvent>>()
    for (event in events) {
        if (event.outcome != DiagnosticOutcome.ERROR) {
            groups.add(mutableListOf(event))
            continue
        }
        val signature = event.copy(
            sequence = 0, timestampMillis = 0, elapsedMillis = null, operationId = null
        )
        errors.getOrPut(signature) {
            mutableListOf<DiagnosticEvent>().also { groups.add(it) }
        }.add(event)
    }
    return groups.map { DiagnosticRepeatedErrorGroup(it.toList()) }
}
