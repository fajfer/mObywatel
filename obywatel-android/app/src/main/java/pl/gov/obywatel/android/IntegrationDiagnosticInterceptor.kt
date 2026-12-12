// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import okhttp3.Interceptor
import okhttp3.Response

/** Observe transport metadata only. Never inspect request/response headers, URL or body. */
internal class IntegrationDiagnosticInterceptor(
    private val component: DiagnosticComponent,
    private val log: DiagnosticBuffer = AppDiagnostics.log,
    private val protocol: DiagnosticProtocol = DiagnosticProtocol.HTTPS
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val operation = DiagnosticOperationIds.next()
        val start = System.nanoTime()
        fun elapsed() = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(0)
        log.record(DiagnosticLevel.VERBOSE, component, protocol,
            DiagnosticStage.HTTP_REQUEST, DiagnosticOutcome.START, operationId = operation)
        return try {
            val response = chain.proceed(chain.request())
            log.record(
                if (response.code in 200..399) DiagnosticLevel.DEBUG else DiagnosticLevel.ERROR,
                component, protocol, DiagnosticStage.HTTP_REQUEST,
                if (response.code in 200..399) DiagnosticOutcome.OK else DiagnosticOutcome.ERROR,
                elapsedMillis = elapsed(),
                error = communicationHttpError(response.code),
                httpStatus = response.code,
                operationId = operation
            )
            response
        } catch (failure: Exception) {
            val cancelled = chain.call().isCanceled()
            log.record(if (cancelled) DiagnosticLevel.DEBUG else DiagnosticLevel.ERROR,
                component, protocol, DiagnosticStage.HTTP_REQUEST,
                if (cancelled) DiagnosticOutcome.CANCELLED else DiagnosticOutcome.ERROR,
                elapsedMillis = elapsed(), error = if (cancelled) null else diagnosticError(failure),
                operationId = operation)
            throw failure
        }
    }
}
