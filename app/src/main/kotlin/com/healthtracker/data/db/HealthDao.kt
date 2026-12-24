package com.healthtracker.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.healthtracker.data.model.ActivitySessionEntity
import com.healthtracker.data.model.BloodPressureEntity
import com.healthtracker.data.model.DailyActivityMetricsEntity
import com.healthtracker.data.model.FoodLogEntity
import com.healthtracker.data.model.MealEntity
import com.healthtracker.data.model.MedLogEntity
import com.healthtracker.data.model.MedicationEntity
import com.healthtracker.data.model.SettingsEntity
import com.healthtracker.data.model.SleepSessionEntity
import com.healthtracker.data.model.TaskEntity
import com.healthtracker.data.model.TaskTimeLogEntity
import com.healthtracker.data.model.WaterLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthDao {
    // --- Sleep ---
    @Query("SELECT * FROM sleep_sessions WHERE isDeleted = 0 ORDER BY startEpochMs DESC LIMIT 50")
    fun observeRecentSleep(): Flow<List<SleepSessionEntity>>

    @Query("SELECT * FROM sleep_sessions WHERE dateKey = :dateKey AND isDeleted = 0 ORDER BY startEpochMs DESC")
    fun observeSleepForDate(dateKey: String): Flow<List<SleepSessionEntity>>

    @Query("SELECT * FROM sleep_sessions WHERE dateKey = :dateKey AND isDeleted = 0 ORDER BY startEpochMs DESC")
    suspend fun getSleepForDate(dateKey: String): List<SleepSessionEntity>

    @Query("SELECT * FROM sleep_sessions WHERE isActive = 1 AND isDeleted = 0 ORDER BY startEpochMs DESC LIMIT 1")
    fun observeActiveSleep(): Flow<SleepSessionEntity?>

    @Query("SELECT * FROM sleep_sessions WHERE isActive = 1 AND isDeleted = 0 ORDER BY startEpochMs DESC LIMIT 1")
    suspend fun getActiveSleep(): SleepSessionEntity?

    @Query("SELECT * FROM sleep_sessions WHERE dateKey = :dateKey AND source = :source AND isDeleted = 0 LIMIT 1")
    suspend fun findSleepByDateAndSource(dateKey: String, source: String): SleepSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSleep(session: SleepSessionEntity)

    @Query("UPDATE sleep_sessions SET isDeleted = 1, updatedAt = :nowMs, synced = 0 WHERE id = :id")
    suspend fun softDeleteSleep(id: String, nowMs: Long = System.currentTimeMillis())

    // --- Water ---
    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey AND isDeleted = 0 ORDER BY loggedAtEpochMs DESC")
    fun observeWaterForDate(dateKey: String): Flow<List<WaterLogEntity>>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_logs WHERE dateKey = :dateKey AND isDeleted = 0")
    suspend fun getWaterTotalForDate(dateKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWater(log: WaterLogEntity)

    @Query("UPDATE water_logs SET isDeleted = 1, updatedAt = :nowMs, synced = 0 WHERE id = :id")
    suspend fun softDeleteWater(id: String, nowMs: Long = System.currentTimeMillis())

    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey AND isDeleted = 0 ORDER BY loggedAtEpochMs DESC LIMIT 1")
    suspend fun getLatestWaterForDate(dateKey: String): WaterLogEntity?

    // --- Meals (Food Catalog Presets) ---
    @Query("SELECT * FROM meals WHERE isDeleted = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeMeals(): Flow<List<MealEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeal(meal: MealEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMealsIgnore(meals: List<MealEntity>)

    @Query("UPDATE meals SET isDeleted = 1, updatedAt = :nowMs, synced = 0 WHERE id = :id")
    suspend fun softDeleteMeal(id: String, nowMs: Long = System.currentTimeMillis())

    // --- Food Logs ---
    @Query("SELECT * FROM food_logs WHERE dateKey = :dateKey AND isDeleted = 0 ORDER BY loggedAtEpochMs DESC")
    fun observeFoodForDate(dateKey: String): Flow<List<FoodLogEntity>>

    @Query("SELECT * FROM food_logs WHERE dateKey = :dateKey AND isDeleted = 0")
    suspend fun getFoodForDate(dateKey: String): List<FoodLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodLog(log: FoodLogEntity)

    @Query("UPDATE food_logs SET isDeleted = 1, updatedAt = :nowMs, synced = 0 WHERE id = :id")
    suspend fun softDeleteFoodLog(id: String, nowMs: Long = System.currentTimeMillis())

    // --- Medications ---
    @Query("SELECT * FROM medications WHERE isActive = 1 AND isDeleted = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeMedications(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE isActive = 1 AND isDeleted = 0 ORDER BY name COLLATE NOCASE ASC")
    suspend fun getMedications(): List<MedicationEntity>

    @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
    suspend fun getMedicationById(id: String): MedicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedication(med: MedicationEntity)

    @Query("UPDATE medications SET isDeleted = 1, isActive = 0, updatedAt = :nowMs, synced = 0 WHERE id = :id")
    suspend fun softDeleteMedication(id: String, nowMs: Long = System.currentTimeMillis())

    // --- Med Logs ---
    @Query("SELECT * FROM med_logs WHERE dateKey = :dateKey AND isDeleted = 0")
    fun observeMedLogsForDate(dateKey: String): Flow<List<MedLogEntity>>

    @Query("SELECT * FROM med_logs WHERE dateKey = :dateKey AND isDeleted = 0")
    suspend fun getMedLogsForDate(dateKey: String): List<MedLogEntity>

    @Query("SELECT * FROM med_logs WHERE medicationId = :medicationId AND dateKey = :dateKey AND doseIndex = :doseIndex LIMIT 1")
    suspend fun findMedLog(medicationId: String, dateKey: String, doseIndex: Int = 0): MedLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedLog(log: MedLogEntity)

    @Update
    suspend fun updateMedLog(log: MedLogEntity)

    // --- Health Connect Activity ---
    @Query("SELECT * FROM daily_activity_metrics WHERE dateKey = :dateKey LIMIT 1")
    fun observeActivityMetrics(dateKey: String): Flow<DailyActivityMetricsEntity?>

    @Query("SELECT * FROM daily_activity_metrics WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getActivityMetrics(dateKey: String): DailyActivityMetricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivityMetrics(metrics: DailyActivityMetricsEntity)

    @Query("SELECT * FROM activity_sessions WHERE dateKey = :dateKey AND isDeleted = 0 ORDER BY startEpochMs DESC")
    fun observeActivitySessions(dateKey: String): Flow<List<ActivitySessionEntity>>

    @Query("SELECT * FROM activity_sessions WHERE dateKey = :dateKey AND isDeleted = 0")
    suspend fun getActivitySessionsForDate(dateKey: String): List<ActivitySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivitySessions(sessions: List<ActivitySessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivitySession(session: ActivitySessionEntity)

    @Query("UPDATE activity_sessions SET isDeleted = 1, updatedAt = :nowMs, synced = 0 WHERE id = :id")
    suspend fun softDeleteActivitySession(id: String, nowMs: Long = System.currentTimeMillis())

    // --- Blood Pressure (Omron via Health Connect + manual) ---
    @Query("SELECT * FROM blood_pressure_logs WHERE isDeleted = 0 ORDER BY recordedAtEpochMs DESC LIMIT 100")
    fun observeRecentBloodPressure(): Flow<List<BloodPressureEntity>>

    @Query("SELECT * FROM blood_pressure_logs WHERE dateKey = :dateKey AND isDeleted = 0 ORDER BY recordedAtEpochMs DESC")
    fun observeBloodPressureForDate(dateKey: String): Flow<List<BloodPressureEntity>>

    @Query("SELECT * FROM blood_pressure_logs WHERE isDeleted = 0 ORDER BY recordedAtEpochMs DESC LIMIT 1")
    suspend fun getLatestBloodPressure(): BloodPressureEntity?

    @Query("SELECT * FROM blood_pressure_logs WHERE dateKey >= :startDateKey AND isDeleted = 0 ORDER BY recordedAtEpochMs ASC")
    suspend fun getBloodPressureSince(startDateKey: String): List<BloodPressureEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBloodPressure(entries: List<BloodPressureEntity>)

    @Query("UPDATE blood_pressure_logs SET isDeleted = 1, updatedAt = :nowMs, synced = 0 WHERE id = :id")
    suspend fun softDeleteBloodPressure(id: String, nowMs: Long = System.currentTimeMillis())

    // --- Range queries for Trends Graphs ---
    @Query("SELECT * FROM sleep_sessions WHERE dateKey >= :startDateKey AND isDeleted = 0")
    suspend fun getSleepSince(startDateKey: String): List<SleepSessionEntity>

    @Query("SELECT * FROM water_logs WHERE dateKey >= :startDateKey AND isDeleted = 0")
    suspend fun getWaterSince(startDateKey: String): List<WaterLogEntity>

    @Query("SELECT * FROM food_logs WHERE dateKey >= :startDateKey AND isDeleted = 0")
    suspend fun getFoodSince(startDateKey: String): List<FoodLogEntity>

    @Query("SELECT * FROM med_logs WHERE dateKey >= :startDateKey AND isDeleted = 0")
    suspend fun getMedLogsSince(startDateKey: String): List<MedLogEntity>

    @Query("SELECT * FROM daily_activity_metrics WHERE dateKey >= :startDateKey")
    suspend fun getActivityMetricsSince(startDateKey: String): List<DailyActivityMetricsEntity>

    // --- Productivity Tasks & Time Tracking ---
    @Query("SELECT * FROM tasks WHERE dateKey = :dateKey AND isDeleted = 0 ORDER BY isDone ASC, isImportant DESC, updatedAt DESC")
    fun observeTasksForDate(dateKey: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dateKey BETWEEN :startDateKey AND :endDateKey AND isDeleted = 0")
    suspend fun getTasksBetween(startDateKey: String, endDateKey: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE dateKey >= :startDateKey AND isDeleted = 0")
    suspend fun getTasksSince(startDateKey: String): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Query("UPDATE tasks SET isDeleted = 1, updatedAt = :nowMs, synced = 0 WHERE id = :id")
    suspend fun softDeleteTask(id: String, nowMs: Long = System.currentTimeMillis())

    @Query("SELECT * FROM task_time_logs WHERE dateKey = :dateKey AND isDeleted = 0 ORDER BY startEpochMs DESC")
    fun observeTaskLogsForDate(dateKey: String): Flow<List<TaskTimeLogEntity>>

    @Query("SELECT * FROM task_time_logs WHERE isRunning = 1 AND isDeleted = 0 LIMIT 1")
    fun observeRunningTaskLog(): Flow<TaskTimeLogEntity?>

    @Query("SELECT * FROM task_time_logs WHERE isRunning = 1 AND isDeleted = 0")
    suspend fun getRunningTaskLogs(): List<TaskTimeLogEntity>

    @Query("SELECT * FROM task_time_logs WHERE dateKey BETWEEN :startDateKey AND :endDateKey AND isDeleted = 0")
    suspend fun getTaskLogsBetween(startDateKey: String, endDateKey: String): List<TaskTimeLogEntity>

    @Query("SELECT * FROM task_time_logs WHERE dateKey >= :startDateKey AND isDeleted = 0")
    suspend fun getTaskLogsSince(startDateKey: String): List<TaskTimeLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskLog(log: TaskTimeLogEntity)

    @Query("UPDATE task_time_logs SET isDeleted = 1, isRunning = 0, updatedAt = :nowMs, synced = 0 WHERE id = :id")
    suspend fun softDeleteTaskLog(id: String, nowMs: Long = System.currentTimeMillis())

    // --- Settings ---
    @Query("SELECT * FROM app_settings WHERE id = :id LIMIT 1")
    fun observeSettings(id: String = SettingsEntity.DEFAULT_ID): Flow<SettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = :id LIMIT 1")
    suspend fun getSettings(id: String = SettingsEntity.DEFAULT_ID): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)
}
