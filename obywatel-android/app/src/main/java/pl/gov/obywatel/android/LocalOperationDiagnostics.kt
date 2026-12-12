// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

/** A typed decision, not a notification delivery or a catalog publication receipt. */
internal enum class LocalOperationDecision(
    val component: DiagnosticComponent,
    val stage: DiagnosticStage,
    val outcome: DiagnosticOutcome,
    val error: DiagnosticError? = null
) {
    CATALOG_DISABLED(DiagnosticComponent.JSON_CATALOG, DiagnosticStage.CATALOG_DISABLED, DiagnosticOutcome.OK),
    CATALOG_UNCHANGED(DiagnosticComponent.JSON_CATALOG, DiagnosticStage.CATALOG_NO_CHANGE, DiagnosticOutcome.OK),
    CATALOG_SUPERSEDED(DiagnosticComponent.JSON_CATALOG, DiagnosticStage.CATALOG_RESET_WON, DiagnosticOutcome.CANCELLED),
    CATALOG_INCOMPATIBLE(DiagnosticComponent.JSON_CATALOG, DiagnosticStage.CATALOG_SCHEMA_REJECTED, DiagnosticOutcome.ERROR, DiagnosticError.PROTOCOL),
    NOTIFICATIONS_DISABLED(DiagnosticComponent.NOTIFICATIONS, DiagnosticStage.NOTIFICATION_DISABLED, DiagnosticOutcome.OK),
    NOTIFICATIONS_UNAVAILABLE(DiagnosticComponent.NOTIFICATIONS, DiagnosticStage.NOTIFICATION_UNAVAILABLE, DiagnosticOutcome.ERROR, DiagnosticError.SERVICE_UNAVAILABLE),
    NOTIFICATIONS_PERMISSION_DENIED(DiagnosticComponent.NOTIFICATIONS, DiagnosticStage.NOTIFICATION_PERMISSION, DiagnosticOutcome.ERROR, DiagnosticError.PERMISSION),
    NOTIFICATIONS_NONE_DUE(DiagnosticComponent.NOTIFICATIONS, DiagnosticStage.NOTIFICATION_NO_DUE, DiagnosticOutcome.OK)
}

internal fun recordLocalDecision(decision: LocalOperationDecision, log: DiagnosticBuffer = AppDiagnostics.log) {
    log.record(
        if (decision.outcome == DiagnosticOutcome.ERROR) DiagnosticLevel.ERROR else DiagnosticLevel.DEBUG,
        decision.component, DiagnosticProtocol.LOCAL, decision.stage, decision.outcome, error = decision.error
    )
}
