// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import org.json.JSONArray
import org.json.JSONObject

/** Explicit schema for the three new typed diagnostic samples; no generic object serialization. */
internal object DiagnosticMetricJson {
    fun network(value: DiagnosticNetworkSnapshot): JSONObject = JSONObject()
        .put("availability", value.availability.name)
        .put("transports", JSONArray(value.transports.map { it.name }.sorted()))

    fun llm(value: DiagnosticLlmMetrics): JSONObject = JSONObject()
        .put("outputTokens", value.outputTokens)
        .put("generationMillis", value.generationMillis)
        .put("firstTokenMillis", value.firstTokenMillis ?: JSONObject.NULL)

    fun memory(value: DiagnosticMemorySample): JSONObject = JSONObject()
        .put("managedUsedBytes", value.managedUsedBytes)
        .put("managedLimitBytes", value.managedLimitBytes)
        .put("nativeAllocatedBytes", value.nativeAllocatedBytes)
        .put("processPssKiB", value.processPssKiB)

    fun readNetwork(value: JSONObject): DiagnosticNetworkSnapshot {
        require(value.keys().asSequence().toSet() == setOf("availability", "transports"))
        val availability = DiagnosticNetworkAvailability.valueOf(value.get("availability") as? String
            ?: error("Invalid network availability"))
        val array = value.get("transports") as? JSONArray ?: error("Invalid network transports")
        require(array.length() <= DiagnosticNetworkTransport.entries.size)
        val items = (0 until array.length()).map {
            DiagnosticNetworkTransport.valueOf(array.get(it) as? String ?: error("Invalid network transport"))
        }
        require(items.distinct().size == items.size)
        return DiagnosticNetworkSnapshot(availability, items.toSet())
    }

    fun readLlm(value: JSONObject): DiagnosticLlmMetrics {
        require(value.keys().asSequence().toSet() == setOf("outputTokens", "generationMillis", "firstTokenMillis"))
        val tokens = integer(value, "outputTokens")
        require(tokens in 0L..4096L)
        return DiagnosticLlmMetrics(tokens.toInt(), integer(value, "generationMillis"),
            if (value.isNull("firstTokenMillis")) null else integer(value, "firstTokenMillis"))
    }

    fun readMemory(value: JSONObject): DiagnosticMemorySample {
        require(value.keys().asSequence().toSet() == setOf("managedUsedBytes", "managedLimitBytes",
            "nativeAllocatedBytes", "processPssKiB"))
        return DiagnosticMemorySample(integer(value, "managedUsedBytes"), integer(value, "managedLimitBytes"),
            integer(value, "nativeAllocatedBytes"), integer(value, "processPssKiB"))
    }

    private fun integer(row: JSONObject, field: String): Long = when (val value = row.get(field)) {
        is Int -> value.toLong()
        is Long -> value
        else -> error("Invalid diagnostic metric integer")
    }
}
