// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class DiagnosticLocalTimeTest {
    @Test fun warsawOffsetChangesWithSeason() {
        val zone = ZoneId.of("Europe/Warsaw")
        val winter = Instant.parse("2026-01-01T10:00:00Z").toEpochMilli()
        val summer = Instant.parse("2026-07-01T10:00:00Z").toEpochMilli()
        assertEquals("2026-01-01T11:00:00+01:00", diagnosticLocalTimestamp(winter, zone))
        assertEquals("2026-07-01T12:00:00+02:00", diagnosticLocalTimestamp(summer, zone))
    }

    @Test fun localDisplayDoesNotChangeUtcExportOrTypedFields() {
        val event = DiagnosticEvent(1, Instant.parse("2026-01-01T10:00:00Z").toEpochMilli(),
            DiagnosticLevel.DEBUG, DiagnosticComponent.APP, DiagnosticProtocol.LOCAL,
            DiagnosticStage.APPLICATION, DiagnosticOutcome.OK, DiagnosticAuth.NONE, null, null, null)
        val before = event.reportLine()
        val visible = diagnosticLocalDisplayLine(event, ZoneId.of("Europe/Warsaw"))
        assertTrue(visible.startsWith("2026-01-01T11:00:00+01:00 "))
        assertTrue(before.startsWith("2026-01-01T10:00:00Z "))
        assertEquals(before.substringAfter(" "), visible.substringAfter(" "))
        assertEquals(before, event.reportLine())
    }
}
