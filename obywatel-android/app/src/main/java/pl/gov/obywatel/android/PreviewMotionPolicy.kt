// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: CC0-1.0
package pl.gov.obywatel.android

internal const val DEFAULT_PREVIEW_MOTION_REQUESTED = true

internal fun isPreviewMotionAllowed(durationScale: Float): Boolean =
    durationScale.isFinite() && durationScale > 0f

/** Diagnostic status only; never used to override the system motion preference. */
internal enum class PreviewMotionAvailability {
    NOT_RESUMED, READ_UNAVAILABLE, SYSTEM_RESTRICTED, OBSERVATION_UNAVAILABLE, AVAILABLE
}

internal data class PreviewMotionEnvironment(
    val allowed: Boolean,
    val resumed: Boolean,
    val readAvailable: Boolean = true,
    val observationAvailable: Boolean = true
) {
    val availability: PreviewMotionAvailability
        get() = when {
            !resumed -> PreviewMotionAvailability.NOT_RESUMED
            !readAvailable -> PreviewMotionAvailability.READ_UNAVAILABLE
            !allowed -> PreviewMotionAvailability.SYSTEM_RESTRICTED
            !observationAvailable -> PreviewMotionAvailability.OBSERVATION_UNAVAILABLE
            else -> PreviewMotionAvailability.AVAILABLE
        }

    fun isActive(requested: Boolean): Boolean = requested && allowed && readAvailable && resumed
    // A read failure is not an explicit user opt-out. Keep the requested state for recovery.
    fun shouldClearRequest(): Boolean = resumed && readAvailable && !allowed
}

/** A failed observer registration does not invalidate a successful independent read. */
internal fun observedPreviewMotionEnvironment(
    allowed: Boolean, resumed: Boolean, observationAvailable: Boolean, readAvailable: Boolean = true
): PreviewMotionEnvironment = PreviewMotionEnvironment(allowed && readAvailable, resumed,
    readAvailable, observationAvailable)

/** Observer failure is a diagnostic warning, not a system motion restriction. */
internal fun recordPreviewMotionObserverRegistration(registered: Boolean, log: DiagnosticBuffer = AppDiagnostics.log) {
    log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.APP, DiagnosticProtocol.NONE,
        DiagnosticStage.MOTION_OBSERVER_REGISTRATION,
        if (registered) DiagnosticOutcome.OK else DiagnosticOutcome.ERROR,
        error = if (registered) null else DiagnosticError.CONFIGURATION)
}

/** Report read failure and recovery once per transition; no setting values or identifiers. */
internal fun recordPreviewMotionReadTransition(
    previous: PreviewMotionAvailability,
    current: PreviewMotionAvailability,
    log: DiagnosticBuffer = AppDiagnostics.log
) {
    if (previous == current || current == PreviewMotionAvailability.NOT_RESUMED) return
    val failed = current == PreviewMotionAvailability.READ_UNAVAILABLE
    if (!failed && previous != PreviewMotionAvailability.READ_UNAVAILABLE) return
    log.record(
        if (failed) DiagnosticLevel.ERROR else DiagnosticLevel.DEBUG,
        DiagnosticComponent.APP, DiagnosticProtocol.NONE, DiagnosticStage.APPLICATION,
        if (failed) DiagnosticOutcome.ERROR else DiagnosticOutcome.OK,
        error = if (failed) DiagnosticError.CONFIGURATION else null
    )
}
