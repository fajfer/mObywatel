// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class LocalOperationDiagnosticsTest {
    @Test fun skippedCatalogOperationsDoNotClaimPublication() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        recordLocalDecision(LocalOperationDecision.CATALOG_DISABLED, log)
        recordLocalDecision(LocalOperationDecision.CATALOG_UNCHANGED, log)
        recordLocalDecision(LocalOperationDecision.CATALOG_SUPERSEDED, log)
        val events = log.state.value.events
        assertEquals(listOf(DiagnosticStage.CATALOG_DISABLED, DiagnosticStage.CATALOG_NO_CHANGE,
            DiagnosticStage.CATALOG_RESET_WON), events.map { it.stage })
        assertEquals(DiagnosticOutcome.CANCELLED, events.last().outcome)
        assertFalse(events.any { it.stage == DiagnosticStage.CATALOG_COMMIT })
    }

    @Test fun deniedOrEmptyNotificationDoesNotClaimDelivery() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.DEBUG) }
        recordLocalDecision(LocalOperationDecision.NOTIFICATIONS_PERMISSION_DENIED, log)
        recordLocalDecision(LocalOperationDecision.NOTIFICATIONS_UNAVAILABLE, log)
        recordLocalDecision(LocalOperationDecision.NOTIFICATIONS_NONE_DUE, log)
        val events = log.state.value.events
        assertEquals(DiagnosticError.PERMISSION, events[0].error)
        assertEquals(DiagnosticError.SERVICE_UNAVAILABLE, events[1].error)
        assertEquals(DiagnosticStage.NOTIFICATION_NO_DUE, events[2].stage)
        assertFalse(events.any { it.stage == DiagnosticStage.NOTIFICATION_SYSTEM_DELIVERY })
    }

    @Test fun schemaRejectionHasTypedErrorAndRespectsOff() {
        val log = DiagnosticBuffer().apply { setLevel(DiagnosticLevel.ERROR) }
        recordLocalDecision(LocalOperationDecision.CATALOG_UNCHANGED, log)
        recordLocalDecision(LocalOperationDecision.CATALOG_INCOMPATIBLE, log)
        assertEquals(DiagnosticError.PROTOCOL, log.state.value.events.single().error)
        log.setLevel(DiagnosticLevel.OFF)
        recordLocalDecision(LocalOperationDecision.CATALOG_INCOMPATIBLE, log)
        assertEquals(1, log.state.value.events.size)
    }
}
