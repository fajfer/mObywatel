// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

/** View filters never change recording preferences or discard stored events. */
internal fun filterDiagnosticEvents(
    events: List<DiagnosticEvent>,
    component: DiagnosticComponent? = null,
    level: DiagnosticLevel? = null,
    outcome: DiagnosticOutcome? = null,
    stage: DiagnosticStage? = null
): List<DiagnosticEvent> = events.filter {
    (component == null || it.component == component) && (level == null || it.level == level) &&
        (outcome == null || it.outcome == outcome) && (stage == null || it.stage == stage)
}

internal fun diagnosticReport(events: List<DiagnosticEvent>): String =
    events.joinToString("\n") { it.reportLine() }
