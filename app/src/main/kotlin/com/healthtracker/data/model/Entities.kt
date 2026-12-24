package com.healthtracker.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Every entity uses a UUID/stable primary key plus sync metadata (`updatedAt`, `synced`, `isDeleted`)
 * so migrating to Supabase Postgres later requires minimal schema changes.
 */
object SleepSource {
    const val MANUAL_MODE = "MANUAL_MODE"
    const val DEVICE_ACTIVITY = "DEVICE_ACTIVITY"
    const val HEALTH_CONNECT = "HEALTH_CONNECT"
}

@Entity(
    tableName = "sleep_sessions",
    indices = [Index("dateKey"), Index("isActive")]
)
data class SleepSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dateKey: String,
    val startEpochMs: Long,
    val endEpochMs: Long? = null,
    val source: String = SleepSource.MANUAL_MODE,
    val isActive: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val isDeleted: Boolean = false
) {
    fun durationMs(nowMs: Long = System.currentTimeMillis()): Long {
        val end = endEpochMs ?: nowMs
        return (end - startEpochMs).coerceAtLeast(0L)
    }
}

@Entity(
    tableName = "water_logs",
    indices = [Index("dateKey")]
)
data class WaterLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dateKey: String,
    val amountMl: Int,
    val loggedAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val isDeleted: Boolean = false
)

@Entity(tableName = "meals")
data class MealEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val calories: Int,
    val proteinG: Float,
    val carbsG: Float,
    val fatG: Float,
    val fiberG: Float = 0f,
    val sodiumMg: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "food_logs",
    indices = [Index("dateKey"), Index("mealId")]
)
data class FoodLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val mealId: String? = null,
    val dateKey: String,
    val name: String,
    val calories: Int,
    val proteinG: Float,
    val carbsG: Float,
    val fatG: Float,
    val fiberG: Float = 0f,
    val sodiumMg: Int = 0,
    val loggedAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val isDeleted: Boolean = false
)

@Entity(tableName = "medications")
data class MedicationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val dosage: String = "",
    val scheduleLabel: String = "",
    val stockCount: Int = 0,
    val dosesPerDay: Int = 1,
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val isDeleted: Boolean = false
) {
    /** Null when stock isn't configured yet; otherwise remaining full days of supply. */
    val daysRemaining: Int?
        get() = if (stockCount > 0 && dosesPerDay > 0) stockCount / dosesPerDay else null
}

@Entity(
    tableName = "med_logs",
    indices = [Index(value = ["medicationId", "dateKey", "doseIndex"], unique = true), Index("dateKey")]
)
data class MedLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val medicationId: String,
    val dateKey: String,
    val doseIndex: Int = 0,
    val takenAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val isDeleted: Boolean = false
)

object MedDoseLabels {
    fun labels(dosesPerDay: Int): List<String> = when (dosesPerDay.coerceAtLeast(1)) {
        1 -> listOf("Taken")
        2 -> listOf("Morning", "Evening")
        3 -> listOf("Morning", "Afternoon", "Evening")
        4 -> listOf("Morning", "Noon", "Evening", "Night")
        else -> (1..dosesPerDay).map { "Dose $it" }
    }

    fun shortLabels(dosesPerDay: Int): List<String> = when (dosesPerDay.coerceAtLeast(1)) {
        1 -> listOf("")
        2 -> listOf("AM", "PM")
        3 -> listOf("AM", "Noon", "PM")
        4 -> listOf("AM", "Noon", "Eve", "Night")
        else -> (1..dosesPerDay).map { "D$it" }
    }

    fun labelFor(dosesPerDay: Int, doseIndex: Int): String {
        val list = labels(dosesPerDay)
        return list.getOrElse(doseIndex) { "Dose ${doseIndex + 1}" }
    }
}

@Entity(tableName = "daily_activity_metrics")
data class DailyActivityMetricsEntity(
    @PrimaryKey val dateKey: String,
    val steps: Long = 0L,
    val activeCaloriesKcal: Double = 0.0,
    val distanceMeters: Double = 0.0,
    val avgHeartRateBpm: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false
)

@Entity(
    tableName = "activity_sessions",
    indices = [Index("dateKey")]
)
data class ActivitySessionEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val title: String,
    val exerciseType: Int,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val caloriesKcal: Double = 0.0,
    val steps: Long = 0L,
    val sourcePackage: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val durationMs: Long get() = (endEpochMs - startEpochMs).coerceAtLeast(0L)
}

data class SportPreset(
    val label: String,
    val exerciseType: Int,
    val met: Float
)

object ActivityPresets {
    // Health Connect ExerciseSessionRecord type constants (kept numeric here so model stays pure Kotlin)
    val ALL = listOf(
        SportPreset("Badminton", 2, 5.5f),
        SportPreset("Walking", 79, 3.5f),
        SportPreset("Running", 56, 8.5f),
        SportPreset("Cycling", 8, 6.5f),
        SportPreset("Strength", 70, 5.0f),
        SportPreset("Yoga", 83, 2.8f),
        SportPreset("Cricket", 14, 5.0f),
        SportPreset("Football", 64, 7.5f),
        SportPreset("Swimming", 74, 7.0f),
        SportPreset("Workout", 0, 4.5f)
    )

    fun estimateKcal(met: Float, weightKg: Float, durationMinutes: Int): Int {
        val w = if (weightKg > 15f) weightKg else 70f
        return kotlin.math.round(met * w * (durationMinutes / 60f)).toInt().coerceAtLeast(0)
    }
}

