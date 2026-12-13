// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

internal enum class DiagnosticAlertAction { NONE, POST, CANCEL }

/** Single grouped alert; never consumes or acknowledges events in the local buffer. */
internal class DiagnosticAlertGate(private val intervalMillis: Long = 60_000L) {
    init { require(intervalMillis > 0) }
    private var active = false
    private var highWater = 0L
    private var lastPost: Long? = null
    private var posted = false

    fun evaluate(state: DiagnosticState, allowed: Boolean, now: Long): DiagnosticAlertAction {
        val latest = state.notificationEvents.maxOfOrNull { it.sequence } ?: 0L
        if (!allowed || !developerDiagnosticsEnabled(state.level)) {
            highWater = maxOf(highWater, latest, state.acknowledgedNotificationSequence)
            active = false
            lastPost = null
            posted = false
            return DiagnosticAlertAction.CANCEL
        }
        if (!active) {
            active = true
            highWater = maxOf(highWater, latest, state.acknowledgedNotificationSequence)
            return DiagnosticAlertAction.NONE
        }
        val newestUnread = state.notificationEvents.asSequence()
            .filter { it.level == DiagnosticLevel.ERROR && it.sequence > state.acknowledgedNotificationSequence }
            .maxOfOrNull { it.sequence }
        if (newestUnread == null) {
            highWater = maxOf(highWater, latest, state.acknowledgedNotificationSequence)
            return if (posted) {
                posted = false
                DiagnosticAlertAction.CANCEL
            } else DiagnosticAlertAction.NONE
        }
        if (newestUnread <= highWater) return DiagnosticAlertAction.NONE
        val last = lastPost
        if (last != null && (now < last || now - last < intervalMillis)) return DiagnosticAlertAction.NONE
        highWater = newestUnread
        lastPost = now
        posted = true
        return DiagnosticAlertAction.POST
    }
}

internal object DiagnosticSystemAlerts {
    private const val CHANNEL = "local_diagnostic_alerts"
    private const val TAG = "local_diagnostic_alert"
    private const val ID = 0x44494147
    private const val PREF = "system_error_alerts_opt_in"
    private val optedIn = MutableStateFlow(false)
    val enabled = optedIn.asStateFlow()

    fun permissionGranted(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return (Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            manager.areNotificationsEnabled()
    }

    /** Persist only explicit consent, not diagnostic content. */
    fun setEnabled(context: Context, value: Boolean) {
        val accepted = value && permissionGranted(context)
        DiagnosticLevelPreferences.preferences(context).edit().putBoolean(PREF, accepted).apply()
        optedIn.value = accepted
        if (!accepted) cancel(context)
    }

    fun start(context: Context, scope: CoroutineScope, log: DiagnosticBuffer) {
        val app = context.applicationContext
        val prefs = DiagnosticLevelPreferences.preferences(app)
        optedIn.value = runCatching { prefs.getBoolean(PREF, false) }.getOrDefault(false)
        val gate = DiagnosticAlertGate()
        scope.launch {
            combine(log.state, enabled) { state, consent -> state to consent }.collect { (state, consent) ->
                val allowed = consent && permissionGranted(app)
                when (gate.evaluate(state, allowed, SystemClock.elapsedRealtime())) {
                    DiagnosticAlertAction.POST -> runCatching { post(app) }
                    DiagnosticAlertAction.CANCEL -> cancel(app)
                    DiagnosticAlertAction.NONE -> Unit
                }
            }
        }
    }

    private fun cancel(context: Context) {
        runCatching { context.getSystemService(NotificationManager::class.java)?.cancel(TAG, ID) }
    }

    private fun post(context: Context) {
        if (!permissionGranted(context) || !optedIn.value) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(CHANNEL, "Diagnostyka aplikacji", NotificationManager.IMPORTANCE_LOW)
        channel.description = "Opcjonalne zbiorcze alerty o nowych błędach"
        channel.lockscreenVisibility = Notification.VISIBILITY_SECRET
        manager.createNotificationChannel(channel)
        if (manager.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) return
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("Diagnostyka aplikacji")
            .setContentText("Nowe błędy. Szczegóły w aplikacji.")
            .setVisibility(Notification.VISIBILITY_SECRET)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .build()
        manager.notify(TAG, ID, notification)
    }
}
