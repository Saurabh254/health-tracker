package com.healthtracker.sleep

import android.app.AppOpsManager
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.healthtracker.data.DateKeys
import com.healthtracker.data.model.SleepSource
import com.healthtracker.data.repository.HealthRepository
import com.healthtracker.health.HealthConnectManager

object SleepController {

    @Suppress("DEPRECATION")
    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isDeviceUnlocked(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return true
        return !km.isKeyguardLocked
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    suspend fun startSleepMode(repository: HealthRepository) {
        repository.startSleepMode()
    }

    suspend fun endSleepModeAndSync(
        context: Context,
        repository: HealthRepository,
        explicitEndMs: Long? = null
    ): Long? {
        val finished = repository.endActiveSleep(explicitEndMs ?: System.currentTimeMillis()) ?: return null
        val endMs = finished.endEpochMs ?: return finished.durationMs()
        if (finished.durationMs() >= 60_000L) {
            HealthConnectManager.writeSleepSession(context, finished.startEpochMs, endMs)
        }
        return finished.durationMs()
    }

    /**
     * Checks whether an active Sleep Mode session ended while the user was away by inspecting
     * UsageStatsManager's KEYGUARD_HIDDEN unlock event (zero AccessibilityService needed).
     */
    suspend fun finishIfUnlockedSinceStart(
        context: Context,
        repository: HealthRepository,
        sleepStartMs: Long
    ): Long? {
        val unlockAt = DeviceActivitySleepReader.findFirstUnlockAfter(context, sleepStartMs)
        if (unlockAt != null) {
            return endSleepModeAndSync(context, repository, explicitEndMs = unlockAt)
        }
        val elapsed = System.currentTimeMillis() - sleepStartMs
        return if (isDeviceUnlocked(context) && elapsed >= 60_000L) {
            endSleepModeAndSync(context, repository)
        } else {
            null
        }
    }

    suspend fun syncDeviceActivitySleep(
        context: Context,
        repository: HealthRepository,
        dateKey: String = DateKeys.today()
    ): DetectedSleep? {
        val detected = DeviceActivitySleepReader.readSleepForDate(context, dateKey) ?: return null
        repository.importSleepSession(
            dateKey = detected.dateKey,
            startEpochMs = detected.startEpochMs,
            endEpochMs = detected.endEpochMs,
            source = SleepSource.DEVICE_ACTIVITY
        )
        return detected
    }
}
