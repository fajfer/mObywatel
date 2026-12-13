// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: CC0-1.0
package pl.gov.obywatel.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewMotionEnvironmentTest {
    @Test fun allCombinationsRequireRequestPermissionAndResumedScreen() {
        for (requested in listOf(false, true)) {
            for (allowed in listOf(false, true)) {
                for (resumed in listOf(false, true)) {
                    assertEquals(
                        "requested=$requested allowed=$allowed resumed=$resumed",
                        requested && allowed && resumed,
                        PreviewMotionEnvironment(allowed, resumed).isActive(requested)
                    )
                }
            }
        }
    }

    @Test fun pausingStopsRequestedMotion() {
        val active = PreviewMotionEnvironment(allowed = true, resumed = true)
        assertTrue(active.isActive(true))
        assertFalse(active.copy(resumed = false).isActive(true))
    }

    @Test fun changingSystemPreferenceStopsRequestedMotion() {
        val active = PreviewMotionEnvironment(allowed = true, resumed = true)
        assertFalse(active.copy(allowed = false).isActive(true))
    }

    @Test fun resumedScreenWithoutRequestStaysStatic() {
        val paused = PreviewMotionEnvironment(allowed = true, resumed = false)
        assertFalse(paused.copy(resumed = true).isActive(false))
    }

    @Test fun restoringSystemPreferenceWithoutNewRequestRemainsStatic() {
        var requested = true
        var state = PreviewMotionEnvironment(allowed = true, resumed = true)
        assertTrue(state.isActive(requested))
        state = state.copy(allowed = false)
        requested = false
        assertFalse(state.isActive(requested))
        state = state.copy(resumed = false, allowed = true)
        assertFalse(state.isActive(requested))
        state = state.copy(resumed = true)
        assertFalse(state.isActive(requested))
        requested = true
        assertTrue(state.isActive(requested))
    }

    @Test fun disabledSystemMotionCannotBeBypassedByLifecycleTransitions() {
        val disabled = PreviewMotionEnvironment(allowed = false, resumed = false)
        repeat(100) {
            assertFalse(disabled.isActive(true))
            assertFalse(disabled.copy(resumed = true).isActive(true))
        }
    }

    @Test fun unavailableObserverDoesNotOverrideSuccessfulPreferenceRead() {
        val environment = observedPreviewMotionEnvironment(true, true, false)
        assertTrue(environment.allowed)
        assertTrue(environment.isActive(true))
        assertFalse(environment.observationAvailable)
    }

    @Test fun diagnosticSeparatesReadFailureObserverFailureAndSystemRestriction() {
        assertEquals(PreviewMotionAvailability.NOT_RESUMED,
            observedPreviewMotionEnvironment(false, false, false).availability)
        assertEquals(PreviewMotionAvailability.READ_UNAVAILABLE,
            observedPreviewMotionEnvironment(false, true, true, readAvailable = false).availability)
        assertEquals(PreviewMotionAvailability.OBSERVATION_UNAVAILABLE,
            observedPreviewMotionEnvironment(true, true, false).availability)
        assertEquals(PreviewMotionAvailability.SYSTEM_RESTRICTED,
            observedPreviewMotionEnvironment(false, true, false).availability)
        assertEquals(PreviewMotionAvailability.AVAILABLE,
            observedPreviewMotionEnvironment(true, true, true).availability)
    }

    @Test fun diagnosticStatusDoesNotChangeRequestOrMotionPolicy() {
        val missing = observedPreviewMotionEnvironment(false, true, false, readAvailable = false)
        val restricted = observedPreviewMotionEnvironment(false, true, true)
        val paused = restricted.copy(resumed = false)
        assertFalse(missing.isActive(true))
        assertFalse(missing.shouldClearRequest())
        assertFalse(restricted.isActive(true))
        assertTrue(restricted.shouldClearRequest())
        assertFalse(paused.isActive(true))
        assertFalse(paused.shouldClearRequest())
    }

    @Test fun observedPreferenceAndLifecycleMustBothAllowMotion() {
        for (allowed in listOf(false, true)) {
            for (resumed in listOf(false, true)) {
                for (observed in listOf(false, true)) {
                    assertEquals(allowed && resumed,
                        observedPreviewMotionEnvironment(allowed, resumed, observed).isActive(true))
                }
            }
        }
    }
    @Test fun failedReadIsNotConfirmedSystemRestriction() {
        val unknown = observedPreviewMotionEnvironment(false, true, false, readAvailable = false)
        assertFalse(unknown.isActive(true))
        assertFalse(unknown.shouldClearRequest())
        assertFalse(unknown.readAvailable)
        assertTrue(unknown.copy(allowed = true, readAvailable = true).isActive(true))
        assertTrue(observedPreviewMotionEnvironment(false, true, false).shouldClearRequest())
    }
    @Test fun readFailureIsReportedOnceAndRecoveryIsNotAnError() {
        val log = DiagnosticBuffer()
        log.setLevel(DiagnosticLevel.DEBUG)
        recordPreviewMotionReadTransition(PreviewMotionAvailability.NOT_RESUMED,
            PreviewMotionAvailability.READ_UNAVAILABLE, log)
        repeat(5) {
            recordPreviewMotionReadTransition(PreviewMotionAvailability.READ_UNAVAILABLE,
                PreviewMotionAvailability.READ_UNAVAILABLE, log)
        }
        recordPreviewMotionReadTransition(PreviewMotionAvailability.READ_UNAVAILABLE,
            PreviewMotionAvailability.SYSTEM_RESTRICTED, log)
        recordPreviewMotionReadTransition(PreviewMotionAvailability.SYSTEM_RESTRICTED,
            PreviewMotionAvailability.AVAILABLE, log)
        val events = log.state.value.events
        assertEquals(2, events.size)
        assertEquals(DiagnosticLevel.ERROR, events[0].level)
        assertEquals(DiagnosticError.CONFIGURATION, events[0].error)
        assertEquals(DiagnosticLevel.DEBUG, events[1].level)
        assertEquals(DiagnosticOutcome.OK, events[1].outcome)
    }

    @Test fun observerFailureIsDebugOnlyAndDoesNotDisableMotion() {
        val log = DiagnosticBuffer()
        recordPreviewMotionObserverRegistration(false, log)
        assertTrue(log.state.value.events.isEmpty())
        log.setLevel(DiagnosticLevel.DEBUG)
        recordPreviewMotionObserverRegistration(false, log)
        val event = log.state.value.events.single()
        assertEquals(DiagnosticStage.MOTION_OBSERVER_REGISTRATION, event.stage)
        assertEquals(DiagnosticLevel.DEBUG, event.level)
        assertEquals(DiagnosticOutcome.ERROR, event.outcome)
        assertTrue(observedPreviewMotionEnvironment(true, true, false).isActive(true))
    }
}
