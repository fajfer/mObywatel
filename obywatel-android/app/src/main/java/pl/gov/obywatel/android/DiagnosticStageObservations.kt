// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

internal data class DiagnosticStageCorrelation(
    val operationId: Long,
    val component: DiagnosticComponent,
    val protocol: DiagnosticProtocol,
    val stage: DiagnosticStage
)

internal data class DiagnosticObservationReport(
    val unresolvedStages: List<DiagnosticEvent>,
    val startsWithoutOperationId: Int,
    val historyMayBeIncomplete: Boolean,
    val startLoggingLimited: Boolean
)

/** The last observed result per exact correlated stage. A START without a later
 * result is not proof of a stalled operation: recording level, eviction or
 * an operation still running can explain the observation.
 */
internal fun observeDiagnosticStages(state: DiagnosticState): DiagnosticObservationReport {
    val events = (state.events + state.notificationEvents)
        .distinctBy { it.sequence }.sortedBy { it.sequence }
    val latest = linkedMapOf<DiagnosticStageCorrelation, DiagnosticEvent>()
    var uncorrelatedStarts = 0
    for (event in events) {
        val id = event.operationId?.takeIf { it > 0 }
        if (id == null) {
            if (event.outcome == DiagnosticOutcome.START) uncorrelatedStarts++
            continue
        }
        latest[DiagnosticStageCorrelation(id, event.component, event.protocol, event.stage)] = event
    }
    return DiagnosticObservationReport(
        unresolvedStages = latest.values.filter { it.outcome == DiagnosticOutcome.START }
            .sortedByDescending { it.sequence },
        startsWithoutOperationId = uncorrelatedStarts,
        historyMayBeIncomplete = state.evictedEvents > 0 || state.evictedNotificationEvents > 0,
        startLoggingLimited = state.level != DiagnosticLevel.VERBOSE
    )
}
