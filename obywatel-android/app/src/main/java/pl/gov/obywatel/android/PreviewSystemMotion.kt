// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: CC0-1.0
package pl.gov.obywatel.android

import android.animation.ValueAnimator
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner

/** Read availability and a confirmed disabled setting are different states. */
private fun readPreviewMotionAllowed(context: Context): Boolean? {
    val scale = try {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE)
    } catch (_: Exception) {
        null
    }
    if (scale != null && scale.isFinite() && scale >= 0f) return isPreviewMotionAllowed(scale)
    return try { ValueAnimator.areAnimatorsEnabled() } catch (_: Exception) { null }
}

/** Observe while resumed; if observing is unavailable, periodically re-read without clearing the request. */
@Composable
internal fun rememberPreviewMotionEnvironment(): PreviewMotionEnvironment {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var environment by remember(context, owner) {
        mutableStateOf(PreviewMotionEnvironment(allowed = false, resumed = false,
            readAvailable = false, observationAvailable = false))
    }
    LifecycleResumeEffect(context, owner, lifecycleOwner = owner) {
        var observing = true
        var registered = false
        val resolver = context.contentResolver
        val handler = Handler(Looper.getMainLooper())
        fun refresh() {
            if (!observing) return
            val allowed = readPreviewMotionAllowed(context)
            val nextEnvironment = observedPreviewMotionEnvironment(
                allowed = allowed == true, resumed = true,
                observationAvailable = registered, readAvailable = allowed != null
            )
            recordPreviewMotionReadTransition(environment.availability, nextEnvironment.availability)
            environment = nextEnvironment
        }
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) { refresh() }
        }
        registered = try {
            resolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer
            )
            true
        } catch (_: Exception) { false }
        recordPreviewMotionObserverRegistration(registered)
        val poll = object : Runnable {
            override fun run() {
                if (!observing) return
                refresh()
                if (observing) handler.postDelayed(this, 1000L)
            }
        }
        refresh()
        // Also recover a transient read failure even when observer registration succeeded.
        handler.postDelayed(poll, 1000L)
        onPauseOrDispose {
            observing = false
            handler.removeCallbacks(poll)
            environment = environment.copy(resumed = false)
            if (registered) runCatching { resolver.unregisterContentObserver(observer) }
        }
    }
    return environment
}
