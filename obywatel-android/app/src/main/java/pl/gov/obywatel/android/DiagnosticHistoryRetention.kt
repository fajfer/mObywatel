// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.util.UUID

internal data class DiagnosticHistoryRetentionResult(
    val snapshot: DiagnosticHistorySnapshot,
    val discardedEvents: Int
)

internal class DiagnosticHistoryRetention(
    private val maximumEvents: Int = DiagnosticHistoryCodec.MAX_EVENTS,
    private val maximumAgeMillis: Long = 7L * 24 * 60 * 60 * 1000
) {
    init {
        require(maximumEvents in 1..DiagnosticHistoryCodec.MAX_EVENTS)
        require(maximumAgeMillis in 1..(7L * 24 * 60 * 60 * 1000))
    }

    /** Preserve insertion order; a persisted watermark prevents clock rollback extending retention. */
    fun apply(previous: DiagnosticHistorySnapshot, incoming: List<StoredDiagnosticEvent>, nowMillis: Long): DiagnosticHistoryRetentionResult {
        require(nowMillis >= 0)
        val effectiveNow = maxOf(nowMillis, previous.observedAtMillis)
        val cutoff = (effectiveNow - maximumAgeMillis).coerceAtLeast(0)
        val merged = mergeDiagnosticHistory(previous.events, incoming)
        val retained = merged.filter { it.timestampMillis in cutoff..effectiveNow }.takeLast(maximumEvents)
        return DiagnosticHistoryRetentionResult(DiagnosticHistorySnapshot(effectiveNow, retained),
            merged.size - retained.size)
    }
}

internal data class DiagnosticHistoryWriteToken(val owner: UUID, val generation: Long)

/**
 * Single-owner synchronous IO coordinator. Callers must dispatch off the UI thread.
 * A new process starts disabled. Only an explicit enable action permits writes.
 * A token captured before disabling or clearing cannot restore an older snapshot.
 */
internal class DiagnosticHistoryCoordinator(
    private val readSnapshot: () -> DiagnosticHistorySnapshot,
    private val writeSnapshot: (DiagnosticHistorySnapshot) -> Unit,
    private val deleteSnapshot: () -> Unit,
    private val retention: DiagnosticHistoryRetention = DiagnosticHistoryRetention()
) {
    private val owner = UUID.randomUUID()
    private var generation = 0L
    private var enabled = false

    @Synchronized
    fun enable(level: DiagnosticLevel) {
        require(developerDiagnosticsEnabled(level))
        generation = Math.incrementExact(generation)
        enabled = true
    }

    @Synchronized
    fun disable() {
        enabled = false
        generation = Math.incrementExact(generation)
    }

    @Synchronized
    fun updateRecordingLevel(level: DiagnosticLevel) {
        if (!developerDiagnosticsEnabled(level) && enabled) disable()
    }

    @Synchronized
    fun token(): DiagnosticHistoryWriteToken? =
        if (enabled) DiagnosticHistoryWriteToken(owner, generation) else null

    private fun accepted(token: DiagnosticHistoryWriteToken): Boolean =
        enabled && token.owner == owner && token.generation == generation

    @Synchronized
    fun persist(token: DiagnosticHistoryWriteToken, incoming: List<StoredDiagnosticEvent>, nowMillis: Long): DiagnosticHistoryRetentionResult? {
        if (!accepted(token)) return null
        val result = retention.apply(readSnapshot(), incoming, nowMillis)
        writeSnapshot(result.snapshot)
        return result
    }

    @Synchronized
    fun restore(token: DiagnosticHistoryWriteToken, nowMillis: Long): DiagnosticHistoryRetentionResult? {
        if (!accepted(token)) return null
        return retention.apply(readSnapshot(), emptyList(), nowMillis)
    }

    /** Disables persistence even if deletion fails; the caller must surface the result. */
    @Synchronized
    fun clear(confirmed: Boolean) {
        require(confirmed)
        disable()
        deleteSnapshot()
    }
}

internal fun diagnosticHistoryCoordinator(store: DiagnosticHistoryStore): DiagnosticHistoryCoordinator =
    DiagnosticHistoryCoordinator(
        readSnapshot = { restoreDiagnosticHistorySnapshot(store) },
        writeSnapshot = { snapshot ->
            val bytes = DiagnosticHistoryCodec.encodeSnapshot(snapshot)
            try { store.write(bytes) } finally { bytes.fill(0) }
        },
        deleteSnapshot = { store.clear() }
    )
