// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticNotificationAdvancedTest {
    private fun fixture(): DiagnosticBuffer = DiagnosticBuffer(capacity = 2, notificationCapacity = 8).apply {
        setLevel(DiagnosticLevel.DEBUG)
        record(DiagnosticLevel.DEBUG, DiagnosticComponent.MAIL, DiagnosticProtocol.IMAP_TLS,
            DiagnosticStage.TCP_CONNECT, DiagnosticOutcome.OK)
        record(DiagnosticLevel.ERROR, DiagnosticComponent.MAIL, DiagnosticProtocol.IMAP_TLS,
            DiagnosticStage.CONNECT_AND_AUTH, DiagnosticOutcome.ERROR, error = DiagnosticError.AUTHENTICATION)
        record(DiagnosticLevel.ERROR, DiagnosticComponent.NEXTCLOUD, DiagnosticProtocol.HTTPS,
            DiagnosticStage.API_RESPONSE, DiagnosticOutcome.ERROR, error = DiagnosticError.TIMEOUT)
    }
    @Test fun unreadCountIsDeveloperOnlyAndAcknowledgementDoesNotDelete() {
        val log = fixture()
        assertEquals(3, unreadDiagnosticCount(log.state.value))
        log.acknowledgeNotifications(2)
        assertEquals(1, unreadDiagnosticCount(log.state.value))
        assertEquals(3, log.state.value.notificationEvents.size)
        log.setLevel(DiagnosticLevel.ERROR)
        assertEquals(0, unreadDiagnosticCount(log.state.value))
        log.setLevel(DiagnosticLevel.OFF)
        assertEquals(0, unreadDiagnosticCount(log.state.value))
    }
    @Test fun resizeAccountsForLossAndPreservesNewest() {
        val log = fixture()
        log.setNotificationCapacity(1)
        assertEquals(1, log.state.value.notificationCapacity)
        assertEquals(2L, log.state.value.evictedNotificationEvents)
        assertEquals(3L, log.state.value.notificationEvents.single().sequence)
        log.setNotificationCapacity(2000)
        assertEquals(1, log.state.value.notificationEvents.size)
        assertEquals(2L, log.state.value.evictedNotificationEvents)
        assertTrue(runCatching { log.setNotificationCapacity(2001) }.isFailure)
    }
    @Test fun invalidCapacityPreferencesFallBackSafely() {
        assertEquals(1000, notificationCapacityFromStored(null))
        assertEquals(1000, notificationCapacityFromStored(-1))
        assertEquals(1000, notificationCapacityFromStored(999999))
        assertEquals(300, notificationCapacityFromStored(300))
        assertEquals(2000, notificationCapacityFromStored(2000))
    }
    @Test fun advancedFiltersIntersectWithoutChangingHistory() {
        val log = fixture()
        val before = log.state.value
        assertEquals(2L, diagnosticNotificationEvents(before, protocol = DiagnosticProtocol.IMAP_TLS,
            stage = DiagnosticStage.CONNECT_AND_AUTH, error = DiagnosticError.AUTHENTICATION,
            query = "authentication").single().sequence)
        assertTrue(diagnosticNotificationEvents(before, error = DiagnosticError.TLS).isEmpty())
        assertEquals(before, log.state.value)
    }
    @Test fun sortUsesStableSequenceTieBreaks() {
        val state = fixture().state.value
        assertEquals(listOf(1L, 2L, 3L), diagnosticNotificationEvents(state, sort = NotificationDiagnosticSort.OLDEST).map { it.sequence })
        assertEquals(listOf(3L, 2L, 1L), diagnosticNotificationEvents(state, sort = NotificationDiagnosticSort.IMPORTANCE).map { it.sequence })
        assertEquals(listOf(2L, 1L, 3L), diagnosticNotificationEvents(state, sort = NotificationDiagnosticSort.MODULE).map { it.sequence })
    }
}
