// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticNetworkMonitorTest {
    @Test fun reportsStableTypedTransportLabelsOnly() {
        val observation = DiagnosticNetworkSnapshot(DiagnosticNetworkAvailability.VALIDATED,
            setOf(DiagnosticNetworkTransport.WIFI, DiagnosticNetworkTransport.VPN))
        assertEquals("network=VALIDATED transport=VPN,WIFI", observation.reportFields())
        assertEquals("network=UNKNOWN transport=NONE",
            DiagnosticNetworkSnapshot(DiagnosticNetworkAvailability.UNKNOWN).reportFields())
    }

    @Test fun transportChangesDifferFromAvailabilityChanges() {
        val wifi = DiagnosticNetworkSnapshot(DiagnosticNetworkAvailability.VALIDATED,
            setOf(DiagnosticNetworkTransport.WIFI))
        val cellular = wifi.copy(transports = setOf(DiagnosticNetworkTransport.CELLULAR))
        assertEquals(DiagnosticStage.NETWORK_OBSERVATION, diagnosticNetworkStage(null, wifi))
        assertEquals(DiagnosticStage.NETWORK_OBSERVATION,
            diagnosticNetworkStage(wifi, wifi.copy(availability = DiagnosticNetworkAvailability.UNVALIDATED)))
        assertEquals(DiagnosticStage.NETWORK_TRANSPORT_CHANGE, diagnosticNetworkStage(wifi, cellular))
    }

    @Test fun networkMetadataIsCopiedAndDeveloperLevelControlsRecording() {
        val log = DiagnosticBuffer()
        val transports = mutableSetOf(DiagnosticNetworkTransport.WIFI)
        val observation = DiagnosticNetworkSnapshot(DiagnosticNetworkAvailability.VALIDATED, transports)
        fun record() = log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.APP,
            DiagnosticProtocol.LOCAL, DiagnosticStage.NETWORK_OBSERVATION, DiagnosticOutcome.OK,
            network = observation)
        record()
        assertTrue(log.state.value.events.isEmpty())
        log.setLevel(DiagnosticLevel.DEBUG)
        record()
        transports.clear()
        val event = log.state.value.notificationEvents.single()
        assertEquals(setOf(DiagnosticNetworkTransport.WIFI), event.network?.transports)
        assertTrue(event.reportLine().endsWith("network=VALIDATED transport=WIFI"))
        assertNull(event.error)
    }
}
