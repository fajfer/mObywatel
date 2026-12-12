// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android.ai.assistant.data

import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.toList
import org.junit.Assert.*
import org.junit.Test
import pl.gov.obywatel.android.DiagnosticBuffer
import pl.gov.obywatel.android.DiagnosticLevel
import pl.gov.obywatel.android.DiagnosticOutcome
import pl.gov.obywatel.android.DiagnosticStage
import pl.gov.obywatel.android.ai.assistant.domain.*

class LlamaCppProviderTest {
    @Test fun streamsUtf8AndStopsAcrossTokenBoundariesWithoutLeakingStopText() = runBlocking {
        val value = "Zażółć 😀<END>nie pokazuj".toByteArray()
        val bridge = FakeBridge(value.map { byteArrayOf(it) })
        val provider = provider(bridge)
        val events = provider.generate(request(stops = listOf("<END>"), limit = 100)).toList()
        assertEquals("Zażółć 😀", events.filterIsInstance<LlmEvent.TextDelta>().joinToString("") { it.text })
        assertTrue(events.first() is LlmEvent.Started)
        assertEquals(LlmFinishReason.STOP, (events.last() as LlmEvent.Completed).reason)
        assertEquals(1, events.count { it is LlmEvent.Completed || it is LlmEvent.Failed })
        assertTrue(bridge.reads < value.size)
        assertEquals(1, bridge.closed.get())
        assertEquals(LlmExecutionLocation.LOCAL, provider.capabilities.executionLocation)
        assertFalse(provider.capabilities.supportsToolCallProposals)
    }

    @Test fun diagnosticPhasesAreBoundedAndDoNotExposeTextOrPaths() = runBlocking {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val bridge = FakeBridge(listOf("private-output".toByteArray()))
        val provider = LlamaCppProvider(source(), { bridge }, diagnosticLog = log)
        val events = provider.generate(request()).toList()
        assertTrue(events.last() is LlmEvent.Completed)
        assertEquals(listOf(DiagnosticStage.LLM_REQUEST_VALIDATION, DiagnosticStage.LLM_ADMISSION,
            DiagnosticStage.LLM_MODEL_RESOLVE, DiagnosticStage.LLM_NATIVE_INIT,
            DiagnosticStage.LLM_MODEL_LOAD, DiagnosticStage.LLM_CONTEXT_PREPARE,
            DiagnosticStage.LLM_TOKEN_GENERATION, DiagnosticStage.LLM_NATIVE_RELEASE),
            log.state.value.events.map { it.stage })
        assertTrue(log.state.value.events.all { it.outcome == DiagnosticOutcome.OK })
        val measurement = requireNotNull(log.state.value.events.single {
            it.stage == DiagnosticStage.LLM_TOKEN_GENERATION
        }.llmMetrics)
        assertEquals(1, measurement.outputTokens)
        assertNotNull(measurement.firstTokenMillis)
        assertTrue(requireNotNull(measurement.firstTokenMillis) <= measurement.generationMillis)
        assertFalse(log.report().contains("private-output"))
        assertFalse(log.report().contains("synthetic.gguf"))
        assertFalse(log.report().contains("Synthetic test"))
    }

    @Test fun emptyGenerationHasNoFirstTokenMeasurement() = runBlocking {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val events = LlamaCppProvider(source(), { FakeBridge(emptyList()) }, diagnosticLog = log)
            .generate(request()).toList()
        assertTrue(events.last() is LlmEvent.Completed)
        val measurement = requireNotNull(log.state.value.events.single {
            it.stage == DiagnosticStage.LLM_TOKEN_GENERATION
        }.llmMetrics)
        assertEquals(0, measurement.outputTokens)
        assertNull(measurement.firstTokenMillis)
    }

    @Test fun diagnosticLoadFailureDoesNotClaimContextOrGeneration() = runBlocking {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        val bridge = object : FakeBridge(emptyList()) {
            override fun load(handle: Long, path: ByteArray) { error("private path") }
        }
        val events = LlamaCppProvider(source(), { bridge }, diagnosticLog = log).generate(request()).toList()
        assertTrue(events.last() is LlmEvent.Failed)
        val observed = log.state.value.events
        assertEquals(DiagnosticOutcome.ERROR, observed.single { it.stage == DiagnosticStage.LLM_MODEL_LOAD }.outcome)
        assertFalse(observed.any { it.stage == DiagnosticStage.LLM_CONTEXT_PREPARE || it.stage == DiagnosticStage.LLM_TOKEN_GENERATION })
        assertEquals(DiagnosticOutcome.OK, observed.last().outcome)
        assertEquals(DiagnosticStage.LLM_NATIVE_RELEASE, observed.last().stage)
        assertFalse(log.report().contains("private path"))
        assertEquals(1, bridge.closed.get())
    }

