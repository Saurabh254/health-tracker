package com.healthtracker.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.healthtracker.HealthTrackerApplication
import com.healthtracker.coach.HealthCoachEngine
import com.healthtracker.data.DateKeys
import com.healthtracker.usage.ScreenTimeReader
import java.util.Calendar
import java.util.concurrent.TimeUnit

class CoachWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? HealthTrackerApplication ?: return Result.success()
        val settings = app.repository.getSettingsOnce()
        if (!settings.notificationsEnabled) return Result.success()

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        // Quiet hours: 23:00 – 07:00
        if (hour >= 23 || hour < 7) return Result.success()

        val today = DateKeys.today()
        val snapshot = app.repository.getDailySnapshot(today)
        val meds = app.repository.getMedicationStatuses(today)
        val tasks = app.repository.getTasksForDateOnce(today)
        val screenMin = ScreenTimeReader.readForDate(app, today).totalMinutes
        val healthTrends = app.repository.getTrendsData(7)
        val prodTrends = app.repository.getProductivityTrends(7)
        val peakPeriod = app.repository.getPeakActivePeriod()
        val lastWake = app.repository.getLatestWakeEpochMs(today)

        val reminders = HealthCoachEngine.generate(
            snapshot = snapshot,
            settings = settings,
            meds = meds,
            tasksToday = tasks,
            screenTimeMinutes = screenMin,
            healthTrends = healthTrends,
            productivityTrends = prodTrends,
            hourOfDay = hour,
            lastWakeEpochMs = lastWake,
            peakActivePeriod = peakPeriod
        )

        val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastId = prefs.getString(KEY_LAST_ID, null)
        val lastTime = prefs.getLong(KEY_LAST_TIME, 0L)
        val now = System.currentTimeMillis()
        val cooldownMs = 4 * 3_600_000L

        val chosen = reminders.firstOrNull { it.id != lastId || now - lastTime > cooldownMs }
            ?: return Result.success()

        NotificationHelper.showReminder(app, chosen)
        prefs.edit()
            .putString(KEY_LAST_ID, chosen.id)
            .putLong(KEY_LAST_TIME, now)
            .apply()

        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "health_coach_periodic"
        private const val PREFS_NAME = "coach_notif_prefs"
        private const val KEY_LAST_ID = "last_reminder_id"
        private const val KEY_LAST_TIME = "last_reminder_time"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<CoachWorker>(2, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
