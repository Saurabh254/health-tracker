package com.healthtracker.data.repository

import android.content.Context
import com.healthtracker.data.DateKeys
import com.healthtracker.data.db.HealthDao
import com.healthtracker.data.model.ActivitySessionEntity
import com.healthtracker.data.model.BloodPressureEntity
import com.healthtracker.data.model.DailyActivityMetricsEntity
import com.healthtracker.data.model.FoodLogEntity
import com.healthtracker.data.model.MealEntity
import com.healthtracker.data.model.MedLogEntity
import com.healthtracker.data.model.MedicationEntity
import com.healthtracker.data.model.SettingsEntity
import com.healthtracker.data.model.SleepSessionEntity
import com.healthtracker.data.model.SleepSource
import com.healthtracker.data.model.TaskEntity
import com.healthtracker.data.model.TaskTimeLogEntity
import com.healthtracker.data.model.WaterLogEntity
import com.healthtracker.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import kotlin.math.roundToInt

data class LimitAlert(
    val metric: String,
    val detail: String
)

data class DailySnapshot(
    val dateKey: String,
    val sleepDurationMs: Long,
    val isSleepActive: Boolean,
    val waterMl: Int,
    val waterGoalMl: Int,
    val sleepGoalMinutes: Int,
    val medsTaken: Int,
    val medsTotal: Int,
    val calories: Int,
    val calorieGoal: Int,
    val proteinG: Float,
    val proteinGoalG: Int = 120,
    val proteinIsCap: Boolean = false,
    val proteinMode: String = SettingsEntity.PROTEIN_MODE_MANUAL,
    val heightCm: Float = 0f,
    val weightKg: Float = 0f,
    val carbsG: Float,
    val fatG: Float,
    val fatGoalG: Int,
    val sodiumMg: Int,
    val sodiumGoalMg: Int,
    val steps: Long,
    val latestSystolic: Int? = null,
    val latestDiastolic: Int? = null,
    val latestPulseBpm: Int? = null,
    val latestBpRecordedAtMs: Long? = null,
    val tasksDone: Int = 0,
    val tasksTotal: Int = 0,
    val focusMinutes: Long = 0L,
    val lowStockMedCount: Int = 0,
    val topReminderTitle: String? = null,
    val topReminderDetail: String? = null,
    val yesterdaySummaryLine: String? = null
) {
    val overCalorieLimit: Boolean get() = calorieGoal > 0 && calories > calorieGoal
    val overProteinLimit: Boolean get() = proteinIsCap && proteinGoalG > 0 && proteinG > proteinGoalG
    val overFatLimit: Boolean get() = fatGoalG > 0 && fatG > fatGoalG
    val overSodiumLimit: Boolean get() = sodiumGoalMg > 0 && sodiumMg > sodiumGoalMg
    val hasAnyOverLimit: Boolean get() = overCalorieLimit || overProteinLimit || overFatLimit || overSodiumLimit
}

enum class BpCategory(val label: String) {
    NORMAL("Normal"),
    ELEVATED("Elevated"),
    HIGH_STAGE_1("High S1"),
    HIGH_STAGE_2("High S2")
}

object BpClassifier {
    fun classify(systolic: Double, diastolic: Double): BpCategory = when {
        systolic >= 140.0 || diastolic >= 90.0 -> BpCategory.HIGH_STAGE_2
        systolic >= 130.0 || diastolic >= 80.0 -> BpCategory.HIGH_STAGE_1
        systolic >= 120.0 && diastolic < 80.0 -> BpCategory.ELEVATED
        else -> BpCategory.NORMAL
    }
}

data class DailyTrendPoint(
    val dateKey: String,
    val shortLabel: String,
    val sleepHours: Float = 0f,
    val steps: Long = 0L,
    val calories: Int = 0,
    val proteinG: Float = 0f,
    val carbsG: Float = 0f,
    val fatG: Float = 0f,
    val sodiumMg: Int = 0,
    val waterMl: Int = 0,
    val medsTaken: Int = 0,
    val medsTotal: Int = 0,
    val screenTimeMinutes: Long = 0L
)

data class YesterdayRecap(
    val dateKey: String,
    val sleepDurationMs: Long,
    val sleepGoalMinutes: Int,
    val waterMl: Int,
    val waterGoalMl: Int,
    val steps: Long,
    val activeCaloriesKcal: Double = 0.0,
    val calories: Int,
    val calorieGoal: Int,
    val fatG: Float,
    val fatGoalG: Int,
    val sodiumMg: Int,
    val sodiumGoalMg: Int,
    val medsTaken: Int,
    val medsTotal: Int,
    val tasksDone: Int,
    val tasksTotal: Int,
    val focusMinutes: Long
) {
    val goalsMet: Int
        get() {
            var met = 0
            if (sleepGoalMinutes > 0 && sleepDurationMs / 60_000L >= (sleepGoalMinutes * 0.85f).toLong()) met++
            if (waterGoalMl > 0 && waterMl >= (waterGoalMl * 0.85f).toInt()) met++
            if (steps >= 6000L) met++
            if (calorieGoal > 0 && calories in 1..calorieGoal && sodiumMg <= sodiumGoalMg && fatG <= fatGoalG) met++
            if (medsTotal > 0 && medsTaken == medsTotal) met++
            if (tasksTotal > 0 && tasksDone == tasksTotal) met++
            return met
        }

    val goalsTracked: Int
        get() {
            var count = 4 // sleep, water, steps, food
            if (medsTotal > 0) count++
            if (tasksTotal > 0) count++
            return count
        }

    fun compactLine(): String {
        val parts = mutableListOf<String>()
        if (sleepDurationMs > 0L) parts.add("Sleep ${DateKeys.formatDurationMs(sleepDurationMs)}")
        if (waterMl > 0) parts.add("${waterMl}ml")
        if (calories > 0) parts.add("${calories}kcal")
        if (tasksTotal > 0) parts.add("Tasks $tasksDone/$tasksTotal")
        return if (parts.isEmpty()) "No data logged" else parts.joinToString(" · ")
    }
}

data class TrendsData(
    val days: List<DailyTrendPoint>,
    val bloodPressure: List<BloodPressureEntity>
)