    @Test fun lengthLimitCountsEmptyTokensAndDoesNotReadOneExtra() = runBlocking {
        val bridge = FakeBridge(listOf("A".toByteArray(), byteArrayOf(), "B".toByteArray(), "C".toByteArray()))
        val events = provider(bridge).generate(request(limit = 3)).toList()
        assertEquals("AB", events.filterIsInstance<LlmEvent.TextDelta>().joinToString("") { it.text })
        assertEquals(3, bridge.reads)
        assertEquals(3, events.filterIsInstance<LlmEvent.Usage>().single().outputTokens)
        assertEquals(LlmFinishReason.LENGTH, (events.last() as LlmEvent.Completed).reason)
        assertEquals(1, bridge.closed.get())
    }

    @Test fun stopPrefixAtEndIsFlushedAndSplitEmojiRemainsWhole() = runBlocking {
        val bridge = FakeBridge("😀STO".toByteArray().map { byteArrayOf(it) })
        val events = provider(bridge).generate(request(stops = listOf("STOP"))).toList()
        val deltas = events.filterIsInstance<LlmEvent.TextDelta>()
        assertEquals("😀STO", deltas.joinToString("") { it.text })
        assertTrue(deltas.all { !it.text.first().isLowSurrogate() && !it.text.last().isHighSurrogate() })
    }

    @Test fun invalidUtf8EndsWithStructuredFailureAndReleasesNativeMemory() = runBlocking {
        val bridge = FakeBridge(listOf(byteArrayOf(0xf0.toByte(), 0x9f.toByte())))
        val events = provider(bridge).generate(request()).toList()
        assertEquals(LlmFailureCode.RUNTIME_FAILURE, (events.last() as LlmEvent.Failed).failure.code)
        assertFalse(events.any { it is LlmEvent.Completed })
        assertEquals(1, bridge.closed.get())
    }

    @Test fun rejectsUnsupportedTypedContentBeforeResolvingOrLoading() = runBlocking {
        var touched = false
        val provider = LlamaCppProvider(LlamaModelSource { touched = true; error("Unexpected resolver") },
            bridgeFactory = { touched = true; error("Unexpected native") })
        val withDocument = request().copy(messages = listOf(LlmMessage(LlmMessageRole.USER,
            listOf(LlmContentPart.UntrustedDocumentExcerpt("source", "Synthetic", "text", 0, 4)))))
        val events = provider.generate(withDocument).toList()
        assertEquals(LlmFailureCode.INVALID_REQUEST, (events.single() as LlmEvent.Failed).failure.code)
        assertFalse(touched)
    }

    @Test fun inputSizeAndMalformedUnicodeAreRejectedBeforeNativeLoad() = runBlocking {
        for (text in listOf("x".repeat(LlamaCppProvider.MAX_INPUT_UTF16 + 1), "bad\u0000text", "bad\uD800")) {
            val bridge = FakeBridge(emptyList())
            val events = provider(bridge).generate(request().copy(messages = listOf(LlmMessage(
                LlmMessageRole.USER, listOf(LlmContentPart.PlainText(text)))))).toList()
            assertEquals(LlmFailureCode.INVALID_REQUEST, (events.single() as LlmEvent.Failed).failure.code)
            assertEquals(0, bridge.created.get())
        }
    }

    @Test fun absentModelAndUnsupportedAbiDoNotStartInference() = runBlocking {
        val bridge = FakeBridge(emptyList())
        val missing = LlamaCppProvider(LlamaModelSource { throw LlamaModelUnavailableException() }, { bridge })
        assertEquals(LlmFailureCode.MODEL_UNAVAILABLE,
            (missing.generate(request()).toList().single() as LlmEvent.Failed).failure.code)
        assertEquals(0, bridge.created.get())
        val unsupported = LlamaCppProvider(source(), { throw UnsatisfiedLinkError("private path") })
        val events = unsupported.generate(request()).toList()
        assertEquals(LlmFailureCode.INCOMPATIBLE_DEVICE, (events.single() as LlmEvent.Failed).failure.code)
        assertFalse(events.toString().contains("private path"))
    }

    @Test fun runtimeFailureDoesNotExposePromptsOrPaths() = runBlocking {
        val bridge = object : FakeBridge(emptyList()) {
            override fun load(handle: Long, path: ByteArray) { error("secret prompt /private/model.gguf") }
        }
        val events = provider(bridge).generate(request()).toList()
        assertEquals(LlmFailureCode.RUNTIME_FAILURE, (events.last() as LlmEvent.Failed).failure.code)
        assertFalse(events.toString().contains("secret"))
        assertFalse(events.toString().contains("/private"))
        assertEquals(1, bridge.closed.get())
    }

