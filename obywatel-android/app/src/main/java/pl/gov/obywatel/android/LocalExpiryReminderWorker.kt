// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Local only: no network or sensitive WorkManager input data. */
class LocalExpiryReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            if (!LocalExpiryReminderScheduler.isEnabled(applicationContext)) {
                recordLocalDecision(LocalOperationDecision.NOTIFICATIONS_DISABLED)
                return@withContext Result.success()
            }
            if (!LocalExpiryReminderScheduler.canNotify(applicationContext)) {
                recordLocalDecision(LocalOperationDecision.NOTIFICATIONS_UNAVAILABLE)
                return@withContext Result.success()
            }
            val entries = observeCommunication(DiagnosticComponent.NOTIFICATIONS, DiagnosticProtocol.LOCAL, DiagnosticStage.NOTIFICATION_PLAN) {
                val profile = DemoIdentityStore.loadStrict(applicationContext)
                LocalExpiryReminderPlanner.entries(profile, LocalDate.now())
            }
            LocalExpiryReminderScheduler.deliver(applicationContext, entries)
            Result.success()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (runAttemptCount >= 2) Result.success() else Result.retry()
        }
    }
}

internal object LocalExpiryReminderScheduler {
    private const val PREFS = "local_expiry_reminders"
    private const val ENABLED = "enabled"
    private const val DELIVERED = "delivered_tokens"
    private const val WORK = "local-document-expiry-reminders"
    private const val CHANNEL = "local-document-expiry"
    private const val NOTIFICATION_ID = 60307

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(ENABLED, false)

    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    @Synchronized
    fun setEnabled(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        if (enabled) {
            require(canNotify(app)) { "Powiadomienia systemowe są wyłączone." }
            check(prefs(app).edit().putBoolean(ENABLED, true).commit())
            try {
                ensureScheduled(app)
            } catch (failure: Exception) {
                prefs(app).edit().putBoolean(ENABLED, false).commit()
                throw failure
            }
        } else {
            check(prefs(app).edit().putBoolean(ENABLED, false).commit())
            WorkManager.getInstance(app).cancelUniqueWork(WORK)
            NotificationManagerCompat.from(app).cancel(NOTIFICATION_ID)
        }
    }

    fun ensureScheduled(context: Context) {
        if (!isEnabled(context)) return
        val request = PeriodicWorkRequestBuilder<LocalExpiryReminderWorker>(24, TimeUnit.HOURS).build()
        observeCommunication(DiagnosticComponent.NOTIFICATIONS, DiagnosticProtocol.LOCAL, DiagnosticStage.NOTIFICATION_SCHEDULE) {
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }

    @Synchronized
    @SuppressLint("MissingPermission")
    fun deliver(context: Context, entries: List<LocalExpiryEntry>) {
        if (!isEnabled(context)) {
            recordLocalDecision(LocalOperationDecision.NOTIFICATIONS_DISABLED)
            return
        }
        if (!canNotify(context)) {
            recordLocalDecision(LocalOperationDecision.NOTIFICATIONS_UNAVAILABLE)
            return
        }
        val preferences = prefs(context)
        val delivered = preferences.getStringSet(DELIVERED, emptySet()).orEmpty().toSet()
        val retained = LocalExpiryReminderPlanner.retainedTokens(entries, delivered)
        val due = LocalExpiryReminderPlanner.due(entries, retained)
        if (due.isEmpty()) {
            if (retained != delivered) observeCommunication(DiagnosticComponent.NOTIFICATIONS, DiagnosticProtocol.LOCAL, DiagnosticStage.NOTIFICATION_STORE) {
                check(preferences.edit().putStringSet(DELIVERED, retained).commit())
            }
            recordLocalDecision(LocalOperationDecision.NOTIFICATIONS_NONE_DUE)
            return
        }

        val manager = context.getSystemService(NotificationManager::class.java) ?: run {
            recordLocalDecision(LocalOperationDecision.NOTIFICATIONS_UNAVAILABLE)
            return
        }
        val channel = NotificationChannel(CHANNEL, "Przypomnienia lokalne", NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = "Ogólne przypomnienia o terminach zapisanych w aplikacji."
        channel.lockscreenVisibility = Notification.VISIBILITY_SECRET
        manager.createNotificationChannel(channel)
        if (!canNotify(context)) {
            recordLocalDecision(LocalOperationDecision.NOTIFICATIONS_UNAVAILABLE)
            return
        }
        val pending = PendingIntent.getActivity(context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Sprawdź terminy w aplikacji")
            .setContentText("Zbliża się termin zapisany lokalnie.")
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        observeCommunication(DiagnosticComponent.NOTIFICATIONS, DiagnosticProtocol.LOCAL, DiagnosticStage.NOTIFICATION_SYSTEM_DELIVERY) {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
        observeCommunication(DiagnosticComponent.NOTIFICATIONS, DiagnosticProtocol.LOCAL, DiagnosticStage.NOTIFICATION_STORE) {
            check(preferences.edit().putStringSet(DELIVERED, retained + due).commit())
        }
        // Mirror the existing delivered reminder into the inbox, without exposing document data.
        runCatching {
            observeCommunication(DiagnosticComponent.NOTIFICATIONS, DiagnosticProtocol.LOCAL, DiagnosticStage.NOTIFICATION_MIRROR) {
                AppNotificationInbox.add(context, InboxCategory.SYSTEM,
                    "Przypomnienie o terminach dokumentów", "Sprawdź sekcję Terminy dokumentów w aplikacji.")
            }
        }
    }
}
