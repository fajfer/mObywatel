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
