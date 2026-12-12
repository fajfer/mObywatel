// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.util.concurrent.CancellationException
import java.util.concurrent.atomic.AtomicBoolean
import pl.gov.obywatel.android.network.tor.TorState

internal fun communicationHttpError(code: Int): DiagnosticError? = when (code) {
    in 200..399 -> null
    401 -> DiagnosticError.AUTHENTICATION
    403 -> DiagnosticError.PERMISSION
    409, 412 -> DiagnosticError.CONFLICT
    429 -> DiagnosticError.RATE_LIMIT
    in 500..599 -> DiagnosticError.SERVER
    else -> DiagnosticError.HTTP_STATUS
}

/** Logs only enumerated metadata and durations; never reads return values or raw exceptions. */
internal class CommunicationObservation(
    private val component: DiagnosticComponent,
    private val protocol: DiagnosticProtocol,
    private val stage: DiagnosticStage,
    private val log: DiagnosticBuffer = AppDiagnostics.log
) {
    private val started = System.nanoTime()
    private val operation = DiagnosticOperationIds.next()
    private val finished = AtomicBoolean(false)
    init { log.record(DiagnosticLevel.VERBOSE, component, protocol, stage, DiagnosticOutcome.START, operationId = operation) }
    private fun elapsed() = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(0)
    fun success() = finish(DiagnosticOutcome.OK, DiagnosticLevel.DEBUG)
    fun successWithLlmMetrics(metrics: DiagnosticLlmMetrics) =
        finish(DiagnosticOutcome.OK, DiagnosticLevel.DEBUG, llmMetrics = metrics)
    fun failure(error: DiagnosticError = DiagnosticError.OTHER) =
        finish(DiagnosticOutcome.ERROR, DiagnosticLevel.ERROR, error)
    fun failed(failure: Throwable) {
        if (failure is CancellationException || failure is InterruptedException)
            finish(DiagnosticOutcome.CANCELLED, DiagnosticLevel.DEBUG)
        else this.failure(diagnosticError(failure))
    }
    private fun finish(outcome: DiagnosticOutcome, level: DiagnosticLevel, error: DiagnosticError? = null,
        llmMetrics: DiagnosticLlmMetrics? = null) {
        if (!finished.compareAndSet(false, true)) return
        log.record(level, component, protocol, stage, outcome, elapsedMillis = elapsed(), error = error, operationId = operation,
            llmMetrics = llmMetrics)
    }
}

internal inline fun <T> observeCommunication(
    component: DiagnosticComponent, protocol: DiagnosticProtocol, stage: DiagnosticStage,
    log: DiagnosticBuffer = AppDiagnostics.log, block: () -> T
): T {
    val observation = CommunicationObservation(component, protocol, stage, log)
    try {
        val result = block()
        observation.success()
        return result
    } catch (failure: Exception) {
        observation.failed(failure)
        throw failure
    }
}

internal fun recordTorDiagnostic(state: TorState, log: DiagnosticBuffer = AppDiagnostics.log) {
    val stage = when (state) {
        TorState.STARTING -> DiagnosticStage.TOR_START
        TorState.BOOTSTRAPPING -> DiagnosticStage.TOR_BOOTSTRAP
        TorState.READY -> DiagnosticStage.TOR_READY
        TorState.STOPPING, TorState.STOPPED -> DiagnosticStage.TOR_STOP
        TorState.FAILED -> DiagnosticStage.TOR_RUNTIME
    }
    val outcome = when (state) {
        TorState.STARTING, TorState.BOOTSTRAPPING, TorState.STOPPING -> DiagnosticOutcome.START
        TorState.READY, TorState.STOPPED -> DiagnosticOutcome.OK
        TorState.FAILED -> DiagnosticOutcome.ERROR
    }
    val level = when (outcome) {
        DiagnosticOutcome.START -> DiagnosticLevel.VERBOSE
        DiagnosticOutcome.OK -> DiagnosticLevel.DEBUG
        DiagnosticOutcome.ERROR -> DiagnosticLevel.ERROR
        DiagnosticOutcome.CANCELLED -> DiagnosticLevel.DEBUG
    }
    log.record(level, DiagnosticComponent.TOR, DiagnosticProtocol.LOCAL, stage, outcome,
        error = if (state == TorState.FAILED) DiagnosticError.SERVICE_UNAVAILABLE else null)
}


/** Parsing happens only after a response was obtained; log protocol failures rather
 * than blaming credentials. Never include the rejected payload or exception text. */
internal fun <T> observeServicePayload(
    component: DiagnosticComponent,
    log: DiagnosticBuffer = AppDiagnostics.log,
    block: () -> T
): T {
    val observation = CommunicationObservation(component, DiagnosticProtocol.HTTPS,
        DiagnosticStage.API_PAYLOAD_VALIDATION, log)
    return try {
        block().also { observation.success() }
    } catch (failure: Exception) {
        if (failure is CancellationException || failure is InterruptedException)
            observation.failed(failure)
        else observation.failure(DiagnosticError.PROTOCOL)
        throw failure
    }
}
