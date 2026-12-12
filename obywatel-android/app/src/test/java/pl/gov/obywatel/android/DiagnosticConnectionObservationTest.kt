// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticConnectionObservationTest {
    @Test fun previousObservationUsesIdentityNotEquality() {
        data class EqualValue(val value: Int)
        val tracker = DiagnosticConnectionObservation()
        val first = EqualValue(1)
        val second = EqualValue(1)
        assertFalse(tracker.previouslyObserved(first))
        assertFalse(tracker.previouslyObserved(second))
        assertTrue(tracker.previouslyObserved(first))
        assertTrue(tracker.previouslyObserved(second))
    }

    @Test fun boundedHistoryForgetsOldConnectionsWithoutClaimingTheyAreNew() {
        val tracker = DiagnosticConnectionObservation(2)
        val first = Any()
        val second = Any()
        val third = Any()
        assertFalse(tracker.previouslyObserved(first))
        assertFalse(tracker.previouslyObserved(second))
        assertFalse(tracker.previouslyObserved(third))
        assertFalse(tracker.previouslyObserved(first))
        assertTrue(tracker.previouslyObserved(first))
    }

    @Test fun noConnectMeasurementDoesNotProveReuse() {
        assertEquals(DiagnosticStage.HTTP_CONNECTION_ORIGIN_UNOBSERVED,
            diagnosticConnectionStage(false, false))
        assertEquals(DiagnosticStage.HTTP_CONNECTION_CONNECT_OBSERVED,
            diagnosticConnectionStage(false, true))
        assertEquals(DiagnosticStage.HTTP_CONNECTION_PREVIOUSLY_OBSERVED,
            diagnosticConnectionStage(true, false))
        assertEquals(DiagnosticStage.HTTP_CONNECTION_PREVIOUSLY_OBSERVED,
            diagnosticConnectionStage(true, true))
    }
}
