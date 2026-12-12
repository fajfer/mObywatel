// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun diagnosticLocalTimestamp(
    timestampMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): String = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(timestampMillis).atZone(zone))

/** For presentation only. The canonical reportLine() and exports remain in UTC. */
internal fun diagnosticLocalDisplayLine(event: DiagnosticEvent, zone: ZoneId = ZoneId.systemDefault()): String {
    val canonical = event.reportLine()
    val utcPrefix = Instant.ofEpochMilli(event.timestampMillis).toString()
    return if (canonical.startsWith(utcPrefix + " ")) {
        diagnosticLocalTimestamp(event.timestampMillis, zone) + canonical.substring(utcPrefix.length)
    } else canonical
}
