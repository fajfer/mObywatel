// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticStageObservationsTest {
    private fun event(sequence: Long, id: Long?, outcome: DiagnosticOutcome) =
        DiagnosticEvent(sequence, sequence * 1000,
            if (outcome == DiagnosticOutcome.START) DiagnosticLevel.VERBOSE else DiagnosticLevel.DEBUG,
            DiagnosticComponent.MAIL, DiagnosticProtocol.IMAP_TLS, DiagnosticStage.CONNECT_AND_AUTH,
            outcome, DiagnosticAuth.NONE, null, null, null, operationId = id)

    @Test fun onlyLatestCorrelatedStageWithoutLaterResultIsListed() {
        val start = event(1, 1, DiagnosticOutcome.START)
        val end = event(2, 1, DiagnosticOutcome.OK)
        val other = event(3, 2, DiagnosticOutcome.START)
        val report = observeDiagnosticStages(DiagnosticState(level = DiagnosticLevel.VERBOSE,
            events = listOf(start, end, other), notificationEvents = listOf(end)))
        assertEquals(listOf(other), report.unresolvedStages)
        assertFalse(report.historyMayBeIncomplete)
        assertFalse(report.startLoggingLimited)
    }

    @Test fun differentStagesDoNotCloseEachOtherAndEvictionIsVisible() {
        val start = event(1, 1, DiagnosticOutcome.START)
        val otherStage = event(2, 1, DiagnosticOutcome.OK).copy(stage = DiagnosticStage.OPEN_INBOX)
        val report = observeDiagnosticStages(DiagnosticState(level = DiagnosticLevel.DEBUG,
            events = listOf(start, otherStage), evictedEvents = 2))
        assertEquals(listOf(start), report.unresolvedStages)
        assertTrue(report.historyMayBeIncomplete)
        assertTrue(report.startLoggingLimited)
    }

    @Test fun missingOperationIdIsNeverGuessedAndTerminalOnlyIsNotUnresolved() {
        val report = observeDiagnosticStages(DiagnosticState(level = DiagnosticLevel.VERBOSE,
            events = listOf(event(1, null, DiagnosticOutcome.START), event(2, 9, DiagnosticOutcome.OK))))
        assertTrue(report.unresolvedStages.isEmpty())
        assertEquals(1, report.startsWithoutOperationId)
    }
}
