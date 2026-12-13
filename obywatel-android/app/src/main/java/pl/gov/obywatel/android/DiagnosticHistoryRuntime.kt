// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class DiagnosticHistoryUiState(
    val enabled: Boolean = false,
    val busy: Boolean = false,
    val failed: Boolean = false,
    val cleared: Boolean = false,
    val events: List<StoredDiagnosticEvent> = emptyList(),
    val discardedByRetention: Long = 0
)

internal fun latestDiagnosticSequence(state: DiagnosticState): Long =
    maxOf(state.acknowledgedNotificationSequence,
        state.events.lastOrNull()?.sequence ?: 0L,
        state.notificationEvents.lastOrNull()?.sequence ?: 0L)

internal fun pendingDiagnosticHistoryEvents(state: DiagnosticState, after: Long, session: UUID): List<StoredDiagnosticEvent> =
    state.notificationEvents.filter { it.sequence > after &&
        (it.level == DiagnosticLevel.DEBUG || it.level == DiagnosticLevel.ERROR) }
        .map { historicalDiagnosticEvent(session, it) }

/** Main-process, main-scope owner. Disk IO is serialized and dispatched off the UI thread.
 * Consent is session-local and defaults to disabled. No history is loaded into the live buffer. */
internal object DiagnosticHistoryRuntime {
    private val session = UUID.randomUUID()
    private val mutex = Mutex()
    private val mutable = MutableStateFlow(DiagnosticHistoryUiState())
    val state = mutable.asStateFlow()
    private lateinit var scope: CoroutineScope
    private lateinit var log: DiagnosticBuffer
    private lateinit var coordinator: DiagnosticHistoryCoordinator
    private var token: DiagnosticHistoryWriteToken? = null
    private var afterSequence = 0L
    private var lastPruneNanos = 0L

    fun start(context: Context, appScope: CoroutineScope, buffer: DiagnosticBuffer) {
        check(!::scope.isInitialized)
        scope = appScope
        log = buffer
        val file = File(context.noBackupFilesDir, "diagnostic_history_v1.enc")
        coordinator = diagnosticHistoryCoordinator(DiagnosticHistoryStore(file))
        scope.launch {
            log.state.map { it.level }.distinctUntilChanged().collect { level ->
                if (!developerDiagnosticsEnabled(level)) disable()
            }
        }
        scope.launch {
            state.map { it.enabled }.distinctUntilChanged().collectLatest { enabled ->
                if (!enabled) return@collectLatest
                while (isActive) {
                    delay(15_000L)
                    persistPending()
                }
            }
        }
    }

    /** Explicit consent covers future DEBUG/ERROR records and reading the separate saved history. */
    fun enable() {
        if (!::scope.isInitialized || mutable.value.enabled || mutable.value.busy ||
            !developerDiagnosticsEnabled(log.state.value.level)) return
        val baseline = latestDiagnosticSequence(log.state.value)
        request {
            val level = log.state.value.level
            if (!developerDiagnosticsEnabled(level)) {
                mutable.value = DiagnosticHistoryUiState()
                return@request
            }
            val (newToken, restored) = withContext(Dispatchers.IO) {
                coordinator.enable(level)
                val newToken = checkNotNull(coordinator.token())
                // Prune old records on explicit access. Fail closed if the old file is unreadable.
                newToken to checkNotNull(coordinator.persist(newToken, emptyList(), System.currentTimeMillis()))
            }
            if (!developerDiagnosticsEnabled(log.state.value.level)) {
                stop()
                return@request
            }
            token = newToken
            afterSequence = baseline
            lastPruneNanos = System.nanoTime()
            mutable.value = DiagnosticHistoryUiState(enabled = true, events = restored.snapshot.events,
                discardedByRetention = restored.discardedEvents.toLong())
        }
    }

    fun disable() {
        if (!::scope.isInitialized || !mutable.value.enabled || mutable.value.busy) return
        request { stop() }
    }

    fun clear(confirmed: Boolean) {
        if (!confirmed || !::scope.isInitialized || mutable.value.busy) return
        request {
            token = null
            withContext(Dispatchers.IO) { coordinator.clear(true) }
            afterSequence = latestDiagnosticSequence(log.state.value)
            mutable.value = DiagnosticHistoryUiState(cleared = true)
        }
    }

    private fun request(action: suspend () -> Unit) {
        mutable.value = mutable.value.copy(busy = true)
        scope.launch {
            mutex.withLock {
                try {
                    action()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    fail()
                } finally {
                    if (mutable.value.busy) mutable.value = mutable.value.copy(busy = false)
                }
            }
        }
    }

    private suspend fun persistPending() = mutex.withLock {
        val activeToken = token ?: return@withLock
        if (!mutable.value.enabled || mutable.value.busy) return@withLock
        if (!developerDiagnosticsEnabled(log.state.value.level)) {
            stop()
            return@withLock
        }
        try {
            val snapshot = log.state.value
            val pending = pendingDiagnosticHistoryEvents(snapshot, afterSequence, session)
            // Bound writes to batches; prune even without new events once per hour while opted in.
            if (pending.isEmpty() && System.nanoTime() - lastPruneNanos < 3_600_000_000_000L) return@withLock
            val result = withContext(Dispatchers.IO) {
                checkNotNull(coordinator.persist(activeToken, pending, System.currentTimeMillis()))
            }
            afterSequence = maxOf(afterSequence, pending.maxOfOrNull { it.identity.sequence } ?: 0L)
            lastPruneNanos = System.nanoTime()
            if (!developerDiagnosticsEnabled(log.state.value.level)) {
                stop()
                return@withLock
            }
            mutable.value = mutable.value.copy(events = result.snapshot.events,
                discardedByRetention = mutable.value.discardedByRetention + result.discardedEvents)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            fail()
        }
    }

    private fun stop() {
        coordinator.disable()
        token = null
        mutable.value = DiagnosticHistoryUiState()
    }

    private fun fail() {
        coordinator.disable()
        token = null
        // Do not generate another diagnostic event from a history-storage failure.
        mutable.value = DiagnosticHistoryUiState(failed = true)
    }

    fun sessionLabel(event: StoredDiagnosticEvent): String =
        if (event.identity.sessionId == session) "Bieżąca sesja"
        else "Poprzednia sesja " + event.identity.sessionId.toString().takeLast(8)
}