data class CalendarDaySummary(
    val dateKey: String,
    val totalMinutes: Long,
    val tasksDone: Int,
    val tasksTotal: Int,
    val tasks: List<TaskEntity> = emptyList()
)

data class ProductivityTrendDay(
    val dateKey: String,
    val shortLabel: String,
    val focusMinutes: Long,
    val tasksDone: Int,
    val tasksTotal: Int
)

data class ProductivityTrends(
    val days: List<ProductivityTrendDay>,
    val minutesByCategory: Map<String, Long>
)

data class HeatmapDay(
    val dateKey: String,
    val level: Int // 0..4 GitHub-style intensity
)

data class StreakSummary(
    val waterDays: Int = 0,
    val medsDays: Int = 0,
    val tasksDays: Int = 0,
    val stepsDays: Int = 0,
    val heatmap: List<HeatmapDay> = emptyList(),
    val activeDays: Int = 0
) {
    val hasAny: Boolean get() = waterDays > 0 || medsDays > 0 || tasksDays > 0 || stepsDays > 0
}

data class MedicationStatus(
    val medication: MedicationEntity,
    val takenDoses: Map<Int, Long> = emptyMap()
) {
    val totalDoses: Int get() = medication.dosesPerDay.coerceAtLeast(1)
    val takenCount: Int get() = takenDoses.keys.count { it in 0 until totalDoses }
    val taken: Boolean get() = takenCount >= totalDoses
    val takenAtEpochMs: Long? get() = takenDoses.values.maxOrNull()
    val pendingDoseIndices: List<Int> get() = (0 until totalDoses).filter { it !in takenDoses }
}

/**
 * Computes any exceeded daily intake or screen-time limits cleanly for UI banners and tests.
 */
object LimitChecker {
    fun evaluate(
        calories: Int,
        calorieGoal: Int,
        fatG: Float,
        fatGoalG: Int,
        sodiumMg: Int,
        sodiumGoalMg: Int,
        screenTimeMinutes: Long,
        screenTimeLimitMinutes: Int,
        proteinG: Float = 0f,
        proteinGoalG: Int = 0,
        proteinIsCap: Boolean = false
    ): List<LimitAlert> {
        val alerts = mutableListOf<LimitAlert>()
        if (calorieGoal > 0 && calories > calorieGoal) {
            alerts.add(LimitAlert("Calories", "+${calories - calorieGoal} kcal over"))
        }
        if (proteinIsCap && proteinGoalG > 0 && proteinG > proteinGoalG) {
            alerts.add(LimitAlert("Protein", "+${(proteinG - proteinGoalG).roundToInt()}g over"))
        }
        if (fatGoalG > 0 && fatG > fatGoalG) {
            alerts.add(LimitAlert("Fat", "+${(fatG - fatGoalG).roundToInt()}g over"))
        }
        if (sodiumGoalMg > 0 && sodiumMg > sodiumGoalMg) {
            alerts.add(LimitAlert("Sodium", "+${sodiumMg - sodiumGoalMg} mg over"))
        }
        if (screenTimeLimitMinutes > 0 && screenTimeMinutes > screenTimeLimitMinutes) {
            val overMin = screenTimeMinutes - screenTimeLimitMinutes
            alerts.add(LimitAlert("Screen", "+${DateKeys.formatDurationMinutes(overMin)} over"))
        }
        return alerts
    }
}

/**
 * Local-first repository backed by Room.
 * Sync metadata (`id`, `updatedAt`, `synced`, `isDeleted`) makes it ready for a future Supabase layer.
 */
