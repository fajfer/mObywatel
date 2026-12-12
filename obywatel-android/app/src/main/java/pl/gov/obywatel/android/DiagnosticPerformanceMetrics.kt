// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

/** Observed native output tokens, never prompt contents, model IDs or request IDs. */
internal data class DiagnosticLlmMetrics(
    val outputTokens: Int,
    val generationMillis: Long,
    val firstTokenMillis: Long?
) {
    init {
        require(outputTokens in 0..4096)
        require(generationMillis >= 0)
        require((firstTokenMillis == null) == (outputTokens == 0))
        require(firstTokenMillis == null || firstTokenMillis in 0..generationMillis)
    }

    /** Wall-clock streaming rate; includes application delivery backpressure, not pure inference. */
    fun observedTokensPerSecond(): Double? =
        if (generationMillis > 0) outputTokens * 1000.0 / generationMillis else null

    fun reportFields(): String = buildString {
        append("outputTokens=").append(outputTokens)
        append(" generationWallMs=").append(generationMillis)
        firstTokenMillis?.let { append(" firstNativeTokenMs=").append(it) }
    }
}

/** Process measurements only; native allocation, managed heap and PSS are not additive. */
internal data class DiagnosticMemorySample(
    val managedUsedBytes: Long,
    val managedLimitBytes: Long,
    val nativeAllocatedBytes: Long,
    val processPssKiB: Long
) {
    init {
        require(managedLimitBytes > 0 && managedUsedBytes in 0..managedLimitBytes)
        require(nativeAllocatedBytes >= 0 && processPssKiB >= 0)
    }

    fun reportFields(): String =
        "managedUsedBytes=$managedUsedBytes managedLimitBytes=$managedLimitBytes " +
            "nativeAllocatedBytes=$nativeAllocatedBytes processPssKiB=$processPssKiB"
}
