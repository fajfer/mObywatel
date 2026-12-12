// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

/** Main-thread timing of explicit UI requests to a successful composition apply.
 * No document, route, tab, user or view identifier is recorded.
 * This is not a rendered-frame or cold-process startup measurement. */
internal class DiagnosticUiTiming(
    private val stage: DiagnosticStage,
    private val log: DiagnosticBuffer = AppDiagnostics.log,
    private val clockNanos: () -> Long = System::nanoTime,
    private val minimumIntervalNanos: Long = 1_000_000_000L
) {
    init {
        require(stage == DiagnosticStage.APP_ACTIVITY_COMPOSITION || stage == DiagnosticStage.APP_TAB_COMPOSITION)
        require(minimumIntervalNanos >= 0)
    }
    private var pending: Long? = null
    private var lastRecorded: Long? = null

    fun begin() {
        pending = null
        if (!developerDiagnosticsEnabled(log.state.value.level)) return
        val now = clockNanos()
        val previous = lastRecorded
        if (previous != null && now - previous < minimumIntervalNanos) return
        pending = now
    }

    fun complete() {
        val start = pending ?: return
        pending = null
        if (!developerDiagnosticsEnabled(log.state.value.level)) return
        val now = clockNanos()
        val elapsed = now - start
        if (elapsed < 0) return
        lastRecorded = now
        log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.APP, DiagnosticProtocol.LOCAL,
            stage, DiagnosticOutcome.OK, elapsedMillis = elapsed / 1_000_000L,
            operationId = DiagnosticOperationIds.next())
    }
}
