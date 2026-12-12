// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticNotificationFeedTest {
    private fun record(log: DiagnosticBuffer, level: DiagnosticLevel, component: DiagnosticComponent) {
        log.record(level, component, DiagnosticProtocol.LOCAL, DiagnosticStage.APPLICATION,
            when (level) {
                DiagnosticLevel.ERROR -> DiagnosticOutcome.ERROR
                DiagnosticLevel.VERBOSE -> DiagnosticOutcome.START
                else -> DiagnosticOutcome.OK
            })
    }

    @Test fun onlyPersistedDeveloperLevelsEnableFeed() {
        DiagnosticLevel.entries.forEach { level ->
            assertEquals(level == DiagnosticLevel.DEBUG || level == DiagnosticLevel.VERBOSE,
                developerDiagnosticsEnabled(diagnosticLevelFromStored(level.name)))
        }
        assertFalse(developerDiagnosticsEnabled(diagnosticLevelFromStored(null)))
    }

    @Test fun includesAllDebugAndErrorAcrossModulesNewestFirstWithoutDuplicates() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.VERBOSE) }
        DiagnosticComponent.entries.forEach {
            record(log, DiagnosticLevel.DEBUG, it)
            record(log, DiagnosticLevel.ERROR, it)
            record(log, DiagnosticLevel.VERBOSE, it)
        }
        val events = diagnosticNotificationEvents(log.state.value)
        assertEquals(DiagnosticComponent.entries.size * 2, events.size)
        assertEquals(events.map { it.sequence }.sortedDescending(), events.map { it.sequence })
        assertEquals(events.size, events.map { it.sequence }.distinct().size)
        assertTrue(events.all { it.level in setOf(DiagnosticLevel.DEBUG, DiagnosticLevel.ERROR) })
        assertEquals(DiagnosticComponent.entries.toSet(), events.map { it.component }.toSet())
    }

    @Test fun verboseIsExplicitAndViewFiltersDoNotChangeRecording() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.VERBOSE) }
        record(log, DiagnosticLevel.VERBOSE, DiagnosticComponent.MAIL)
        record(log, DiagnosticLevel.DEBUG, DiagnosticComponent.MAIL)
        record(log, DiagnosticLevel.ERROR, DiagnosticComponent.NEXTCLOUD)
        val before = log.state.value
        assertEquals(2, diagnosticNotificationEvents(before).size)
        assertEquals(3, diagnosticNotificationEvents(before, includeVerbose = true).size)
        assertEquals(DiagnosticLevel.VERBOSE, diagnosticNotificationEvents(before, includeVerbose = true,
            component = DiagnosticComponent.MAIL, outcome = DiagnosticOutcome.START).single().level)
        assertEquals(DiagnosticComponent.NEXTCLOUD, diagnosticNotificationEvents(before,
            level = DiagnosticLevel.ERROR).single().component)
        assertEquals(before, log.state.value)
        log.setLevel(DiagnosticLevel.DEBUG)
        assertEquals(2, diagnosticNotificationEvents(log.state.value, includeVerbose = true).size)
    }

    @Test fun verboseFloodCannotEvictDebugAndErrorNotifications() {
        val log = DiagnosticBuffer(capacity = 2, notificationCapacity = 4).apply {
            setLevel(DiagnosticLevel.VERBOSE)
        }
        record(log, DiagnosticLevel.DEBUG, DiagnosticComponent.MAIL)
        record(log, DiagnosticLevel.ERROR, DiagnosticComponent.CARDDAV)
        repeat(20) { record(log, DiagnosticLevel.VERBOSE, DiagnosticComponent.APP) }
        val state = log.state.value
        assertTrue(state.events.all { it.level == DiagnosticLevel.VERBOSE })
        assertEquals(2, diagnosticNotificationEvents(state).size)
        assertEquals(4, diagnosticNotificationEvents(state, includeVerbose = true).size)
        assertEquals(0L, state.evictedNotificationEvents)
        assertEquals(20L, state.evictedEvents)
        repeat(3) { record(log, DiagnosticLevel.DEBUG, DiagnosticComponent.AI) }
        assertEquals(4, diagnosticNotificationEvents(log.state.value).size)
        assertEquals(1L, log.state.value.evictedNotificationEvents)
        log.clear()
        assertTrue(log.state.value.notificationEvents.isEmpty())
        assertEquals(0L, log.state.value.evictedNotificationEvents)
    }

    @Test fun recordingWithoutAnOpenScreenRetainsEveryAcceptedResultWithinCapacity() {
        val log = DiagnosticBuffer(capacity = 2, notificationCapacity = 100).apply {
            setLevel(DiagnosticLevel.DEBUG)
        }
        val workers = (1..4).map {
            Thread { repeat(20) { record(log, DiagnosticLevel.DEBUG, DiagnosticComponent.NOTIFICATIONS) } }
                .apply { start() }
        }
        workers.forEach { it.join() }
        val events = diagnosticNotificationEvents(log.state.value)
        assertEquals(80, events.size)
        assertEquals(80, events.map { it.sequence }.distinct().size)
        assertEquals(0L, log.state.value.evictedNotificationEvents)
    }

    @Test fun acknowledgingSnapshotNeverMarksConcurrentArrivalsReadOrDeletesEvents() {
        val log = DiagnosticBuffer(capacity = 2, notificationCapacity = 8).apply { setLevel(DiagnosticLevel.VERBOSE) }
        record(log, DiagnosticLevel.DEBUG, DiagnosticComponent.MAIL)
        record(log, DiagnosticLevel.ERROR, DiagnosticComponent.CARDDAV)
        val seen = diagnosticNotificationEvents(log.state.value).first().sequence
        record(log, DiagnosticLevel.DEBUG, DiagnosticComponent.AI)
        record(log, DiagnosticLevel.VERBOSE, DiagnosticComponent.APP)
        log.acknowledgeNotifications(seen)
        val state = log.state.value
        assertEquals(3, diagnosticNotificationEvents(state).size)
        assertEquals(DiagnosticComponent.AI, diagnosticNotificationEvents(state, unreadOnly = true).single().component)
        assertEquals(1, diagnosticNotificationEvents(state, includeVerbose = true, unreadOnly = true).size)
        log.acknowledgeNotifications(seen - 1)
        assertEquals(seen, log.state.value.acknowledgedNotificationSequence)
        assertEquals(3, log.state.value.notificationEvents.size)
    }

    @Test fun clearAndReopenDoNotMarkFutureNotificationsRead() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        record(log, DiagnosticLevel.ERROR, DiagnosticComponent.MAIL)
        log.acknowledgeNotifications(Long.MAX_VALUE)
        assertTrue(diagnosticNotificationEvents(log.state.value, unreadOnly = true).isEmpty())
        log.clear()
        record(log, DiagnosticLevel.ERROR, DiagnosticComponent.MAIL)
        assertEquals(1, diagnosticNotificationEvents(log.state.value, unreadOnly = true).size)
        assertEquals(1, log.state.value.notificationEvents.size)
    }

    @Test fun disablingAndClearingNeverProduceNotificationsOrMutateLog() {
        val log = DiagnosticBuffer(2).apply { setLevel(DiagnosticLevel.DEBUG) }
        repeat(3) { record(log, DiagnosticLevel.DEBUG, DiagnosticComponent.MAIL) }
        val before = log.state.value
        assertEquals(2, diagnosticNotificationEvents(before).size)
        assertEquals(before, log.state.value)
        log.setLevel(DiagnosticLevel.ERROR)
        assertTrue(diagnosticNotificationEvents(log.state.value).isEmpty())
        log.setLevel(DiagnosticLevel.OFF)
        assertTrue(diagnosticNotificationEvents(log.state.value).isEmpty())
        log.setLevel(DiagnosticLevel.DEBUG)
        log.clear()
        assertTrue(diagnosticNotificationEvents(log.state.value).isEmpty())
    }
}
