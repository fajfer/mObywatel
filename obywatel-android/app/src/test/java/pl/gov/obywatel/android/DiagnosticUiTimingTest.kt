// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticUiTimingTest {
    @Test fun timingRecordsOneObservedCompletionAndThrottlesNextRequest() {
        var now = 0L
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val timer = DiagnosticUiTiming(DiagnosticStage.APP_TAB_COMPOSITION, log, { now }, 100_000_000L)
        timer.begin()
        now = 20_000_000L
        timer.complete()
        timer.complete()
        now = 50_000_000L
        timer.begin()
        now = 70_000_000L
        timer.complete()
        assertEquals(1, log.state.value.events.size)
        assertEquals(20L, log.state.value.events.single().elapsedMillis)
        now = 120_000_000L
        timer.begin()
        now = 130_000_000L
        timer.complete()
        assertEquals(listOf(20L, 10L), log.state.value.events.map { it.elapsedMillis })
        assertEquals(2, log.state.value.events.map { it.operationId }.distinct().size)
    }

    @Test fun disablingDuringMeasurementOrStartingWhileDisabledDoesNotRecord() {
        val log = DiagnosticBuffer()
        var now = 0L
        val timer = DiagnosticUiTiming(DiagnosticStage.APP_ACTIVITY_COMPOSITION, log, { now })
        timer.begin()
        log.setLevel(DiagnosticLevel.DEBUG)
        now = 50_000_000L
        timer.complete()
        timer.begin()
        log.setLevel(DiagnosticLevel.OFF)
        now = 100_000_000L
        timer.complete()
        assertTrue(log.state.value.events.isEmpty())
    }

    @Test fun supersededOrNonMonotonicObservationsDoNotInventElapsedTime() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        var now = 10_000_000L
        val timer = DiagnosticUiTiming(DiagnosticStage.APP_TAB_COMPOSITION, log, { now })
        timer.begin()
        now = 20_000_000L
        timer.begin()
        now = 19_000_000L
        timer.complete()
        assertTrue(log.state.value.events.isEmpty())
    }
}
