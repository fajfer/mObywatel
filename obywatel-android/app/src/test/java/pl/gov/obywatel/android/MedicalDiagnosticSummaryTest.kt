// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class MedicalDiagnosticSummaryTest {
    @Test fun medicalFailuresDoNotRevealClinicalTextOrReportEmptyArchive() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val failure = javax.crypto.AEADBadTagException("PRIVATE-CLINICAL-FIXTURE")
        val caught = runCatching {
            observeMedicalStage(DiagnosticStage.MEDICAL_ARCHIVE_DECRYPT, log) { throw failure }
        }.exceptionOrNull()
        assertSame(failure, caught)
        val event = log.state.value.events.single()
        assertEquals(DiagnosticStage.MEDICAL_ARCHIVE_DECRYPT, event.stage)
        assertEquals(DiagnosticOutcome.ERROR, event.outcome)
        assertEquals(DiagnosticError.PROTOCOL, event.error)
        assertFalse(log.report().contains("PRIVATE-CLINICAL-FIXTURE"))
        recordMedicalArchiveAbsent(log)
        assertEquals(DiagnosticStage.MEDICAL_ARCHIVE_ABSENT, log.state.value.events.last().stage)
    }

    @Test fun summarySeparatesStartCancellationAndCompletedMeasurements() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.VERBOSE) }
        fun event(outcome: DiagnosticOutcome, elapsed: Long?) = log.record(
            DiagnosticLevel.DEBUG, DiagnosticComponent.ASR, DiagnosticProtocol.LOCAL,
            DiagnosticStage.ASR_RECOGNIZE, outcome, elapsedMillis = elapsed)
        event(DiagnosticOutcome.START, null)
        event(DiagnosticOutcome.OK, 10)
        event(DiagnosticOutcome.ERROR, 30)
        event(DiagnosticOutcome.CANCELLED, 20)
        val summary = summarizeDiagnosticEvents(log.state.value.events).single()
        assertEquals(1, summary.starts)
        assertEquals(1, summary.successes)
        assertEquals(1, summary.errors)
        assertEquals(1, summary.cancelled)
        assertEquals(3, summary.measuredEvents)
        assertEquals(20L, summary.medianMillis)
        assertEquals(30L, summary.maxMillis)
    }

    @Test fun summaryNeverFabricatesMeasurements() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        recordMedicalArchiveAbsent(log)
        val summary = summarizeDiagnosticEvents(log.state.value.events).single()
        assertEquals(0, summary.measuredEvents)
        assertNull(summary.medianMillis)
        assertNull(summary.maxMillis)
        assertTrue(summarizeDiagnosticEvents(emptyList()).isEmpty())
    }
}