    @Test fun collectorCancellationInterruptsBlockedNativeLoadAndEmitsNoLateResult() = runBlocking {
        val bridge = BlockingBridge()
        val events = CopyOnWriteArrayList<LlmEvent>()
        val provider = provider(bridge)
        val job = launch { provider.generate(request()).collect { events += it } }
        await(bridge.loading)
        withTimeout(5_000) { job.cancelAndJoin() }
        assertTrue(bridge.cancelled.get() > 0)
        assertEquals(1, bridge.closed.get())
        assertTrue(events.none { it is LlmEvent.TextDelta || it is LlmEvent.Completed || it is LlmEvent.Failed })
        provider.release()
    }

    @Test fun cancelIsScopedAndReleaseWaitsForNativeCleanup() = runBlocking {
        val bridge = BlockingBridge()
        val provider = provider(bridge)
        val job = launch { provider.generate(request()).collect() }
        await(bridge.loading)
        provider.cancel("different-request")
        assertEquals(0, bridge.cancelled.get())
        withTimeout(5_000) { provider.release(); job.join() }
        assertEquals(1, bridge.closed.get())
        assertEquals(LlmFailureCode.MODEL_UNAVAILABLE,
            (provider.generate(request()).toList().single() as LlmEvent.Failed).failure.code)
        provider.release()
        assertEquals(1, bridge.closed.get())
    }

    @Test fun secondRequestDoesNotTouchResourcesOwnedByFirst() = runBlocking {
        val bridge = BlockingBridge()
        val provider = provider(bridge)
        val job = launch { provider.generate(request()).collect() }
        await(bridge.loading)
        val events = provider.generate(request().copy(requestId = "second")).toList()
        val failure = (events.single() as LlmEvent.Failed).failure
        assertEquals(LlmFailureCode.RESOURCE_EXHAUSTED, failure.code)
        assertTrue(failure.retryable)
        assertEquals(1, bridge.created.get())
        assertEquals(0, bridge.closed.get())
        provider.cancel("request")
        withTimeout(5_000) { job.join() }
        assertEquals(1, bridge.closed.get())
    }

