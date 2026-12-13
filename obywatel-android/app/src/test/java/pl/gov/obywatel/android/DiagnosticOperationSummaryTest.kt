// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticOperationSummaryTest {
    private fun event(sequence: Long, operation: Long?, outcome: DiagnosticOutcome,
        component: DiagnosticComponent = DiagnosticComponent.APP) =
        DiagnosticEvent(sequence, sequence, DiagnosticLevel.DEBUG, component, DiagnosticProtocol.LOCAL,
            DiagnosticStage.APPLICATION, outcome, DiagnosticAuth.NONE, null, null, null, operationId = operation)

    @Test fun multipleStagesDoNotBecomeMultipleOperations() {
        val records = listOf(event(1, 10, DiagnosticOutcome.START), event(2, 10, DiagnosticOutcome.OK),
            event(3, 10, DiagnosticOutcome.ERROR), event(4, 20, DiagnosticOutcome.START),
            event(5, 30, DiagnosticOutcome.CANCELLED), event(6, null, DiagnosticOutcome.OK))
        val summary = summarizeDiagnosticOperations(records).single()
        assertEquals(3, summary.groups)
        assertEquals(1, summary.groupsWithOk)
        assertEquals(1, summary.groupsWithError)
        assertEquals(1, summary.groupsWithCancellation)
        assertEquals(1, summary.startOnlyGroups)
        assertEquals(1, summary.uncorrelatedEvents)
        assertEquals(2, summarizeDiagnosticEvents(records).single().successes)
    }

    @Test fun filteredSnapshotDoesNotInventMissingStagesOrOperationIds() {
        val records = listOf(event(2, 10, DiagnosticOutcome.OK),
            event(3, null, DiagnosticOutcome.ERROR), event(4, null, DiagnosticOutcome.ERROR, DiagnosticComponent.MAIL))
        val summaries = summarizeDiagnosticOperations(records).associateBy { it.component }
        assertEquals(1, summaries.getValue(DiagnosticComponent.APP).groups)
        assertEquals(0, summaries.getValue(DiagnosticComponent.APP).startOnlyGroups)
        assertEquals(0, summaries.getValue(DiagnosticComponent.MAIL).groups)
        assertEquals(1, summaries.getValue(DiagnosticComponent.MAIL).uncorrelatedEvents)
        assertTrue(summarizeDiagnosticOperations(emptyList()).isEmpty())
    }
}
