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