@Entity(
    tableName = "blood_pressure_logs",
    indices = [Index("dateKey"), Index("recordedAtEpochMs")]
)
data class BloodPressureEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val systolicMmHg: Double,
    val diastolicMmHg: Double,
    val pulseBpm: Int? = null,
    val recordedAtEpochMs: Long,
    val sourcePackage: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val isDeleted: Boolean = false
)

object TaskCategories {
    val ALL = listOf("Work", "Study", "Build", "Health", "Personal", "Other")
}

object TaskEffort {
    const val LOW = "LOW"
    const val MEDIUM = "MEDIUM"
    const val HIGH = "HIGH"
    val ALL = listOf(LOW, MEDIUM, HIGH)
}

@Entity(
    tableName = "tasks",
    indices = [Index("dateKey")]
)
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = "Work",
    val effort: String = TaskEffort.MEDIUM,
    val isImportant: Boolean = false,
    val dateKey: String,
    val targetMinutes: Int = 30,
    val isDone: Boolean = false,
    val colorIndex: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "task_time_logs",
    indices = [Index("taskId"), Index("dateKey"), Index("isRunning")]
)
data class TaskTimeLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val taskId: String,
    val dateKey: String,
    val startEpochMs: Long,
    val endEpochMs: Long? = null,
    val isRunning: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val isDeleted: Boolean = false
) {
    fun durationMs(nowMs: Long = System.currentTimeMillis()): Long {
        val end = endEpochMs ?: nowMs
        return (end - startEpochMs).coerceAtLeast(0L)
    }
}

@Entity(tableName = "app_settings")
data class SettingsEntity(
    @PrimaryKey val id: String = DEFAULT_ID,
    val waterGoalMl: Int = 2500,
    val sleepGoalMinutes: Int = 480,
    val calorieGoal: Int = 2000,
    val proteinGoalG: Int = 120,
    val carbsGoalG: Int = 220,
    val fatGoalG: Int = 65,
    val sodiumGoalMg: Int = 2300,
    val screenTimeLimitMinutes: Int = 240,
    val themeMode: String = THEME_SYSTEM,
    val notificationsEnabled: Boolean = true,
    val heightCm: Float = 0f,
    val weightKg: Float = 0f,
    val proteinMode: String = PROTEIN_MODE_MANUAL,
    val proteinGPerKg: Float = 0.7f,
    val useAdjustedWeight: Boolean = true,
    val proteinIsCap: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false
) {
    companion object {
        const val DEFAULT_ID = "default"
        const val THEME_SYSTEM = "SYSTEM"
        const val THEME_LIGHT = "LIGHT"
        const val THEME_DARK = "DARK"

        const val PROTEIN_MODE_MANUAL = "MANUAL"
        const val PROTEIN_MODE_LOW_CAP = "LOW_CAP"
        const val PROTEIN_MODE_HIGH = "HIGH_PROTEIN"
        const val PROTEIN_MODE_STANDARD = "STANDARD"
        const val PROTEIN_MODE_CUSTOM = "CUSTOM"
    }
}

object BodyMetrics {
    fun bmi(heightCm: Float, weightKg: Float): Float? {
        if (heightCm <= 50f || weightKg <= 10f) return null
        val hM = heightCm / 100f
        return weightKg / (hM * hM)
    }

    fun bmiCategory(bmi: Float): String = when {
        bmi < 18.5f -> "Underweight"
        bmi < 25f -> "Normal"
        bmi < 30f -> "Overweight"
        else -> "Obese"
    }

    /**
     * Sex-neutral healthy-BMI reference weight (22 × height_m²).
     * When BMI ≥ 25, returns standard adjusted weight: ref + 0.25 × (actual − ref).
     * When BMI < 18.5, returns ref weight. Otherwise returns actual weight.
     */
    fun referenceWeightKg(heightCm: Float, weightKg: Float, useAdjusted: Boolean): Float? {
        if (weightKg <= 10f) return null
        val currentBmi = bmi(heightCm, weightKg) ?: return weightKg
        if (!useAdjusted) return weightKg
        val hM = heightCm / 100f
        val idealKg = 22f * hM * hM
        return when {
            currentBmi >= 25f -> idealKg + 0.25f * (weightKg - idealKg)
            currentBmi < 18.5f -> idealKg
            else -> weightKg
        }
    }

    fun estimateProteinGrams(
        heightCm: Float,
        weightKg: Float,
        mode: String,
        customGPerKg: Float,
        useAdjusted: Boolean
    ): Int? {
        val factor = when (mode) {
            SettingsEntity.PROTEIN_MODE_STANDARD -> 0.8f
            SettingsEntity.PROTEIN_MODE_LOW_CAP -> customGPerKg.coerceIn(0.4f, 1.0f)
            SettingsEntity.PROTEIN_MODE_HIGH -> customGPerKg.coerceIn(0.8f, 1.6f)
            SettingsEntity.PROTEIN_MODE_CUSTOM -> customGPerKg.coerceIn(0.3f, 2.5f)
            else -> return null
        }
        val refKg = referenceWeightKg(heightCm, weightKg, useAdjusted) ?: return null
        return kotlin.math.round(refKg * factor).toInt().coerceAtLeast(15)
    }

    fun modeLabel(mode: String): String = when (mode) {
        SettingsEntity.PROTEIN_MODE_LOW_CAP -> "Low-protein cap"
        SettingsEntity.PROTEIN_MODE_HIGH -> "High-protein"
        SettingsEntity.PROTEIN_MODE_STANDARD -> "Standard"
        SettingsEntity.PROTEIN_MODE_CUSTOM -> "Custom g/kg"
        else -> "Doctor-set"
    }
}