class HealthRepository(
    private val context: Context,
    private val dao: HealthDao
) {
    // --- Reactive Streams ---
    fun observeRecentSleep(): Flow<List<SleepSessionEntity>> = dao.observeRecentSleep()
    fun observeSleepForDate(dateKey: String): Flow<List<SleepSessionEntity>> = dao.observeSleepForDate(dateKey)
    fun observeActiveSleep(): Flow<SleepSessionEntity?> = dao.observeActiveSleep()
    fun observeWaterForDate(dateKey: String): Flow<List<WaterLogEntity>> = dao.observeWaterForDate(dateKey)
    fun observeMeals(): Flow<List<MealEntity>> = dao.observeMeals()
    fun observeFoodForDate(dateKey: String): Flow<List<FoodLogEntity>> = dao.observeFoodForDate(dateKey)
    fun observeMedications(): Flow<List<MedicationEntity>> = dao.observeMedications()
    fun observeMedLogsForDate(dateKey: String): Flow<List<MedLogEntity>> = dao.observeMedLogsForDate(dateKey)
    fun observeActivityMetrics(dateKey: String): Flow<DailyActivityMetricsEntity?> = dao.observeActivityMetrics(dateKey)
    fun observeActivitySessions(dateKey: String): Flow<List<ActivitySessionEntity>> = dao.observeActivitySessions(dateKey)
    fun observeRecentBloodPressure(): Flow<List<BloodPressureEntity>> = dao.observeRecentBloodPressure()
    fun observeBloodPressureForDate(dateKey: String): Flow<List<BloodPressureEntity>> = dao.observeBloodPressureForDate(dateKey)
    fun observeTasksForDate(dateKey: String): Flow<List<TaskEntity>> = dao.observeTasksForDate(dateKey)
    fun observeTaskLogsForDate(dateKey: String): Flow<List<TaskTimeLogEntity>> = dao.observeTaskLogsForDate(dateKey)
    fun observeRunningTaskLog(): Flow<TaskTimeLogEntity?> = dao.observeRunningTaskLog()
    fun observeSettings(): Flow<SettingsEntity> = dao.observeSettings().map { it ?: SettingsEntity() }

    // --- Sleep ---
    suspend fun startSleepMode(nowMs: Long = System.currentTimeMillis()): SleepSessionEntity {
        val existing = dao.getActiveSleep()
        if (existing != null) return existing
        val session = SleepSessionEntity(
            dateKey = DateKeys.formatDateKey(nowMs),
            startEpochMs = nowMs,
            endEpochMs = null,
            source = SleepSource.MANUAL_MODE,
            isActive = true,
            updatedAt = nowMs,
            synced = false
        )
        dao.upsertSleep(session)
        notifyWidgets()
        return session
    }

    suspend fun endActiveSleep(nowMs: Long = System.currentTimeMillis()): SleepSessionEntity? {
        val active = dao.getActiveSleep() ?: return null
        val wakeDateKey = DateKeys.formatDateKey(nowMs)
        val finished = active.copy(
            dateKey = wakeDateKey,
            endEpochMs = nowMs.coerceAtLeast(active.startEpochMs),
            isActive = false,
            updatedAt = nowMs,
            synced = false
        )
        dao.upsertSleep(finished)
        notifyWidgets()
        return finished
    }

    suspend fun endActiveSleepIfElapsed(
        minElapsedMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): SleepSessionEntity? {
        val active = dao.getActiveSleep() ?: return null
        if (nowMs - active.startEpochMs < minElapsedMs) return null
        return endActiveSleep(nowMs)
    }

    suspend fun importSleepSession(
        dateKey: String,
        startEpochMs: Long,
        endEpochMs: Long,
        source: String,
        stableId: String? = null
    ) {
        if (endEpochMs <= startEpochMs) return
        val existingOnDate = dao.getSleepForDate(dateKey).filter { !it.isActive && it.endEpochMs != null }
        // Prevent duplicate rows when Health Connect echoes back a Sleep Mode session (or overlaps heavily)
        val overlapping = existingOnDate.firstOrNull { ex ->
            ex.id != stableId && sleepWindowsMatch(ex.startEpochMs, ex.endEpochMs ?: ex.startEpochMs, startEpochMs, endEpochMs)
        }
        if (overlapping != null) {
            // Prefer keeping Sleep Mode locally; skip importing the echoed Health Connect duplicate
            if (overlapping.source == SleepSource.MANUAL_MODE && source == SleepSource.HEALTH_CONNECT) {
                return
            }
            if (overlapping.source == source) {
                return
            }
        }
        val existing = if (stableId == null) dao.findSleepByDateAndSource(dateKey, source) else null
        val nowMs = System.currentTimeMillis()
        val session = SleepSessionEntity(
            id = stableId ?: existing?.id ?: java.util.UUID.randomUUID().toString(),
            dateKey = dateKey,
            startEpochMs = startEpochMs,
            endEpochMs = endEpochMs,
            source = source,
            isActive = false,
            updatedAt = nowMs,
            synced = false
        )
        dao.upsertSleep(session)
        notifyWidgets()
    }

    private fun sleepWindowsMatch(s1: Long, e1: Long, s2: Long, e2: Long): Boolean {
        val nearStart = kotlin.math.abs(s1 - s2) <= 15 * 60_000L
        val nearEnd = kotlin.math.abs(e1 - e2) <= 15 * 60_000L
        if (nearStart && nearEnd) return true
        val overlap = (kotlin.math.min(e1, e2) - kotlin.math.max(s1, s2)).coerceAtLeast(0L)
        val shorter = kotlin.math.min((e1 - s1).coerceAtLeast(1L), (e2 - s2).coerceAtLeast(1L))
        return overlap.toFloat() / shorter.toFloat() >= 0.7f
    }

    /**
     * One-time safe cleanup removing echoed Health Connect sleep duplicates that match an existing Sleep Mode session.
     */
    suspend fun cleanupDuplicateSleepSessions() {
        val since = DateKeys.shiftDays(DateKeys.today(), -90)
        val byDate = dao.getSleepSince(since).groupBy { it.dateKey }
        byDate.forEach { (_, sessions) ->
            val sleepMode = sessions.filter { it.source == SleepSource.MANUAL_MODE && it.endEpochMs != null }
            val hcCopies = sessions.filter { it.source == SleepSource.HEALTH_CONNECT && it.endEpochMs != null }
            hcCopies.forEach { hc ->
                val dup = sleepMode.any { sm ->
                    sleepWindowsMatch(sm.startEpochMs, sm.endEpochMs!!, hc.startEpochMs, hc.endEpochMs!!)
                }
                if (dup) dao.softDeleteSleep(hc.id)
            }
        }
    }

    suspend fun deleteSleep(id: String) {
        dao.softDeleteSleep(id)
        notifyWidgets()
    }

    suspend fun saveSleepSession(
        existingId: String?,
        dateKey: String,
        startEpochMs: Long,
        endEpochMs: Long
    ) {
        if (endEpochMs <= startEpochMs) return
        val session = SleepSessionEntity(
            id = existingId ?: java.util.UUID.randomUUID().toString(),
            dateKey = dateKey,
            startEpochMs = startEpochMs,
            endEpochMs = endEpochMs,
            source = SleepSource.MANUAL_MODE,
            isActive = false,
            updatedAt = System.currentTimeMillis(),
            synced = false
        )
        dao.upsertSleep(session)
        notifyWidgets()
    }

    // --- Health Connect Activity ---
    suspend fun saveActivitySync(
        metrics: DailyActivityMetricsEntity,
        sessions: List<ActivitySessionEntity>
    ) {
        dao.upsertActivityMetrics(metrics)
        if (sessions.isNotEmpty()) {
            // Preserve user-edited titles/calories/steps on synced sessions (synced == false)
            val existingById = dao.getActivitySessionsForDate(metrics.dateKey).associateBy { it.id }
            val merged = sessions.map { incoming ->
                val ex = existingById[incoming.id]
                if (ex != null && !ex.synced) {
                    ex.copy(steps = if (ex.steps > 0L) ex.steps else incoming.steps)
                } else {
                    incoming
                }
            }
            dao.upsertActivitySessions(merged)
        }
        notifyWidgets()
    }

    suspend fun updateActivitySession(
        existing: ActivitySessionEntity,
        title: String,
        caloriesKcal: Double,
        steps: Long
    ) {
        dao.upsertActivitySession(
            existing.copy(
                title = title.trim().ifBlank { existing.title },
                caloriesKcal = caloriesKcal.coerceAtLeast(0.0),
                steps = steps.coerceAtLeast(0L),
                updatedAt = System.currentTimeMillis(),
                synced = false // Marks as user-edited so re-sync keeps the corrected kcal
            )
        )
        notifyWidgets()
    }

    suspend fun saveManualActivitySession(
        dateKey: String,
        title: String,
        exerciseType: Int,
        startEpochMs: Long,
        endEpochMs: Long,
        caloriesKcal: Double,
        sourcePackage: String
    ) {
        if (endEpochMs <= startEpochMs) return
        dao.upsertActivitySession(
            ActivitySessionEntity(
                id = java.util.UUID.randomUUID().toString(),
                dateKey = dateKey,
                title = title.trim().ifBlank { "Workout" },
                exerciseType = exerciseType,
                startEpochMs = startEpochMs,
                endEpochMs = endEpochMs,
                caloriesKcal = caloriesKcal.coerceAtLeast(0.0),
                sourcePackage = sourcePackage,
                updatedAt = System.currentTimeMillis(),
                synced = false
            )
        )
        notifyWidgets()
    }

    suspend fun deleteActivitySession(id: String) {
        dao.softDeleteActivitySession(id)
        notifyWidgets()
    }

    // --- Blood Pressure ---
    suspend fun saveBloodPressure(entries: List<BloodPressureEntity>) {
        if (entries.isEmpty()) return
        dao.upsertBloodPressure(entries)
        notifyWidgets()
    }

    suspend fun deleteBloodPressure(id: String) {
        dao.softDeleteBloodPressure(id)
        notifyWidgets()
    }

    // --- Trends Aggregation ---
    suspend fun getTrendsData(
        dayCount: Int,
        screenTimeByDate: Map<String, Long> = emptyMap()
    ): TrendsData {
        val today = DateKeys.today()
        val startDate = DateKeys.shiftDays(today, -(dayCount - 1))
        val sleepMap = dao.getSleepSince(startDate).groupBy { it.dateKey }
        val waterMap = dao.getWaterSince(startDate).groupBy { it.dateKey }
        val foodMap = dao.getFoodSince(startDate).groupBy { it.dateKey }
        val medLogsMap = dao.getMedLogsSince(startDate).groupBy { it.dateKey }
        val activeMeds = dao.getMedications()
        val medsCount = activeMeds.sumOf { it.dosesPerDay.coerceAtLeast(1) }
        val activityMap = dao.getActivityMetricsSince(startDate).associateBy { it.dateKey }
        val bpList = dao.getBloodPressureSince(startDate)

        val points = (0 until dayCount).map { idx ->
            val key = DateKeys.shiftDays(startDate, idx)
            val food = foodMap[key].orEmpty()
            val sleepMs = sleepMap[key].orEmpty().sumOf { it.durationMs() }
            val label = key.takeLast(2).trimStart('0').ifEmpty { key.takeLast(1) }
            DailyTrendPoint(
                dateKey = key,
                shortLabel = label,
                sleepHours = sleepMs / 3_600_000f,
                steps = activityMap[key]?.steps ?: 0L,
                calories = food.sumOf { it.calories },
                proteinG = food.sumOf { it.proteinG.toDouble() }.toFloat(),
                carbsG = food.sumOf { it.carbsG.toDouble() }.toFloat(),
                fatG = food.sumOf { it.fatG.toDouble() }.toFloat(),
                sodiumMg = food.sumOf { it.sodiumMg },
                waterMl = waterMap[key].orEmpty().sumOf { it.amountMl },
                medsTaken = medLogsMap[key].orEmpty()
                    .count { log ->
                        val med = activeMeds.find { it.id == log.medicationId }
                        med != null && log.doseIndex in 0 until med.dosesPerDay.coerceAtLeast(1)
                    }.coerceAtMost(medsCount),
                medsTotal = medsCount,
                screenTimeMinutes = screenTimeByDate[key] ?: 0L
            )
        }
        return TrendsData(days = points, bloodPressure = bpList)
    }

    // --- Water ---
    suspend fun addWater(amountMl: Int, dateKey: String = DateKeys.today()) {
        if (amountMl <= 0) return
        dao.insertWater(
            WaterLogEntity(
                dateKey = dateKey,
                amountMl = amountMl,
                loggedAtEpochMs = System.currentTimeMillis()
            )
        )
        notifyWidgets()
    }

    suspend fun undoLastWater(dateKey: String = DateKeys.today()) {
        val latest = dao.getLatestWaterForDate(dateKey) ?: return
        dao.softDeleteWater(latest.id)
        notifyWidgets()
    }

    suspend fun deleteWater(id: String) {
        dao.softDeleteWater(id)
        notifyWidgets()
    }

    // --- Meals (Food Catalog CRUD) & Food Logs ---
    suspend fun seedIndianFoodPresetsIfNeeded() {
        val prefs = context.getSharedPreferences("preset_seed_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("indian_food_v3", false)) return
        dao.insertMealsIgnore(com.healthtracker.data.model.IndianFoodPresets.all())
        prefs.edit().putBoolean("indian_food_v3", true).apply()
    }

    suspend fun saveMeal(meal: MealEntity, logImmediatelyDateKey: String? = null) {
        val updated = meal.copy(updatedAt = System.currentTimeMillis(), synced = false)
        dao.upsertMeal(updated)
        if (logImmediatelyDateKey != null) {
            logMeal(updated, logImmediatelyDateKey, multiplier = 1f)
        }
    }

    suspend fun deleteMeal(id: String) {
        dao.softDeleteMeal(id)
    }

    suspend fun logMeal(
        meal: MealEntity,
        dateKey: String = DateKeys.today(),
        multiplier: Float = 1f
    ) {
        val factor = multiplier.coerceAtLeast(0.1f)
        val displayName = if (factor == 1f) {
            meal.name
        } else {
            val formatted = if (factor % 1f == 0f) "${factor.toInt()}×" else "${factor}×"
            "${meal.name} ($formatted)"
        }
        dao.insertFoodLog(
            FoodLogEntity(
                mealId = meal.id,
                dateKey = dateKey,
                name = displayName,
                calories = (meal.calories * factor).roundToInt(),
                proteinG = meal.proteinG * factor,
                carbsG = meal.carbsG * factor,
                fatG = meal.fatG * factor,
                fiberG = meal.fiberG * factor,
                sodiumMg = (meal.sodiumMg * factor).roundToInt(),
                loggedAtEpochMs = System.currentTimeMillis()
            )
        )
        notifyWidgets()
    }

    suspend fun deleteFoodLog(id: String) {
        dao.softDeleteFoodLog(id)
        notifyWidgets()
    }

    suspend fun updateFoodLogQuantity(log: FoodLogEntity, baseMeal: MealEntity?, newMultiplier: Float) {
        val factor = newMultiplier.coerceIn(0.1f, 20f)
        val updated = if (baseMeal != null) {
            val formatted = if (factor % 1f == 0f) "${factor.toInt()}×" else "${String.format(java.util.Locale.US, "%.2f", factor).trimEnd('0').trimEnd('.')}×"
            val displayName = if (factor == 1f) baseMeal.name else "${baseMeal.name} ($formatted)"
            log.copy(
                name = displayName,
                calories = (baseMeal.calories * factor).roundToInt(),
                proteinG = baseMeal.proteinG * factor,
                carbsG = baseMeal.carbsG * factor,
                fatG = baseMeal.fatG * factor,
                fiberG = baseMeal.fiberG * factor,
                sodiumMg = (baseMeal.sodiumMg * factor).roundToInt(),
                updatedAt = System.currentTimeMillis(),
                synced = false
            )
        } else {
            // Fallback scaling directly from existing logged values when preset was deleted
            val formatted = if (factor % 1f == 0f) "${factor.toInt()}×" else "${String.format(java.util.Locale.US, "%.2f", factor).trimEnd('0').trimEnd('.')}×"
            val baseName = log.name.substringBeforeLast(" (").ifBlank { log.name }
            log.copy(
                name = if (factor == 1f) baseName else "$baseName ($formatted)",
                calories = (log.calories * factor).roundToInt(),
                proteinG = log.proteinG * factor,
                carbsG = log.carbsG * factor,
                fatG = log.fatG * factor,
                fiberG = log.fiberG * factor,
                sodiumMg = (log.sodiumMg * factor).roundToInt(),
                updatedAt = System.currentTimeMillis(),
                synced = false
            )
        }
        dao.insertFoodLog(updated)
        notifyWidgets()
    }

    // --- Medications ---
    suspend fun saveMedication(med: MedicationEntity) {
        dao.upsertMedication(med.copy(updatedAt = System.currentTimeMillis(), synced = false))
        notifyWidgets()
    }

    suspend fun refillMedication(id: String, addUnits: Int) {
        if (addUnits <= 0) return
        val med = dao.getMedicationById(id) ?: return
        dao.upsertMedication(
            med.copy(
                stockCount = (med.stockCount + addUnits).coerceAtLeast(0),
                updatedAt = System.currentTimeMillis(),
                synced = false
            )
        )
    }

    suspend fun deleteMedication(id: String) {
        dao.softDeleteMedication(id)
        notifyWidgets()
    }

    suspend fun toggleMedTaken(
        medicationId: String,
        dateKey: String = DateKeys.today(),
        doseIndex: Int = 0
    ): Boolean {
        val nowMs = System.currentTimeMillis()
        val existing = dao.findMedLog(medicationId, dateKey, doseIndex)
        val nowTaken: Boolean
        if (existing == null) {
            dao.upsertMedLog(
                MedLogEntity(
                    medicationId = medicationId,
                    dateKey = dateKey,
                    doseIndex = doseIndex,
                    takenAtEpochMs = nowMs,
                    updatedAt = nowMs,
                    synced = false,
                    isDeleted = false
                )
            )
            nowTaken = true
        } else {
            val nextDeleted = !existing.isDeleted
            dao.updateMedLog(
                existing.copy(
                    isDeleted = nextDeleted,
                    takenAtEpochMs = if (!nextDeleted) nowMs else existing.takenAtEpochMs,
                    updatedAt = nowMs,
                    synced = false
                )
            )
            nowTaken = !nextDeleted
        }
        // Adjust remaining stock by 1 pill per individual dose taken/undone
        val med = dao.getMedicationById(medicationId)
        if (med != null && (med.stockCount > 0 || !nowTaken)) {
            val delta = if (nowTaken) -1 else 1
            val updatedStock = (med.stockCount + delta).coerceAtLeast(0)
            dao.upsertMedication(med.copy(stockCount = updatedStock, updatedAt = nowMs, synced = false))
        }
        notifyWidgets()
        return nowTaken
    }

    suspend fun getMedicationStatuses(dateKey: String = DateKeys.today()): List<MedicationStatus> {
        val meds = dao.getMedications()
        val logsByMed = dao.getMedLogsForDate(dateKey).groupBy { it.medicationId }
        return meds.map { med ->
            val doseMap = logsByMed[med.id].orEmpty().associate { it.doseIndex to it.takenAtEpochMs }
            MedicationStatus(
                medication = med,
                takenDoses = doseMap
            )
        }
    }

    // --- Productivity Tasks & Time Tracking ---
    suspend fun saveTask(task: TaskEntity) {
        dao.upsertTask(task.copy(updatedAt = System.currentTimeMillis(), synced = false))
        notifyWidgets()
    }

    suspend fun toggleTaskDone(task: TaskEntity) {
        dao.upsertTask(task.copy(isDone = !task.isDone, updatedAt = System.currentTimeMillis(), synced = false))
        notifyWidgets()
    }

    suspend fun deleteTask(id: String) {
        val now = System.currentTimeMillis()
        dao.getRunningTaskLogs().filter { it.taskId == id }.forEach {
            dao.upsertTaskLog(it.copy(endEpochMs = now, isRunning = false, updatedAt = now, synced = false))
        }
        dao.softDeleteTask(id, now)
        notifyWidgets()
    }

    suspend fun startTaskTimer(taskId: String, dateKey: String) {
        val now = System.currentTimeMillis()
        // Stop any other running timer so time is never double-counted
        dao.getRunningTaskLogs().forEach { running ->
            dao.upsertTaskLog(
                running.copy(
                    endEpochMs = now.coerceAtLeast(running.startEpochMs),
                    isRunning = false,
                    updatedAt = now,
                    synced = false
                )
            )
        }
        dao.upsertTaskLog(
            TaskTimeLogEntity(
                taskId = taskId,
                dateKey = dateKey,
                startEpochMs = now,
                endEpochMs = null,
                isRunning = true,
                updatedAt = now,
                synced = false
            )
        )
    }

    suspend fun stopRunningTaskTimer() {
        val now = System.currentTimeMillis()
        dao.getRunningTaskLogs().forEach { running ->
            dao.upsertTaskLog(
                running.copy(
                    endEpochMs = now.coerceAtLeast(running.startEpochMs),
                    isRunning = false,
                    updatedAt = now,
                    synced = false
                )
            )
        }
    }

    suspend fun addManualTaskTime(taskId: String, dateKey: String, minutes: Int) {
        if (minutes <= 0) return
        val now = System.currentTimeMillis()
        val durationMs = minutes * 60_000L
        dao.upsertTaskLog(
            TaskTimeLogEntity(
                taskId = taskId,
                dateKey = dateKey,
                startEpochMs = now - durationMs,
                endEpochMs = now,
                isRunning = false,
                updatedAt = now,
                synced = false
            )
        )
        notifyWidgets()
    }

    suspend fun deleteTaskTimeLog(id: String) {
        dao.softDeleteTaskLog(id)
    }

    /** Copies unfinished tasks from the previous day onto [toDateKey], skipping duplicate titles. */
    suspend fun carryOverUnfinishedTasks(toDateKey: String): Int {
        val prevKey = DateKeys.shiftDays(toDateKey, -1)
        val unfinished = dao.getTasksBetween(prevKey, prevKey).filter { !it.isDone }
        if (unfinished.isEmpty()) return 0
        val existingTitles = dao.getTasksBetween(toDateKey, toDateKey)
            .map { it.title.trim().lowercase(Locale.getDefault()) }
            .toSet()
        val now = System.currentTimeMillis()
        var added = 0
        unfinished.forEach { task ->
            if (task.title.trim().lowercase(Locale.getDefault()) !in existingTitles) {
                dao.upsertTask(
                    TaskEntity(
                        title = task.title,
                        category = task.category,
                        effort = task.effort,
                        isImportant = task.isImportant,
                        dateKey = toDateKey,
                        targetMinutes = task.targetMinutes,
                        isDone = false,
                        colorIndex = task.colorIndex,
                        updatedAt = now,
                        synced = false
                    )
                )
                added++
            }
        }
        if (added > 0) notifyWidgets()
        return added
    }

    suspend fun countCarryOverCandidates(toDateKey: String): Int {
        val prevKey = DateKeys.shiftDays(toDateKey, -1)
        val unfinished = dao.getTasksBetween(prevKey, prevKey).filter { !it.isDone }
        if (unfinished.isEmpty()) return 0
        val existingTitles = dao.getTasksBetween(toDateKey, toDateKey)
            .map { it.title.trim().lowercase(Locale.getDefault()) }
            .toSet()
        return unfinished.count { it.title.trim().lowercase(Locale.getDefault()) !in existingTitles }
    }

    suspend fun getCalendarMonthSummary(startDateKey: String, endDateKey: String): Map<String, CalendarDaySummary> {
        val tasks = dao.getTasksBetween(startDateKey, endDateKey).groupBy { it.dateKey }
        val logs = dao.getTaskLogsBetween(startDateKey, endDateKey).groupBy { it.dateKey }
        val allDates = tasks.keys + logs.keys
        return allDates.associateWith { date ->
            val dayTasks = tasks[date].orEmpty()
            val dayLogs = logs[date].orEmpty()
            CalendarDaySummary(
                dateKey = date,
                totalMinutes = dayLogs.sumOf { it.durationMs() } / 60_000L,
                tasksDone = dayTasks.count { it.isDone },
                tasksTotal = dayTasks.size,
                tasks = dayTasks
            )
        }
    }

    suspend fun getProductivityTrends(dayCount: Int): ProductivityTrends {
        val today = DateKeys.today()
        val startDate = DateKeys.shiftDays(today, -(dayCount - 1))
        val tasks = dao.getTasksSince(startDate)
        val logs = dao.getTaskLogsSince(startDate)
        val taskById = tasks.associateBy { it.id }
        val tasksByDate = tasks.groupBy { it.dateKey }
        val logsByDate = logs.groupBy { it.dateKey }

        val days = (0 until dayCount).map { idx ->
            val key = DateKeys.shiftDays(startDate, idx)
            val dt = tasksByDate[key].orEmpty()
            val dl = logsByDate[key].orEmpty()
            val label = key.takeLast(2).trimStart('0').ifEmpty { key.takeLast(1) }
            ProductivityTrendDay(
                dateKey = key,
                shortLabel = label,
                focusMinutes = dl.sumOf { it.durationMs() } / 60_000L,
                tasksDone = dt.count { it.isDone },
                tasksTotal = dt.size
            )
        }

        val byCategory = mutableMapOf<String, Long>()
        logs.forEach { log ->
            val cat = taskById[log.taskId]?.category ?: "Other"
            byCategory[cat] = (byCategory[cat] ?: 0L) + (log.durationMs() / 60_000L)
        }

        return ProductivityTrends(
            days = days,
            minutesByCategory = byCategory.filterValues { it > 0L }
        )
    }

    // --- Settings ---
    suspend fun updateSettings(settings: SettingsEntity) {
        dao.upsertSettings(
            settings.copy(
                id = SettingsEntity.DEFAULT_ID,
                updatedAt = System.currentTimeMillis(),
                synced = false
            )
        )
        notifyWidgets()
    }

    suspend fun updateThemeMode(themeMode: String) {
        val current = dao.getSettings() ?: SettingsEntity()
        dao.upsertSettings(
            current.copy(
                id = SettingsEntity.DEFAULT_ID,
                themeMode = themeMode,
                updatedAt = System.currentTimeMillis(),
                synced = false
            )
        )
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        val current = dao.getSettings() ?: SettingsEntity()
        dao.upsertSettings(
            current.copy(
                id = SettingsEntity.DEFAULT_ID,
                notificationsEnabled = enabled,
                updatedAt = System.currentTimeMillis(),
                synced = false
            )
        )
    }

    suspend fun getSettingsOnce(): SettingsEntity = dao.getSettings() ?: SettingsEntity()

    suspend fun getTasksForDateOnce(dateKey: String = DateKeys.today()): List<TaskEntity> {
        return dao.getTasksBetween(dateKey, dateKey)
    }

    suspend fun getLatestWakeEpochMs(dateKey: String = DateKeys.today()): Long? {
        return dao.getSleepForDate(dateKey).mapNotNull { it.endEpochMs }.maxOrNull()
    }

    suspend fun getStreaks(lookbackDays: Int = 84): StreakSummary {
        val settings = dao.getSettings() ?: SettingsEntity()
        val today = DateKeys.today()
        val start = DateKeys.shiftDays(today, -(lookbackDays - 1))
        val waterByDay = dao.getWaterSince(start).groupBy { it.dateKey }
            .mapValues { (_, list) -> list.sumOf { it.amountMl } }
        val sleepByDay = dao.getSleepSince(start).groupBy { it.dateKey }
            .mapValues { (_, list) -> list.sumOf { it.durationMs() } }
        val activeMeds = dao.getMedications()
        val medsCount = activeMeds.sumOf { it.dosesPerDay.coerceAtLeast(1) }
        val medLogsByDay = dao.getMedLogsSince(start).groupBy { it.dateKey }
            .mapValues { (_, list) ->
                list.count { log ->
                    val med = activeMeds.find { it.id == log.medicationId }
                    med != null && log.doseIndex in 0 until med.dosesPerDay.coerceAtLeast(1)
                }
            }
        val tasksByDay = dao.getTasksSince(start).groupBy { it.dateKey }
        val activityByDay = dao.getActivityMetricsSince(start).associateBy { it.dateKey }

        fun countStreak(predicate: (String) -> Boolean): Int {
            var count = 0
            for (i in 0 until lookbackDays) {
                val key = DateKeys.shiftDays(today, -i)
                if (predicate(key)) {
                    count++
                } else if (i == 0) {
                    continue
                } else {
                    break
                }
            }
            return count
        }

        val waterGoal = (settings.waterGoalMl * 0.85f).toInt()
        val sleepGoalMs = (settings.sleepGoalMinutes * 0.80f * 60_000f).toLong()

        val heatmapDays = (0 until lookbackDays).map { idx ->
            val key = DateKeys.shiftDays(start, idx)
            var score = 0
            if ((waterByDay[key] ?: 0) >= waterGoal) score++
            if (medsCount > 0 && (medLogsByDay[key] ?: 0) >= medsCount) score++
            if ((sleepByDay[key] ?: 0L) >= sleepGoalMs) score++
            if ((activityByDay[key]?.steps ?: 0L) >= 5000L) score++
            if (tasksByDay[key].orEmpty().any { t -> t.isDone }) score++
            HeatmapDay(dateKey = key, level = score.coerceIn(0, 4))
        }

        return StreakSummary(
            waterDays = countStreak { (waterByDay[it] ?: 0) >= waterGoal },
            medsDays = if (medsCount == 0) 0 else countStreak { (medLogsByDay[it] ?: 0) >= medsCount },
            tasksDays = countStreak { tasksByDay[it].orEmpty().any { t -> t.isDone } },
            stepsDays = countStreak { (activityByDay[it]?.steps ?: 0L) >= 6000L },
            heatmap = heatmapDays,
            activeDays = heatmapDays.count { it.level > 0 }
        )
    }

    /**
     * Generates a clean JSON backup of the last 90 days + catalogs (ready for Supabase import later).
     */
    suspend fun exportBackupJson(): String {
        val since = DateKeys.shiftDays(DateKeys.today(), -90)
        val root = org.json.JSONObject()
        root.put("exportedAt", System.currentTimeMillis())
        root.put("schemaVersion", 9)
        root.put("waterLogs", dao.getWaterSince(since).size)
        root.put("foodLogs", dao.getFoodSince(since).size)
        root.put("sleepSessions", dao.getSleepSince(since).size)
        root.put("bloodPressure", org.json.JSONArray().apply {
            dao.getBloodPressureSince(since).forEach { bp ->
                put(org.json.JSONObject().apply {
                    put("dateKey", bp.dateKey)
                    put("recordedAt", bp.recordedAtEpochMs)
                    put("systolic", bp.systolicMmHg)
                    put("diastolic", bp.diastolicMmHg)
                    bp.pulseBpm?.let { put("pulseBpm", it) }
                    put("source", bp.sourcePackage)
                })
            }
        })
        root.put("medications", org.json.JSONArray().apply {
            dao.getMedications().forEach { m ->
                put(org.json.JSONObject().apply {
                    put("name", m.name)
                    put("dosage", m.dosage)
                    put("schedule", m.scheduleLabel)
                    put("stockCount", m.stockCount)
                    put("dosesPerDay", m.dosesPerDay)
                })
            }
        })
        root.put("tasks", org.json.JSONArray().apply {
            dao.getTasksSince(since).forEach { t ->
                put(org.json.JSONObject().apply {
                    put("dateKey", t.dateKey)
                    put("title", t.title)
                    put("category", t.category)
                    put("effort", t.effort)
                    put("isImportant", t.isImportant)
                    put("isDone", t.isDone)
                })
            }
        })
        return root.toString(2)
    }

    /**
     * Infers the user's peak productive period ("morning", "afternoon", "evening", or "morning and afternoon")
     * from recent task time logs.
     */
    suspend fun getPeakActivePeriod(days: Int = 14): String? {
        val start = DateKeys.shiftDays(DateKeys.today(), -(days - 1))
        val logs = dao.getTaskLogsSince(start)
        if (logs.isEmpty()) return null
        var morning = 0L
        var afternoon = 0L
        var evening = 0L
        val cal = java.util.Calendar.getInstance()
        logs.forEach { log ->
            cal.timeInMillis = log.startEpochMs
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val dur = log.durationMs()
            when {
                hour < 12 -> morning += dur
                hour < 17 -> afternoon += dur
                else -> evening += dur
            }
        }
        val ranked = listOf(
            "morning" to morning,
            "afternoon" to afternoon,
            "evening" to evening
        ).sortedByDescending { it.second }
        if (ranked[0].second <= 0L) return null
        return if (ranked[1].second >= ranked[0].second * 0.55) {
            "${ranked[0].first} and ${ranked[1].first}"
        } else {
            ranked[0].first
        }
    }

    suspend fun getYesterdayRecap(todayKey: String = DateKeys.today()): YesterdayRecap {
        val yKey = DateKeys.shiftDays(todayKey, -1)
        val settings = dao.getSettings() ?: SettingsEntity()
        val sleepMs = dao.getSleepForDate(yKey).sumOf { it.durationMs() }
        val waterMl = dao.getWaterTotalForDate(yKey)
        val activity = dao.getActivityMetrics(yKey)
        val food = dao.getFoodForDate(yKey)
        val meds = dao.getMedications()
        val medLogs = dao.getMedLogsForDate(yKey)
        val yTasks = dao.getTasksBetween(yKey, yKey)
        val yLogs = dao.getTaskLogsBetween(yKey, yKey)

        return YesterdayRecap(
            dateKey = yKey,
            sleepDurationMs = sleepMs,
            sleepGoalMinutes = settings.sleepGoalMinutes,
            waterMl = waterMl,
            waterGoalMl = settings.waterGoalMl,
            steps = activity?.steps ?: 0L,
            activeCaloriesKcal = maxOf(
                activity?.activeCaloriesKcal ?: 0.0,
                dao.getActivitySessionsForDate(yKey).sumOf { it.caloriesKcal }
            ),
            calories = food.sumOf { it.calories },
            calorieGoal = settings.calorieGoal,
            fatG = food.sumOf { it.fatG.toDouble() }.toFloat(),
            fatGoalG = settings.fatGoalG,
            sodiumMg = food.sumOf { it.sodiumMg },
            sodiumGoalMg = settings.sodiumGoalMg,
            medsTaken = medLogs.count { log ->
                val med = meds.find { it.id == log.medicationId }
                med != null && log.doseIndex in 0 until med.dosesPerDay.coerceAtLeast(1)
            },
            medsTotal = meds.sumOf { it.dosesPerDay.coerceAtLeast(1) },
            tasksDone = yTasks.count { it.isDone },
            tasksTotal = yTasks.size,
            focusMinutes = yLogs.sumOf { it.durationMs() } / 60_000L
        )
    }

    // --- Widget Snapshot ---
    suspend fun getDailySnapshot(dateKey: String = DateKeys.today()): DailySnapshot {
        val settings = dao.getSettings() ?: SettingsEntity()
        val sleepSessions = dao.getSleepForDate(dateKey)
        val activeSleep = dao.getActiveSleep()
        val totalSleepMs = sleepSessions.sumOf { it.durationMs() }
        val waterMl = dao.getWaterTotalForDate(dateKey)
        val meds = dao.getMedications()
        val medLogs = dao.getMedLogsForDate(dateKey)
        val food = dao.getFoodForDate(dateKey)
        val activity = dao.getActivityMetrics(dateKey)
        val latestBp = dao.getLatestBloodPressure()
        val tasks = dao.getTasksBetween(dateKey, dateKey)
        val taskLogs = dao.getTaskLogsBetween(dateKey, dateKey)
        val lowStockCount = meds.count { (it.daysRemaining ?: 999) <= 5 }

        val baseSnapshot = DailySnapshot(
            dateKey = dateKey,
            sleepDurationMs = totalSleepMs,
            isSleepActive = activeSleep != null,
            waterMl = waterMl,
            waterGoalMl = settings.waterGoalMl,
            sleepGoalMinutes = settings.sleepGoalMinutes,
            medsTaken = medLogs.count { log ->
                val med = meds.find { it.id == log.medicationId }
                med != null && log.doseIndex in 0 until med.dosesPerDay.coerceAtLeast(1)
            },
            medsTotal = meds.sumOf { it.dosesPerDay.coerceAtLeast(1) },
            calories = food.sumOf { it.calories },
            calorieGoal = settings.calorieGoal,
            proteinG = food.sumOf { it.proteinG.toDouble() }.toFloat(),
            proteinGoalG = settings.proteinGoalG,
            proteinIsCap = settings.proteinIsCap,
            proteinMode = settings.proteinMode,
            heightCm = settings.heightCm,
            weightKg = settings.weightKg,
            carbsG = food.sumOf { it.carbsG.toDouble() }.toFloat(),
            fatG = food.sumOf { it.fatG.toDouble() }.toFloat(),
            fatGoalG = settings.fatGoalG,
            sodiumMg = food.sumOf { it.sodiumMg },
            sodiumGoalMg = settings.sodiumGoalMg,
            steps = activity?.steps ?: 0L,
            latestSystolic = latestBp?.systolicMmHg?.roundToInt(),
            latestDiastolic = latestBp?.diastolicMmHg?.roundToInt(),
            latestPulseBpm = latestBp?.pulseBpm,
            latestBpRecordedAtMs = latestBp?.recordedAtEpochMs,
            tasksDone = tasks.count { it.isDone },
            tasksTotal = tasks.size,
            focusMinutes = taskLogs.sumOf { it.durationMs() } / 60_000L,
            lowStockMedCount = lowStockCount
        )

        val medLogsGrouped = medLogs.groupBy { it.medicationId }
        val medStatuses = meds.map { med ->
            MedicationStatus(med, medLogsGrouped[med.id].orEmpty().associate { it.doseIndex to it.takenAtEpochMs })
        }
        val lastWake = sleepSessions.mapNotNull { it.endEpochMs }.maxOrNull()
        val topReminder = com.healthtracker.coach.HealthCoachEngine.generate(
            snapshot = baseSnapshot,
            settings = settings,
            meds = medStatuses,
            tasksToday = tasks,
            screenTimeMinutes = 0L,
            healthTrends = TrendsData(emptyList(), emptyList()),
            productivityTrends = ProductivityTrends(emptyList(), emptyMap()),
            hourOfDay = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY),
            lastWakeEpochMs = lastWake,
            peakActivePeriod = getPeakActivePeriod()
        ).firstOrNull()

        val yesterday = getYesterdayRecap(dateKey)

        return baseSnapshot.copy(
            topReminderTitle = topReminder?.title,
            topReminderDetail = topReminder?.detail,
            yesterdaySummaryLine = yesterday.compactLine()
        )
    }

    private suspend fun notifyWidgets() {
        WidgetUpdater.refreshAll(context)
    }
}
