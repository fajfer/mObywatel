// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

/** No identifiers, filenames, diagnoses, clinical text or cryptographic data in telemetry. */
internal inline fun <T> observeMedicalStage(
    stage: DiagnosticStage,
    log: DiagnosticBuffer = AppDiagnostics.log,
    block: () -> T
): T {
    val observation = CommunicationObservation(DiagnosticComponent.MEDICAL, DiagnosticProtocol.LOCAL, stage, log)
    try {
        return block().also { observation.success() }
    } catch (failure: javax.crypto.AEADBadTagException) {
        observation.failure(DiagnosticError.PROTOCOL)
        throw failure
    } catch (failure: Exception) {
        observation.failed(failure)
        throw failure
    }
}

internal fun recordMedicalArchiveAbsent(log: DiagnosticBuffer = AppDiagnostics.log) {
    log.record(DiagnosticLevel.DEBUG, DiagnosticComponent.MEDICAL, DiagnosticProtocol.LOCAL,
        DiagnosticStage.MEDICAL_ARCHIVE_ABSENT, DiagnosticOutcome.OK)
}
