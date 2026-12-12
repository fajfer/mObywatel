// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class DiagnosticHistoryRetentionTest {
    private val session = UUID.fromString("12345678-0000-4000-8000-000000000003")
    private fun event(sequence: Long, time: Long) = StoredDiagnosticEvent(
        DiagnosticHistoryIdentity(session, sequence), time,
        DiagnosticLevel.DEBUG, DiagnosticComponent.APP, DiagnosticProtocol.LOCAL,
        DiagnosticStage.APPLICATION, DiagnosticOutcome.OK, DiagnosticAuth.NONE,
        null, null, null, null, null
    )

    @Test fun ageCountAndFutureEventsAreBounded() {
        val retention = DiagnosticHistoryRetention(maximumEvents = 2, maximumAgeMillis = 100)
        val events = listOf(event(1, 899), event(2, 900), event(3, 950), event(4, 1000), event(5, 1001))
        val result = retention.apply(DiagnosticHistorySnapshot(0, emptyList()), events, 1000)
        assertEquals(listOf(3L, 4L), result.snapshot.events.map { it.identity.sequence })
        assertEquals(3, result.discardedEvents)
    }

    @Test fun persistedWatermarkSurvivesClockRollbackAndCodecRoundTrip() {
        val retention = DiagnosticHistoryRetention(maximumEvents = 10, maximumAgeMillis = 100)
        val previous = DiagnosticHistorySnapshot(1000, listOf(event(1, 950)))
        val restored = DiagnosticHistoryCodec.decodeSnapshot(DiagnosticHistoryCodec.encodeSnapshot(previous))
        val result = retention.apply(restored, listOf(event(2, 850)), 850)
        assertEquals(1000L, result.snapshot.observedAtMillis)
        assertEquals(listOf(event(1, 950)), result.snapshot.events)
        assertEquals(1, result.discardedEvents)
    }

    @Test fun coordinatorRequiresExplicitOptInAndRejectsStaleTokensAfterOff() {
        var reads = 0
        var writes = 0
        val coordinator = DiagnosticHistoryCoordinator(
            readSnapshot = { reads++; DiagnosticHistorySnapshot(0, emptyList()) },
            writeSnapshot = { writes++ },
            deleteSnapshot = {}
        )
        assertNull(coordinator.token())
        assertTrue(runCatching { coordinator.enable(DiagnosticLevel.OFF) }.isFailure)
        coordinator.enable(DiagnosticLevel.DEBUG)
        val token = requireNotNull(coordinator.token())
        coordinator.updateRecordingLevel(DiagnosticLevel.OFF)
        coordinator.updateRecordingLevel(DiagnosticLevel.DEBUG)
        assertNull(coordinator.persist(token, listOf(event(1, 1000)), 1000))
        assertEquals(0, reads)
        assertEquals(0, writes)
        assertNull(coordinator.token())
    }

    @Test fun confirmedClearInvalidatesDelayedWritesEvenAfterReenable() {
        var snapshot = DiagnosticHistorySnapshot(0, emptyList())
        val coordinator = DiagnosticHistoryCoordinator(
            readSnapshot = { snapshot }, writeSnapshot = { snapshot = it },
            deleteSnapshot = { snapshot = DiagnosticHistorySnapshot(0, emptyList()) }
        )
        coordinator.enable(DiagnosticLevel.VERBOSE)
        val old = requireNotNull(coordinator.token())
        val original = event(1, 1000)
        assertNotNull(coordinator.persist(old, listOf(original), 1000))
        assertTrue(runCatching { coordinator.clear(false) }.isFailure)
        assertEquals(listOf(original), snapshot.events)
        coordinator.clear(true)
        coordinator.enable(DiagnosticLevel.DEBUG)
        assertNull(coordinator.persist(old, listOf(original), 1001))
        assertTrue(snapshot.events.isEmpty())
        val fresh = requireNotNull(coordinator.token())
        assertNotNull(coordinator.persist(fresh, listOf(event(2, 1001)), 1001))
        assertEquals(listOf(event(2, 1001)), snapshot.events)
    }

    @Test fun failedDeletionStillDisablesPersistenceAndForeignTokensNeverWrite() {
        var writes = 0
        val coordinator = DiagnosticHistoryCoordinator(
            readSnapshot = { DiagnosticHistorySnapshot(0, emptyList()) },
            writeSnapshot = { writes++ },
            deleteSnapshot = { error("synthetic deletion failure") }
        )
        coordinator.enable(DiagnosticLevel.DEBUG)
        val token = requireNotNull(coordinator.token())
        assertTrue(runCatching { coordinator.clear(true) }.isFailure)
        assertNull(coordinator.token())
        coordinator.enable(DiagnosticLevel.DEBUG)
        assertNull(coordinator.persist(token, emptyList(), 1000))
        assertNull(coordinator.persist(DiagnosticHistoryWriteToken(UUID.randomUUID(), 1), emptyList(), 1000))
        assertEquals(0, writes)
    }
}
