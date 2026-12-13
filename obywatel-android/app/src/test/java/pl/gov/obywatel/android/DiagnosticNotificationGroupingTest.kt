// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticNotificationGroupingTest {
    private fun event(sequence: Long, operationId: Long?) = DiagnosticEvent(
        sequence, sequence * 1000, DiagnosticLevel.DEBUG, DiagnosticComponent.MAIL,
        DiagnosticProtocol.LOCAL, DiagnosticStage.APPLICATION, DiagnosticOutcome.OK,
        DiagnosticAuth.NONE, null, null, null, operationId = operationId
    )

    @Test fun exactOperationIdsGroupWithoutMixingUncorrelatedEvents() {
        val events = listOf(event(5, 1), event(4, 2), event(3, null), event(2, 1), event(1, null))
        val groups = groupDiagnosticNotifications(events, true)
        assertEquals(listOf(1L, 2L, null, null), groups.map { it.operationId })
        assertEquals(listOf(listOf(5L, 2L), listOf(4L), listOf(3L), listOf(1L)),
            groups.map { group -> group.events.map { it.sequence } })
        assertEquals(events.sortedBy { it.sequence }, groups.flatMap { it.events }.sortedBy { it.sequence })
    }

    @Test fun disabledGroupingPreservesOrderAndAllEvents() {
        val events = listOf(event(5, 1), event(4, 1), event(3, null))
        assertEquals(events, groupDiagnosticNotifications(events, false).flatMap { it.events })
        assertTrue(groupDiagnosticNotifications(events, false).all { it.events.size == 1 })
    }

    @Test fun nonPositiveOperationIdsAreNotCorrelated() {
        val events = listOf(event(3, 0), event(2, -1), event(1, 0))
        assertTrue(groupDiagnosticNotifications(events, true).all { it.operationId == null && it.events.size == 1 })
        assertTrue(groupDiagnosticNotifications(emptyList(), true).isEmpty())
    }
}