    @Test fun cancellationBeforeDispatchedWorkerStartsDoesNotLeaveProviderBusy() = runBlocking {
        val queued = java.util.concurrent.ConcurrentLinkedQueue<Runnable>()
        val dispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: kotlin.coroutines.CoroutineContext, block: Runnable) { queued.add(block) }
        }
        val bridge = FakeBridge(emptyList())
        val provider = LlamaCppProvider(source(), { bridge }, dispatcher)
        val job = launch { provider.generate(request()).collect() }
        withTimeout(5_000) { while (queued.isEmpty()) yield() }
        job.cancel()
        withTimeout(5_000) {
            while (!job.isCompleted) { queued.poll()?.run(); yield() }
        }
        assertEquals(0, bridge.created.get())
        withTimeout(5_000) { provider.release() }
    }

    @Test fun callerMutatingListsAfterStartCannotChangePreparedPromptOrStops() = runBlocking {
        val contents = mutableListOf<LlmContentPart>(LlmContentPart.PlainText("original"))
        val stops = mutableListOf("STOP")
        val loaded = CompletableDeferred<Unit>()
        val permit = CountDownLatch(1)
        var preparedPrompt: String? = null
        val bridge = object : FakeBridge(listOf("okSTOPsecret".toByteArray())) {
            override fun load(handle: Long, path: ByteArray) {
                loaded.complete(Unit)
                check(permit.await(5, TimeUnit.SECONDS))
            }
            override fun prepare(handle: Long, roles: Array<String>, contents: Array<ByteArray>,
                maxOutputTokens: Int, temperature: Float, topP: Float): Int {
                preparedPrompt = contents.single().toString(Charsets.UTF_8)
                return 3
            }
        }
        val request = request().copy(messages = listOf(LlmMessage(LlmMessageRole.USER, contents)), stopSequences = stops)
        val result = async { provider(bridge).generate(request).toList() }
        withTimeout(5_000) { loaded.await() }
        contents.clear(); contents.add(LlmContentPart.PlainText("changed")); stops.clear()
        permit.countDown()
        val events = withTimeout(5_000) { result.await() }
        assertEquals("original", preparedPrompt)
        assertEquals("ok", events.filterIsInstance<LlmEvent.TextDelta>().joinToString("") { it.text })
    }

    @Test fun trustChangingAfterLoadStopsBeforePromptEvaluation() = runBlocking {
        val bridge = FakeBridge(listOf("must not appear".toByteArray()))
        var checks = 0
        val source = LlamaModelSource { LlamaModelFile(File("synthetic.gguf")) {
            if (++checks > 1) throw LlamaModelUnavailableException()
        } }
        val events = LlamaCppProvider(source, { bridge }).generate(request()).toList()
        assertEquals(LlmFailureCode.MODEL_UNAVAILABLE, (events.last() as LlmEvent.Failed).failure.code)
        assertEquals(0, bridge.prepared.get())
        assertEquals(0, bridge.reads)
        assertEquals(1, bridge.closed.get())
    }

    @Test fun trustRevokedDuringNativeTokenCalculationPreventsItsPublication() = runBlocking {
        val revoked = java.util.concurrent.atomic.AtomicBoolean(false)
        val changed = CountDownLatch(1)
        val bridge = object : FakeBridge(listOf("first".toByteArray(), "must-not-appear".toByteArray())) {
            override fun next(handle: Long): ByteArray? {
                if (reads == 1) check(changed.await(5, TimeUnit.SECONDS))
                return super.next(handle)
            }
        }
        val source = LlamaModelSource { LlamaModelFile(File("synthetic.gguf")) {
            if (revoked.get()) throw LlamaModelUnavailableException()
        } }
        val events = mutableListOf<LlmEvent>()
        LlamaCppProvider(source, { bridge }).generate(request()).collect { event ->
            events += event
            if (event is LlmEvent.TextDelta) { revoked.set(true); changed.countDown() }
        }
        assertEquals("first", events.filterIsInstance<LlmEvent.TextDelta>().joinToString("") { it.text })
        assertEquals(LlmFailureCode.MODEL_UNAVAILABLE, (events.last() as LlmEvent.Failed).failure.code)
        assertFalse(events.any { it is LlmEvent.Completed })
        assertEquals(1, bridge.closed.get())
    }

    @Test fun revocationAtEosDoesNotFlushAWithheldStopPrefix() = runBlocking {
        var revoked = false
        val bridge = object : FakeBridge(listOf("safe".toByteArray(), "E".toByteArray())) {
            override fun next(handle: Long): ByteArray? = super.next(handle).also {
                if (it == null) revoked = true
            }
        }
        val source = LlamaModelSource { LlamaModelFile(File("synthetic.gguf")) {
            if (revoked) throw LlamaModelUnavailableException()
        } }
        val events = LlamaCppProvider(source, { bridge }).generate(request(stops = listOf("END"))).toList()
        assertEquals("safe", events.filterIsInstance<LlmEvent.TextDelta>().joinToString("") { it.text })
        assertEquals(LlmFailureCode.MODEL_UNAVAILABLE, (events.last() as LlmEvent.Failed).failure.code)
        assertFalse(events.any { it is LlmEvent.Usage || it is LlmEvent.Completed })
        assertEquals(1, bridge.closed.get())
    }

    private suspend fun await(latch: CountDownLatch) = withContext(Dispatchers.IO) {
        assertTrue("worker did not enter native load", latch.await(5, TimeUnit.SECONDS))
    }

    private fun source() = LlamaModelSource { LlamaModelFile(File("synthetic.gguf")) {} }
    private fun provider(bridge: LlamaBridge) = LlamaCppProvider(source(), { bridge })
    private fun request(stops: List<String> = emptyList(), limit: Int = 32) = LlmRequest(
        "request", LlmModelId("synthetic"),
        listOf(LlmMessage(LlmMessageRole.USER, listOf(LlmContentPart.PlainText("Synthetic test")))),
        maxOutputTokens = limit, stopSequences = stops
    )

    private open class FakeBridge(private val pieces: List<ByteArray>) : LlamaBridge {
        val created = AtomicInteger()
        val closed = AtomicInteger()
        val cancelled = AtomicInteger()
        val prepared = AtomicInteger()
        var reads = 0
        override fun create(contextTokens: Int, threads: Int): Long { created.incrementAndGet(); return 1L }
        override fun load(handle: Long, path: ByteArray) = Unit
        override fun prepare(handle: Long, roles: Array<String>, contents: Array<ByteArray>,
            maxOutputTokens: Int, temperature: Float, topP: Float): Int { prepared.incrementAndGet(); return 3 }
        override fun next(handle: Long): ByteArray? = pieces.getOrNull(reads++)
        override fun cancel(handle: Long) { cancelled.incrementAndGet() }
        override fun close(handle: Long) { closed.incrementAndGet() }
    }

    private class BlockingBridge : FakeBridge(emptyList()) {
        val loading = CountDownLatch(1)
        private val cancelledLoad = CountDownLatch(1)
        override fun load(handle: Long, path: ByteArray) {
            loading.countDown()
            check(cancelledLoad.await(5, TimeUnit.SECONDS)) { "native cancellation was not delivered" }
            throw CancellationException("native cancelled")
        }
        override fun cancel(handle: Long) { super.cancel(handle); cancelledLoad.countDown() }
    }
}
