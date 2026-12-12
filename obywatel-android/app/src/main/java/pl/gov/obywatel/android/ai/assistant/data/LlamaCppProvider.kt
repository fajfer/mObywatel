// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.assistant.data

import java.nio.charset.CharacterCodingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import pl.gov.obywatel.android.AppDiagnostics
import pl.gov.obywatel.android.CommunicationObservation
import pl.gov.obywatel.android.DiagnosticBuffer
import pl.gov.obywatel.android.DiagnosticComponent
import pl.gov.obywatel.android.DiagnosticError
import pl.gov.obywatel.android.DiagnosticLlmMetrics
import pl.gov.obywatel.android.DiagnosticProtocol
import pl.gov.obywatel.android.DiagnosticStage
import pl.gov.obywatel.android.ai.assistant.domain.*
import pl.gov.obywatel.android.ai.catalog.ModelManifestException

/**
 * One CPU inference at a time. Each request owns its model, context and sampler;
 * all native memory is released before another request can be admitted.
 * No endpoint, downloader or remote fallback exists in this adapter.
 */
internal class LlamaCppProvider(
    private val models: LlamaModelSource,
    private val bridgeFactory: () -> LlamaBridge = { LlamaJniBridge },
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val contextTokens: Int = 2_048,
    private val threads: Int = Runtime.getRuntime().availableProcessors().coerceIn(1, 4),
    private val diagnosticLog: DiagnosticBuffer = AppDiagnostics.log
) : LlmProvider {
    override val providerId: String = "llama.cpp-1.1.1-cpu"
    override val capabilities = LlmProviderCapabilities(
        LlmExecutionLocation.LOCAL, supportsStreaming = true,
        supportsToolCallProposals = false, maxContextTokens = contextTokens
    )
    private val gate = Any()
    private var active: Operation? = null
    private var released = false

    init {
        require(contextTokens in 128..4_096)
        require(threads in 1..8)
    }

    override fun generate(request: LlmRequest): Flow<LlmEvent> = callbackFlow {
        val snapshot = try {
            observePhase(DiagnosticStage.LLM_REQUEST_VALIDATION) { snapshot(request) }
        } catch (_: IllegalArgumentException) {
            send(LlmEvent.Failed(request.requestId, LlmFailure(LlmFailureCode.INVALID_REQUEST, false)))
            close()
            return@callbackFlow
        }
        val operation = Operation(snapshot.requestId) { this@callbackFlow.cancel(it) }
        val admission = CommunicationObservation(DiagnosticComponent.AI, DiagnosticProtocol.LOCAL,
            DiagnosticStage.LLM_ADMISSION, diagnosticLog)
        val rejection = synchronized(gate) {
            when {
                released -> LlmFailureCode.MODEL_UNAVAILABLE
                active != null -> LlmFailureCode.RESOURCE_EXHAUSTED
                else -> { active = operation; null }
            }
        }
        if (rejection != null) {
            admission.failure(if (rejection == LlmFailureCode.RESOURCE_EXHAUSTED) DiagnosticError.CONFLICT else DiagnosticError.SERVICE_UNAVAILABLE)
            send(LlmEvent.Failed(snapshot.requestId, LlmFailure(rejection,
                rejection == LlmFailureCode.RESOURCE_EXHAUSTED)))
            close()
            return@callbackFlow
        }
        admission.success()
        val worker = launch(dispatcher) {
            try {
                operation.checkActive()
                val model = observePhase(DiagnosticStage.LLM_MODEL_RESOLVE) {
                    models.resolve(snapshot.modelId).also {
                        currentCoroutineContext().ensureActive()
                        operation.checkActive()
                        it.assertCurrent()
                    }
                }
                val (bridge, handle) = observePhase(DiagnosticStage.LLM_NATIVE_INIT) {
                    val native = bridgeFactory()
                    val id = native.create(contextTokens, threads)
                    check(id != 0L) { "Nie utworzono sesji modelu." }
                    operation.attach(native, id)
                    native to id
                }
                operation.checkActive()
                send(LlmEvent.Started(snapshot.requestId))
                observePhase(DiagnosticStage.LLM_MODEL_LOAD) {
                    bridge.load(handle, model.file.absolutePath.toByteArray(Charsets.UTF_8))
                    currentCoroutineContext().ensureActive()
                    operation.checkActive()
                    model.assertCurrent()
                }
                val inputTokens = observePhase(DiagnosticStage.LLM_CONTEXT_PREPARE) {
                    val count = bridge.prepare(
                    handle,
                    snapshot.messages.map { it.role.name.lowercase(java.util.Locale.ROOT) }.toTypedArray(),
                    snapshot.messages.map { message ->
                        message.content.joinToString("\n") { (it as LlmContentPart.PlainText).text }
                            .toByteArray(Charsets.UTF_8)
                    }.toTypedArray(),
                    snapshot.maxOutputTokens, snapshot.temperature, snapshot.topP
                )
                    require(count > 0 && count <= contextTokens - snapshot.maxOutputTokens)
                    count
                }
                observePhase(DiagnosticStage.LLM_TOKEN_GENERATION) {
                val generationStart = System.nanoTime()
                fun generationElapsed() = ((System.nanoTime() - generationStart) / 1_000_000L).coerceAtLeast(0)
                var firstTokenMillis: Long? = null
                val text = LlamaStreamText(snapshot.stopSequences)
                var outputTokens = 0
                var reason = LlmFinishReason.LENGTH
                while (outputTokens < snapshot.maxOutputTokens) {
                    currentCoroutineContext().ensureActive()
                    operation.checkActive()
                    val piece = bridge.next(handle)
                    currentCoroutineContext().ensureActive()
                    operation.checkActive()
                    // A key, checkpoint or active model can change while native
                    // code computes the next token. Recheck before publishing it.
                    model.assertCurrent()
                    if (piece == null) { reason = LlmFinishReason.STOP; break }
                    if (outputTokens == 0) firstTokenMillis = generationElapsed()
                    outputTokens++
                    val delta = text.append(piece)
                    if (delta.isNotEmpty()) send(LlmEvent.TextDelta(snapshot.requestId, delta))
                    if (text.stopped) { reason = LlmFinishReason.STOP; break }
                }
                val tail = text.finish()
                if (tail.isNotEmpty()) {
                    model.assertCurrent()
                    send(LlmEvent.TextDelta(snapshot.requestId, tail))
                }
                currentCoroutineContext().ensureActive()
                operation.checkActive()
                model.assertCurrent()
                val metrics = DiagnosticLlmMetrics(outputTokens, generationElapsed(), firstTokenMillis)
                send(LlmEvent.Usage(snapshot.requestId, inputTokens, outputTokens))
                model.assertCurrent()
                send(LlmEvent.Completed(snapshot.requestId, reason))
                metrics
                }
            } catch (cancelled: CancellationException) {
                operation.cancel()
                throw cancelled
            } catch (failure: Exception) {
                currentCoroutineContext().ensureActive()
                operation.checkActive()
                val code = when (failure) {
                    is LlamaModelUnavailableException -> LlmFailureCode.MODEL_UNAVAILABLE
                    is ModelManifestException -> LlmFailureCode.MODEL_UNAVAILABLE
                    is LlamaDeviceIncompatibleException -> LlmFailureCode.INCOMPATIBLE_DEVICE
                    is LlamaOutputLimitException -> LlmFailureCode.RESOURCE_EXHAUSTED
                    is CharacterCodingException -> LlmFailureCode.RUNTIME_FAILURE
                    is IllegalArgumentException -> LlmFailureCode.INVALID_REQUEST
                    else -> LlmFailureCode.RUNTIME_FAILURE
                }
                send(LlmEvent.Failed(snapshot.requestId, LlmFailure(code, false)))
            } catch (_: LinkageError) {
                currentCoroutineContext().ensureActive()
                operation.checkActive()
                send(LlmEvent.Failed(snapshot.requestId,
                    LlmFailure(LlmFailureCode.INCOMPATIBLE_DEVICE, false)))
            } catch (_: OutOfMemoryError) {
                currentCoroutineContext().ensureActive()
                operation.checkActive()
                send(LlmEvent.Failed(snapshot.requestId,
                    LlmFailure(LlmFailureCode.RESOURCE_EXHAUSTED, false)))
            } finally {
                operation.closeNative { close -> observePhase(DiagnosticStage.LLM_NATIVE_RELEASE) { close() } }
            }
        }
        // Also runs when cancellation wins before the dispatched worker starts.
        worker.invokeOnCompletion { cause ->
            synchronized(gate) { if (active === operation) active = null }
            operation.done.complete(Unit)
            close(cause)
        }
        awaitClose {
            operation.cancelNative()
            worker.cancel()
        }
    }.buffer(0)

    override suspend fun cancel(requestId: String) {
        val operation = synchronized(gate) { active?.takeIf { it.requestId == requestId } }
        operation?.cancel()
    }

    override suspend fun release() {
        val operation = synchronized(gate) { released = true; active }
        operation?.cancel()
        operation?.done?.await()
    }

    // Do not observe individual tokens: one bounded phase per generation.
    // Preserve native exceptions and coroutine cancellation unchanged.
    private inline fun <T> observePhase(stage: DiagnosticStage, block: () -> T): T {
        val observation = CommunicationObservation(DiagnosticComponent.AI, DiagnosticProtocol.LOCAL, stage, diagnosticLog)
        try {
            return block().also { result ->
                if (stage == DiagnosticStage.LLM_TOKEN_GENERATION && result is DiagnosticLlmMetrics)
                    observation.successWithLlmMetrics(result)
                else observation.success()
            }
        } catch (failure: CancellationException) {
            observation.failed(failure)
            throw failure
        } catch (failure: LlamaModelUnavailableException) {
            observation.failure(DiagnosticError.SERVICE_UNAVAILABLE)
            throw failure
        } catch (failure: ModelManifestException) {
            observation.failure(DiagnosticError.SERVICE_UNAVAILABLE)
            throw failure
        } catch (failure: LlamaDeviceIncompatibleException) {
            observation.failure(DiagnosticError.SERVICE_UNAVAILABLE)
            throw failure
        } catch (failure: LinkageError) {
            observation.failure(DiagnosticError.SERVICE_UNAVAILABLE)
            throw failure
        } catch (failure: OutOfMemoryError) {
            observation.failure(DiagnosticError.OTHER)
            throw failure
        } catch (failure: Exception) {
            observation.failed(failure)
            throw failure
        }
    }

    private fun snapshot(request: LlmRequest): LlmRequest {
        require(request.maxOutputTokens < contextTokens)
        require(request.messages.size <= LlmRequest.MAX_MESSAGES)
        var characters = 0L
        val messages = request.messages.map { message ->
            require(message.role != LlmMessageRole.TOOL)
            val parts = message.content.map { part ->
                require(part is LlmContentPart.PlainText) {
                    "Ten adapter obsługuje wyłącznie tekst rozmowy."
                }
                requireValidText(part.text)
                characters += part.text.length + 1L
                require(characters <= MAX_INPUT_UTF16)
                part.copy()
            }
            message.copy(content = parts)
        }
        val stops = request.stopSequences.toList()
        stops.forEach(::requireValidText)
        return request.copy(messages = messages, stopSequences = stops)
    }

    private fun requireValidText(text: String) {
        require('\u0000' !in text)
        var i = 0
        while (i < text.length) {
            val char = text[i++]
            if (char.isHighSurrogate()) require(i < text.length && text[i++].isLowSurrogate())
            else require(!char.isLowSurrogate())
        }
    }

    private class Operation(val requestId: String, private val cancelFlow: (CancellationException) -> Unit) {
        private val gate = Any()
        private var bridge: LlamaBridge? = null
        private var handle = 0L
        private var cancelled = false
        val done = CompletableDeferred<Unit>()

        fun attach(native: LlamaBridge, id: Long) = synchronized(gate) {
            bridge = native
            handle = id
            if (cancelled) native.cancel(id)
        }

        fun checkActive() = synchronized(gate) {
            if (cancelled) throw CancellationException("Generowanie anulowane.")
        }

        fun cancelNative() = synchronized(gate) {
            cancelled = true
            bridge?.cancel(handle)
        }

        fun cancel() {
            try { cancelNative() }
            finally { cancelFlow(CancellationException("Generowanie anulowane.")) }
        }

        fun closeNative(observe: (() -> Unit) -> Unit) {
            val native = synchronized(gate) {
                val current = bridge?.let { it to handle }
                bridge = null
                handle = 0L
                current
            }
            native?.let { (bridge, handle) -> observe { bridge.close(handle) } }
        }
    }

    companion object {
        const val MAX_INPUT_UTF16 = 131_072
    }
}
