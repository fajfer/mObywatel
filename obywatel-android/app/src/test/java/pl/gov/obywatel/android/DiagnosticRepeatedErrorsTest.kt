// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.junit.Assert.*
import org.junit.Test

class DiagnosticRepeatedErrorsTest {
    private fun error(sequence: Long, time: Long, operation: Long) = DiagnosticEvent(
        sequence, time, DiagnosticLevel.ERROR, DiagnosticComponent.MAIL,
        DiagnosticProtocol.IMAP_TLS, DiagnosticStage.CONNECT_AND_AUTH, DiagnosticOutcome.ERROR,
        DiagnosticAuth.AUTO, 993, sequence * 10, DiagnosticError.TIMEOUT, operationId = operation
    )

    @Test fun equalSignaturesAcrossOperationsPreserveEveryEventAndSequenceTimes() {
        val first = error(1, 2000, 100)
        val last = error(2, 1000, 200)
        val group = groupRepeatedDiagnosticErrors(listOf(last, first)).single()
        assertEquals(2, group.count)
        assertEquals(2000L, group.firstObservedMillis)
        assertEquals(1000L, group.lastObservedMillis)
        assertEquals(listOf(last, first), group.events)
    }

    @Test fun differentTypedCategoriesAndStagesNeverMerge() {
        val first = error(1, 1000, 1)
        val second = first.copy(sequence = 2, error = DiagnosticError.TLS)
        val third = first.copy(sequence = 3, stage = DiagnosticStage.OPEN_INBOX)
        assertEquals(listOf(1, 1, 1), groupRepeatedDiagnosticErrors(listOf(first, second, third)).map { it.count })
    }

    @Test fun nonErrorsRemainSeparateAndInputIsNotLost() {
        val first = error(1, 1000, 1)
        val ok = first.copy(sequence = 2, outcome = DiagnosticOutcome.OK, level = DiagnosticLevel.DEBUG, error = null)
        val groups = groupRepeatedDiagnosticErrors(listOf(first, ok, ok, first))
        assertEquals(listOf(2, 1, 1), groups.map { it.count })
        assertEquals(4, groups.sumOf { it.count })
        assertTrue(groupRepeatedDiagnosticErrors(emptyList()).isEmpty())
    }
}
