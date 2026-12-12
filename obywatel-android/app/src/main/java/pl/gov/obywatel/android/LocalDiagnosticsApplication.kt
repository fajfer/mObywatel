// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal fun diagnosticLevelFromStored(value: String?): DiagnosticLevel =
    DiagnosticLevel.entries.firstOrNull { it.name == value } ?: DiagnosticLevel.ERROR

internal val developerNotificationCapacityChoices = listOf(300, 1000, 2000)
internal fun notificationCapacityFromStored(value: Int?): Int =
    value?.takeIf { it in developerNotificationCapacityChoices } ?: 1000

/** Stores only recording and capacity preferences, never diagnostic events or secrets. */
internal object DiagnosticLevelPreferences {
    private const val PREFS = "diagnostic_level_preferences"
    private const val LEVEL = "recording_level"
    private const val CAPACITY = "notification_capacity"

    fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun read(prefs: SharedPreferences): DiagnosticLevel =
        diagnosticLevelFromStored(runCatching { prefs.getString(LEVEL, null) }.getOrNull())

    fun readCapacity(prefs: SharedPreferences): Int =
        notificationCapacityFromStored(runCatching { prefs.getInt(CAPACITY, 1000) }.getOrNull())

    fun saveCapacity(prefs: SharedPreferences, value: Int) {
        require(value in developerNotificationCapacityChoices)
        prefs.edit().putInt(CAPACITY, value).apply()
    }

    fun save(prefs: SharedPreferences, level: DiagnosticLevel) {
        prefs.edit().putString(LEVEL, level.name).apply()
    }
}

/** Restore preferences before activity startup; optional history requires separate consent. */
class LocalDiagnosticsApplication : Application() {
    private val diagnosticScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        // The separate public-test browser process never records or writes these preferences.
        val process = if (android.os.Build.VERSION.SDK_INT >= 28) getProcessName()
            else (getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)
                ?.runningAppProcesses?.firstOrNull { it.pid == android.os.Process.myPid() }?.processName
        if (process != packageName) return
        val prefs = DiagnosticLevelPreferences.preferences(this)
        val restored = DiagnosticLevelPreferences.read(prefs)
        val restoredCapacity = DiagnosticLevelPreferences.readCapacity(prefs)
        AppDiagnostics.log.setNotificationCapacity(restoredCapacity)
        AppDiagnostics.log.setLevel(restored)
        DiagnosticSystemAlerts.start(this, diagnosticScope, AppDiagnostics.log)
        DiagnosticNetworkMonitor.start(this, diagnosticScope, AppDiagnostics.log)
        DiagnosticHistoryRuntime.start(this, diagnosticScope, AppDiagnostics.log)
        diagnosticScope.launch {
            var persisted = restoredCapacity
            AppDiagnostics.log.state.map { it.notificationCapacity }.distinctUntilChanged().collect { value ->
                if (value != persisted && value in developerNotificationCapacityChoices) {
                    DiagnosticLevelPreferences.saveCapacity(prefs, value)
                    persisted = value
                }
            }
        }
        diagnosticScope.launch {
            var persisted = restored
            AppDiagnostics.log.state.map { it.level }.distinctUntilChanged().collect { level ->
                if (level != persisted) {
                    DiagnosticLevelPreferences.save(prefs, level)
                    persisted = level
                }
            }
        }
    }
}
