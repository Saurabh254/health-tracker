package com.healthtracker

import android.app.Application
import com.healthtracker.data.db.HealthDatabase
import com.healthtracker.data.repository.HealthRepository
import com.healthtracker.notifications.CoachWorker
import com.healthtracker.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HealthTrackerApplication : Application() {
    val database: HealthDatabase by lazy { HealthDatabase.getInstance(this) }
    val repository: HealthRepository by lazy { HealthRepository(this, database.healthDao()) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        CoachWorker.schedule(this)
        appScope.launch {
            repository.seedIndianFoodPresetsIfNeeded()
            repository.cleanupDuplicateSleepSessions()
        }
    }
}
