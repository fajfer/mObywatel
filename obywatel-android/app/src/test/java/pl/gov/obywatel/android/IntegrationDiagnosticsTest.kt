// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Protocol
import okhttp3.ResponseBody.Companion.toResponseBody

class IntegrationDiagnosticsTest {
    @Test fun responseMetadataIsRecordedWithoutSecretsOrNetworkAccess() {
        val log = DiagnosticBuffer()
        log.setLevel(DiagnosticLevel.VERBOSE)
        val client = OkHttpClient.Builder()
            .addInterceptor(IntegrationDiagnosticInterceptor(DiagnosticComponent.NEXTCLOUD, log))
            .addInterceptor { chain ->
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(401).message("synthetic-secret-response")
                    .body("synthetic-secret-body".toResponseBody()).build()
            }.build()
        client.newCall(Request.Builder().url("https://example.invalid/synthetic-secret-path")
            .header("Authorization", "synthetic-secret-token").build()).execute().use {
            assertEquals(401, it.code)
        }
        val events = log.state.value.events
        assertEquals(listOf(DiagnosticOutcome.START, DiagnosticOutcome.ERROR), events.map { it.outcome })
        assertEquals(401, events.last().httpStatus)
        assertNotNull(events.first().operationId)
        assertEquals(events.first().operationId, events.last().operationId)
        assertFalse(log.report().contains("synthetic-secret"))
    }

    @Test fun successfulResponseIsUnchangedAndDebugRecordsResult() {
        val log = DiagnosticBuffer()
        log.setLevel(DiagnosticLevel.DEBUG)
        val client = OkHttpClient.Builder()
            .addInterceptor(IntegrationDiagnosticInterceptor(DiagnosticComponent.CARDDAV, log))
            .addInterceptor { chain ->
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(207).message("Multi-Status").body("fixture".toResponseBody()).build()
            }.build()
        client.newCall(Request.Builder().url("https://example.invalid/").build()).execute().use {
            assertEquals(207, it.code)
            assertEquals("fixture", it.body!!.string())
        }
        assertEquals(DiagnosticOutcome.OK, log.state.value.events.single().outcome)
        assertEquals(207, log.state.value.events.single().httpStatus)
    }

    @Test fun transportFailuresPreserveExceptionAndNeverRenderItsMessage() {
        val failures = listOf(
            javax.net.ssl.SSLHandshakeException("fixture-secret-tls") to DiagnosticError.TLS,
            java.net.UnknownHostException("fixture-secret-dns") to DiagnosticError.DNS,
            java.net.SocketTimeoutException("fixture-secret-timeout") to DiagnosticError.TIMEOUT
        )
        for ((failure, category) in failures) {
            val log = DiagnosticBuffer()
            log.setLevel(DiagnosticLevel.VERBOSE)
            val client = OkHttpClient.Builder()
                .addInterceptor(IntegrationDiagnosticInterceptor(DiagnosticComponent.NEXTCLOUD, log))
                .addInterceptor { throw failure }.build()
            val observed = runCatching {
                client.newCall(Request.Builder().url("https://example.invalid/").build()).execute().close()
            }.exceptionOrNull()
            assertSame(failure, observed)
            val events = log.state.value.events
            assertEquals(listOf(DiagnosticOutcome.START, DiagnosticOutcome.ERROR), events.map { it.outcome })
            assertEquals(category, events.last().error)
            assertNotNull(events.first().operationId)
            assertEquals(events.first().operationId, events.last().operationId)
            assertNull(events.last().httpStatus)
            assertFalse(log.report().contains("fixture-secret"))
        }
    }

    @Test fun independentCallsHaveDistinctOperationIds() {
        val log = DiagnosticBuffer()
        log.setLevel(DiagnosticLevel.VERBOSE)
        val client = OkHttpClient.Builder()
            .addInterceptor(IntegrationDiagnosticInterceptor(DiagnosticComponent.CARDDAV, log))
            .addInterceptor { chain ->
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(200).message("OK").body("fixture".toResponseBody()).build()
            }.build()
        repeat(2) {
            client.newCall(Request.Builder().url("https://example.invalid/").build()).execute().close()
        }
        val groups = log.state.value.events.groupBy { it.operationId }
        assertEquals(2, groups.size)
        assertFalse(groups.containsKey(null))
        groups.values.forEach { events ->
            assertEquals(listOf(DiagnosticOutcome.START, DiagnosticOutcome.OK), events.map { it.outcome })
            assertEquals(200, events.last().httpStatus)
        }
    }

    @Test fun disabledLoggingDoesNotAlterResponseOrAccumulateEvents() {
        val log = DiagnosticBuffer()
        log.setLevel(DiagnosticLevel.OFF)
        val client = OkHttpClient.Builder()
            .addInterceptor(IntegrationDiagnosticInterceptor(DiagnosticComponent.CARDDAV, log))
            .addInterceptor { chain ->
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(503).message("Unavailable").body("fixture".toResponseBody()).build()
            }.build()
        client.newCall(Request.Builder().url("https://example.invalid/").build()).execute().use {
            assertEquals(503, it.code)
        }
        assertTrue(log.state.value.events.isEmpty())
    }
}
