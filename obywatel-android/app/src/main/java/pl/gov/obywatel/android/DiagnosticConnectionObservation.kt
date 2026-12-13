// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import java.lang.ref.WeakReference

/** Local object identity only. A bounded weak history never retains sockets or network identifiers. */
internal class DiagnosticConnectionObservation(private val limit: Int = 64) {
    init { require(limit in 1..256) }
    private val seen = ArrayDeque<WeakReference<Any>>()

    @Synchronized
    fun previouslyObserved(connection: Any): Boolean {
        var known = false
        val iterator = seen.iterator()
        while (iterator.hasNext()) {
            val value = iterator.next().get()
            if (value == null || value === connection) {
                if (value === connection) known = true
                iterator.remove()
            }
        }
        seen.addLast(WeakReference(connection))
        while (seen.size > limit) seen.removeFirst()
        return known
    }
}

internal fun diagnosticConnectionStage(previouslyObserved: Boolean, connectCompleted: Boolean): DiagnosticStage =
    when {
        previouslyObserved -> DiagnosticStage.HTTP_CONNECTION_PREVIOUSLY_OBSERVED
        connectCompleted -> DiagnosticStage.HTTP_CONNECTION_CONNECT_OBSERVED
        else -> DiagnosticStage.HTTP_CONNECTION_ORIGIN_UNOBSERVED
    }
