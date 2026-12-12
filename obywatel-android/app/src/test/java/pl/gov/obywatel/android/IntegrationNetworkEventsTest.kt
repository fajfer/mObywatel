// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.UnknownHostException
import java.net.InetAddress

class IntegrationNetworkEventsTest {
    @Test fun dnsFailureIsSeparatedAndPrivateDetailsNeverRecorded() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.VERBOSE) }
        val call = OkHttpClient().newCall(Request.Builder().url("https://private.example.invalid/secret").build())
        val listener = IntegrationNetworkEvents(DiagnosticComponent.NEXTCLOUD, log)
        listener.callStart(call)
        listener.dnsStart(call, "private.example.invalid")
        listener.callFailed(call, UnknownHostException("private.example.invalid"))
        val events = log.state.value.events
        assertEquals(listOf(DiagnosticStage.HTTP_TRANSPORT, DiagnosticStage.DNS_LOOKUP,
            DiagnosticStage.DNS_LOOKUP, DiagnosticStage.HTTP_TRANSPORT), events.map { it.stage })
        assertEquals(DiagnosticError.DNS, events[2].error)
        assertEquals(1, events.map { it.operationId }.distinct().size)
        assertNotNull(events.first().operationId)
        assertFalse(log.report().contains("private"))
        assertFalse(log.report().contains("secret"))
    }

    @Test fun tlsFailureDoesNotRewriteCompletedTcpStage() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val call = OkHttpClient().newCall(Request.Builder().url("https://example.invalid").build())
        val listener = IntegrationNetworkEvents(DiagnosticComponent.CARDDAV, log)
        val address = java.net.InetSocketAddress(InetAddress.getLoopbackAddress(), 443)
        listener.callStart(call)
        listener.connectStart(call, address, java.net.Proxy.NO_PROXY)
        listener.secureConnectStart(call)
        val error = javax.net.ssl.SSLHandshakeException("secret certificate")
        listener.connectFailed(call, address, java.net.Proxy.NO_PROXY, null, error)
        listener.callFailed(call, error)
        assertEquals(DiagnosticOutcome.OK, log.state.value.events.first { it.stage == DiagnosticStage.TCP_CONNECT }.outcome)
        assertEquals(DiagnosticError.TLS, log.state.value.events.first { it.stage == DiagnosticStage.TLS_HANDSHAKE }.error)
        assertFalse(log.report().contains("secret"))
    }

    @Test fun cancelledCallIsNotAnAuthenticationOrNetworkError() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val call = OkHttpClient().newCall(Request.Builder().url("https://example.invalid").build())
        val listener = IntegrationNetworkEvents(DiagnosticComponent.MOODLE, log)
        listener.callStart(call)
        call.cancel()
        listener.callFailed(call, java.io.IOException("private"))
        val event = log.state.value.events.single()
        assertEquals(DiagnosticOutcome.CANCELLED, event.outcome)
        assertNull(event.error)
    }

    @Test fun disabledLoggingDoesNotAccumulateEvents() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.OFF) }
        val call = OkHttpClient().newCall(Request.Builder().url("https://example.invalid").build())
        val listener = IntegrationNetworkEvents(DiagnosticComponent.JOOMLA, log)
        listener.callStart(call)
        listener.callEnd(call)
        assertTrue(log.state.value.events.isEmpty())
    }
}
