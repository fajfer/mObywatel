// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import okhttp3.Call
import okhttp3.Connection
import okhttp3.EventListener
import okhttp3.Handshake
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response

/** Passive observation: no new requests, no changes to TLS or retry policy.
 * No host, IP, URL, headers, certificate, response body or byte counts recorded.
 * A pooled connection may have no DNS/TCP/TLS events. Transport OK is not authorization. */
internal class IntegrationNetworkEvents(
    private val component: DiagnosticComponent,
    private val log: DiagnosticBuffer = AppDiagnostics.log,
    private val connections: DiagnosticConnectionObservation = DiagnosticConnectionObservation()
) : EventListener() {
    private val operation = DiagnosticOperationIds.next()
    private val started = linkedMapOf<DiagnosticStage, Long>()
    private var connectCompleted = false
    private fun start(stage: DiagnosticStage) {
        synchronized(started) {
            if (started.containsKey(stage)) return
            started[stage] = System.nanoTime()
            log.record(DiagnosticLevel.VERBOSE, component, DiagnosticProtocol.HTTPS,
                stage, DiagnosticOutcome.START, operationId = operation)
        }
    }

    private fun end(stage: DiagnosticStage, call: Call, failure: IOException? = null) {
        synchronized(started) {
            val begin = started.remove(stage) ?: return
            val cancelled = failure != null && call.isCanceled()
            val outcome = when {
                cancelled -> DiagnosticOutcome.CANCELLED
                failure != null -> DiagnosticOutcome.ERROR
                else -> DiagnosticOutcome.OK
            }
            log.record(if (outcome == DiagnosticOutcome.ERROR) DiagnosticLevel.ERROR else DiagnosticLevel.DEBUG,
                component, DiagnosticProtocol.HTTPS, stage, outcome,
                elapsedMillis = ((System.nanoTime() - begin) / 1_000_000L).coerceAtLeast(0),
                error = if (cancelled) null else failure?.let(::diagnosticError), operationId = operation)
        }
    }

    override fun callStart(call: Call) = start(DiagnosticStage.HTTP_TRANSPORT)
    override fun dnsStart(call: Call, domainName: String) = start(DiagnosticStage.DNS_LOOKUP)
    override fun dnsEnd(call: Call, domainName: String, inetAddressList: List<InetAddress>) =
        end(DiagnosticStage.DNS_LOOKUP, call)
    override fun connectStart(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy) =
        start(DiagnosticStage.TCP_CONNECT)
    override fun secureConnectStart(call: Call) {
        end(DiagnosticStage.TCP_CONNECT, call)
        start(DiagnosticStage.TLS_HANDSHAKE)
    }
    override fun secureConnectEnd(call: Call, handshake: Handshake?) =
        end(DiagnosticStage.TLS_HANDSHAKE, call)
    override fun connectEnd(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy, protocol: Protocol?) =
        synchronized(started) {
            connectCompleted = true
            end(DiagnosticStage.TCP_CONNECT, call)
        }
    override fun connectFailed(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy,
        protocol: Protocol?, ioe: IOException) {
        end(DiagnosticStage.TLS_HANDSHAKE, call, ioe)
        end(DiagnosticStage.TCP_CONNECT, call, ioe)
    }
    override fun connectionAcquired(call: Call, connection: Connection) {
        synchronized(started) {
            val observed = connections.previouslyObserved(connection)
            log.record(DiagnosticLevel.DEBUG, component, DiagnosticProtocol.HTTPS,
                DiagnosticStage.HTTP_CONNECTION_ACQUIRED, DiagnosticOutcome.OK, operationId = operation)
            log.record(DiagnosticLevel.DEBUG, component, DiagnosticProtocol.HTTPS,
                diagnosticConnectionStage(observed, connectCompleted), DiagnosticOutcome.OK, operationId = operation)
            connectCompleted = false
        }
    }

    override fun requestHeadersStart(call: Call) = start(DiagnosticStage.HTTP_REQUEST_HEADERS)
    override fun requestHeadersEnd(call: Call, request: Request) = end(DiagnosticStage.HTTP_REQUEST_HEADERS, call)
    override fun requestBodyStart(call: Call) = start(DiagnosticStage.HTTP_REQUEST_BODY)
    override fun requestBodyEnd(call: Call, byteCount: Long) = end(DiagnosticStage.HTTP_REQUEST_BODY, call)
    override fun requestFailed(call: Call, ioe: IOException) {
        end(DiagnosticStage.HTTP_REQUEST_HEADERS, call, ioe)
        end(DiagnosticStage.HTTP_REQUEST_BODY, call, ioe)
    }
    override fun responseHeadersStart(call: Call) = start(DiagnosticStage.HTTP_RESPONSE_HEADERS)
    override fun responseHeadersEnd(call: Call, response: Response) = end(DiagnosticStage.HTTP_RESPONSE_HEADERS, call)
    override fun responseBodyStart(call: Call) = start(DiagnosticStage.HTTP_RESPONSE_BODY)
    override fun responseBodyEnd(call: Call, byteCount: Long) = end(DiagnosticStage.HTTP_RESPONSE_BODY, call)
    override fun responseFailed(call: Call, ioe: IOException) {
        end(DiagnosticStage.HTTP_RESPONSE_HEADERS, call, ioe)
        end(DiagnosticStage.HTTP_RESPONSE_BODY, call, ioe)
    }
    override fun callEnd(call: Call) = end(DiagnosticStage.HTTP_TRANSPORT, call)
    override fun callFailed(call: Call, ioe: IOException) {
        synchronized(started) {
            started.keys.filter { it != DiagnosticStage.HTTP_TRANSPORT }.forEach { end(it, call, ioe) }
            end(DiagnosticStage.HTTP_TRANSPORT, call, ioe)
        }
    }

    companion object {
        fun factory(component: DiagnosticComponent, log: DiagnosticBuffer = AppDiagnostics.log): Factory {
            val connections = DiagnosticConnectionObservation()
            return Factory { IntegrationNetworkEvents(component, log, connections) }
        }
    }
}
