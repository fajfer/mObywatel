// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

internal data class DiagnosticNotificationGroup(
    val operationId: Long?,
    val events: List<DiagnosticEvent>
)

/** Group an already filtered snapshot by exact, positive process-local operation ID.
 * Uncorrelated events stay separate; the input ordering determines group and event order.
 * This is a view projection, never a modification of the buffer or export.
 */
internal fun groupDiagnosticNotifications(
    events: List<DiagnosticEvent>,
    byOperation: Boolean
): List<DiagnosticNotificationGroup> {
    if (!byOperation) return events.map { DiagnosticNotificationGroup(null, listOf(it)) }
    val groups = linkedMapOf<Pair<Boolean, Long>, MutableList<DiagnosticEvent>>()
    for (event in events) {
        val operationId = event.operationId?.takeIf { it > 0 }
        val key = if (operationId != null) true to operationId else false to event.sequence
        groups.getOrPut(key) { mutableListOf() }.add(event)
    }
    return groups.map { (key, members) ->
        DiagnosticNotificationGroup(key.second.takeIf { key.first }, members.toList())
    }
}
