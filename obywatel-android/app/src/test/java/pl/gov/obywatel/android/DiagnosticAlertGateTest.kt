// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticAlertGateTest {
    private fun event(sequence: Long, level: DiagnosticLevel = DiagnosticLevel.ERROR) =
        DiagnosticEvent(sequence, sequence * 1000, level, DiagnosticComponent.APP,
            DiagnosticProtocol.LOCAL, DiagnosticStage.APPLICATION,
            if (level == DiagnosticLevel.ERROR) DiagnosticOutcome.ERROR else DiagnosticOutcome.OK,
            DiagnosticAuth.NONE, null, null, null)

    private fun state(vararg events: DiagnosticEvent, level: DiagnosticLevel = DiagnosticLevel.DEBUG,
        acknowledged: Long = 0) = DiagnosticState(level = level,
        notificationEvents = events.toList(), acknowledgedNotificationSequence = acknowledged)

    @Test fun noBackfillWithoutConsentOrWhenFirstEnabled() {
        val gate = DiagnosticAlertGate()
        val old = state(event(1))
        assertEquals(DiagnosticAlertAction.CANCEL, gate.evaluate(old, false, 0))
        assertEquals(DiagnosticAlertAction.NONE, gate.evaluate(old, true, 1))
        assertEquals(DiagnosticAlertAction.POST, gate.evaluate(state(event(1), event(2)), true, 2))
    }

    @Test fun errorsAreGroupedAndThrottledWithoutModifyingSnapshot() {
        val gate = DiagnosticAlertGate(60)
        gate.evaluate(state(), true, 0)
        val one = state(event(1))
        assertEquals(DiagnosticAlertAction.POST, gate.evaluate(one, true, 1))
        val burst = state(event(1), event(2), event(3))
        assertEquals(DiagnosticAlertAction.NONE, gate.evaluate(burst, true, 30))
        assertEquals(DiagnosticAlertAction.POST, gate.evaluate(burst, true, 61))
        assertEquals(DiagnosticAlertAction.NONE, gate.evaluate(burst, true, 150))
        assertEquals(3, burst.notificationEvents.size)
        assertEquals(0L, burst.acknowledgedNotificationSequence)
    }

    @Test fun debugOnlyDoesNotPostAndAcknowledgingCancelsExistingAlert() {
        val gate = DiagnosticAlertGate()
        gate.evaluate(state(), true, 0)
        assertEquals(DiagnosticAlertAction.NONE, gate.evaluate(state(event(1, DiagnosticLevel.DEBUG)), true, 1))
        assertEquals(DiagnosticAlertAction.POST, gate.evaluate(state(event(2)), true, 2))
        assertEquals(DiagnosticAlertAction.CANCEL, gate.evaluate(state(event(2), acknowledged = 2), true, 3))
    }

    @Test fun offCancelsAndReactivationDoesNotReplayOldErrors() {
        val gate = DiagnosticAlertGate()
        gate.evaluate(state(), true, 0)
        assertEquals(DiagnosticAlertAction.POST, gate.evaluate(state(event(1)), true, 1))
        assertEquals(DiagnosticAlertAction.CANCEL, gate.evaluate(state(event(1), level = DiagnosticLevel.OFF), true, 2))
        assertEquals(DiagnosticAlertAction.NONE, gate.evaluate(state(event(1)), true, 3))
        assertEquals(DiagnosticAlertAction.POST, gate.evaluate(state(event(2)), true, 4))
    }
}
