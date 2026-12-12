// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

/** Counts retained events, not requests or service health. START is not a terminal result. */
internal data class DiagnosticModuleSummary(
    val component: DiagnosticComponent,
    val successes: Int,
    val errors: Int,
    val cancelled: Int,
    val starts: Int,
    val measuredEvents: Int,
    val medianMillis: Long?,
    val maxMillis: Long?
)

internal fun summarizeDiagnosticEvents(events: List<DiagnosticEvent>): List<DiagnosticModuleSummary> =
    events.groupBy { it.component }.map { (component, group) ->
        val times = group.filter { it.outcome != DiagnosticOutcome.START }.mapNotNull { it.elapsedMillis }.sorted()
        DiagnosticModuleSummary(
            component = component,
            successes = group.count { it.outcome == DiagnosticOutcome.OK },
            errors = group.count { it.outcome == DiagnosticOutcome.ERROR },
            cancelled = group.count { it.outcome == DiagnosticOutcome.CANCELLED },
            starts = group.count { it.outcome == DiagnosticOutcome.START },
            measuredEvents = times.size,
            medianMillis = times.takeIf { it.isNotEmpty() }?.let {
                val upper = it[it.size / 2]
                if (it.size % 2 == 1) upper else it[it.size / 2 - 1] + (upper - it[it.size / 2 - 1]) / 2
            },
            maxMillis = times.lastOrNull()
        )
    }.sortedWith(compareByDescending<DiagnosticModuleSummary> { it.errors }.thenBy { it.component.name })

/** Groups in the currently retained/filtered events, not complete requests or live jobs.
 * OK, ERROR and CANCELLED group counts may overlap; only START does not imply still running. */
internal data class DiagnosticOperationSummary(
    val component: DiagnosticComponent,
    val groups: Int,
    val groupsWithOk: Int,
    val groupsWithError: Int,
    val groupsWithCancellation: Int,
    val startOnlyGroups: Int,
    val uncorrelatedEvents: Int
)

internal fun summarizeDiagnosticOperations(events: List<DiagnosticEvent>): List<DiagnosticOperationSummary> =
    events.groupBy { it.component }.map { (component, group) ->
        val operations = group.filter { it.operationId != null }.groupBy { it.operationId }.values
        DiagnosticOperationSummary(
            component = component,
            groups = operations.size,
            groupsWithOk = operations.count { records -> records.any { it.outcome == DiagnosticOutcome.OK } },
            groupsWithError = operations.count { records -> records.any { it.outcome == DiagnosticOutcome.ERROR } },
            groupsWithCancellation = operations.count { records -> records.any { it.outcome == DiagnosticOutcome.CANCELLED } },
            startOnlyGroups = operations.count { records -> records.all { it.outcome == DiagnosticOutcome.START } },
            uncorrelatedEvents = group.count { it.operationId == null }
        )
    }.sortedWith(compareByDescending<DiagnosticOperationSummary> { it.groupsWithError }.thenBy { it.component.name })
