package com.healthtracker.health

import android.content.Context
import android.content.Intent
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.healthtracker.data.DateKeys
import com.healthtracker.data.model.ActivitySessionEntity
import com.healthtracker.data.model.BloodPressureEntity
import com.healthtracker.data.model.DailyActivityMetricsEntity
import com.healthtracker.data.model.SleepSource
import com.healthtracker.data.repository.HealthRepository
import java.time.Instant
import java.time.ZoneOffset

data class HealthSyncResult(
    val steps: Long,
    val workoutsCount: Int,
    val sleepSessionsCount: Int,
    val bloodPressureCount: Int
)

object HealthConnectManager {

    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getWritePermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(BloodPressureRecord::class)
    )

    fun isAvailable(context: Context): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    private fun clientOrNull(context: Context): HealthConnectClient? {
        return if (isAvailable(context)) {
            runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
        } else {
            null
        }
    }

    suspend fun hasPermissions(context: Context): Boolean {
        val client = clientOrNull(context) ?: return false
        return runCatching {
            val granted = client.permissionController.getGrantedPermissions()
            permissions.any { it in granted }
        }.getOrDefault(false)
    }

    suspend fun hasBloodPressurePermission(context: Context): Boolean {
        val client = clientOrNull(context) ?: return false
        return runCatching {
            val granted = client.permissionController.getGrantedPermissions()
            HealthPermission.getReadPermission(BloodPressureRecord::class) in granted
        }.getOrDefault(false)
    }

    suspend fun missingPermissions(context: Context): Set<String> {
        val client = clientOrNull(context) ?: return permissions
        return runCatching {
            val granted = client.permissionController.getGrantedPermissions()
            permissions - granted
        }.getOrDefault(permissions)
    }

    suspend fun hasAllPermissions(context: Context): Boolean {
        val client = clientOrNull(context) ?: return false
        return runCatching {
            client.permissionController.getGrantedPermissions().containsAll(permissions)
        }.getOrDefault(false)
    }

    fun openHealthConnectSettings(context: Context) {
        val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    suspend fun syncForDate(
        context: Context,
        repository: HealthRepository,
        dateKey: String = DateKeys.today()
    ): HealthSyncResult? {
        val client = clientOrNull(context) ?: return null
        val granted = runCatching {
            client.permissionController.getGrantedPermissions()
        }.getOrNull() ?: return null

        val (startMs, endMs) = DateKeys.dayWindowBounds(dateKey)
        val range = TimeRangeFilter.between(
            Instant.ofEpochMilli(startMs),
            Instant.ofEpochMilli(endMs)
        )

        val metricsSet = buildSet {
            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                add(StepsRecord.COUNT_TOTAL)
            }
            if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) {
                add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            }
            if (HealthPermission.getReadPermission(DistanceRecord::class) in granted) {
                add(DistanceRecord.DISTANCE_TOTAL)
            }
            if (HealthPermission.getReadPermission(HeartRateRecord::class) in granted) {
                add(HeartRateRecord.BPM_AVG)
            }
        }

        var steps = 0L
        var activeKcal = 0.0
        var distanceMeters = 0.0
        var avgHr: Long? = null

        if (metricsSet.isNotEmpty()) {
            val agg = runCatching {
                client.aggregate(AggregateRequest(metrics = metricsSet, timeRangeFilter = range))
            }.getOrNull()
            if (agg != null) {
                steps = agg[StepsRecord.COUNT_TOTAL] ?: 0L
                activeKcal = agg[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0
                distanceMeters = agg[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0
                avgHr = agg[HeartRateRecord.BPM_AVG]
            }
        }

        // Activities / Workouts (e.g. recorded by Google Fit and synced via Health Connect)
        val sessions = if (HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted) {
            runCatching {
                client.readRecords(
                    ReadRecordsRequest(
                        recordType = ExerciseSessionRecord::class,
                        timeRangeFilter = range
                    )
                ).records.map { record ->
                    val sessionRange = TimeRangeFilter.between(record.startTime, record.endTime)
                    val durationMin = ((record.endTime.toEpochMilli() - record.startTime.toEpochMilli()) / 60_000.0).coerceAtLeast(1.0)

                    // Pull active kcal, total kcal fallback (Google Fit / Fitbit often log sparsely in ActiveCalories), and per-session steps
                    val activeSessionKcal = if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) {
                        runCatching {
                            client.aggregate(
                                AggregateRequest(
                                    metrics = setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                                    timeRangeFilter = sessionRange
                                )
                            )[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0
                        }.getOrDefault(0.0)
                    } else 0.0

                    val totalSessionKcal = if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted) {
                        runCatching {
                            client.aggregate(
                                AggregateRequest(
                                    metrics = setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL),
                                    timeRangeFilter = sessionRange
                                )
                            )[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0
                        }.getOrDefault(0.0)
                    } else 0.0

                    val sessionSteps = if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                        runCatching {
                            client.aggregate(
                                AggregateRequest(
                                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                                    timeRangeFilter = sessionRange
                                )
                            )[StepsRecord.COUNT_TOTAL] ?: 0L
                        }.getOrDefault(0L)
                    } else 0L

                    // If ActiveCalories looks sparse/missing vs TotalCalories, subtract resting baseline (~1.15 kcal/min)
                    val netFromTotal = (totalSessionKcal - durationMin * 1.15).coerceAtLeast(0.0)
                    val sessionKcal = if (activeSessionKcal >= durationMin * 2.5 || netFromTotal <= activeSessionKcal) {
                        activeSessionKcal
                    } else {
                        netFromTotal
                    }

                    ActivitySessionEntity(
                        id = record.metadata.id.ifBlank { "hc-${record.startTime.toEpochMilli()}" },
                        dateKey = dateKey,
                        title = record.title?.takeIf { it.isNotBlank() }
                            ?: exerciseTypeLabel(record.exerciseType),
                        exerciseType = record.exerciseType,
                        startEpochMs = record.startTime.toEpochMilli(),
                        endEpochMs = record.endTime.toEpochMilli(),
                        caloriesKcal = sessionKcal,
                        steps = sessionSteps,
                        sourcePackage = record.metadata.dataOrigin.packageName,
                        updatedAt = System.currentTimeMillis(),
                        synced = true
                    )
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        repository.saveActivitySync(
            metrics = DailyActivityMetricsEntity(
                dateKey = dateKey,
                steps = steps,
                activeCaloriesKcal = activeKcal,
                distanceMeters = distanceMeters,
                avgHeartRateBpm = avgHr,
                updatedAt = System.currentTimeMillis(),
                synced = true
            ),
            sessions = sessions
        )

        // Sleep sessions ending during this day window (including previous evening starts)
        var sleepCount = 0
        if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
            val sleepRange = TimeRangeFilter.between(
                Instant.ofEpochMilli(startMs - 8 * 3_600_000L),
                Instant.ofEpochMilli(endMs)
            )
            val sleepRecords = runCatching {
                client.readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = sleepRange
                    )
                ).records
            }.getOrDefault(emptyList())

            sleepRecords.forEach { record ->
                // Skip sessions originally written by our own app (already stored locally as Sleep Mode)
                if (record.metadata.dataOrigin.packageName == context.packageName) return@forEach
                val endEpoch = record.endTime.toEpochMilli()
                val sleepDateKey = DateKeys.formatDateKey(endEpoch)
                if (sleepDateKey == dateKey) {
                    repository.importSleepSession(
                        dateKey = sleepDateKey,
                        startEpochMs = record.startTime.toEpochMilli(),
                        endEpochMs = endEpoch,
                        source = SleepSource.HEALTH_CONNECT,
                        stableId = record.metadata.id.ifBlank { "hc-sleep-${record.startTime.toEpochMilli()}" }
                    )
                    sleepCount++
                }
            }
        }

        // Blood Pressure & Pulse records (e.g. synced from Omron Connect via Health Connect) — pull last 90 days
        var bpCount = 0
        if (HealthPermission.getReadPermission(BloodPressureRecord::class) in granted) {
            val bpRange = TimeRangeFilter.between(
                Instant.ofEpochMilli(startMs - 90L * 24L * 3_600_000L),
                Instant.ofEpochMilli(endMs)
            )
            // Pull HeartRate samples over the same window so we can pair each BP reading with its pulse
            val hrSamples: List<Pair<Long, Int>> = if (HealthPermission.getReadPermission(HeartRateRecord::class) in granted) {
                runCatching {
                    client.readRecords(
                        ReadRecordsRequest(
                            recordType = HeartRateRecord::class,
                            timeRangeFilter = bpRange
                        )
                    ).records.flatMap { hr ->
                        hr.samples.map { sample ->
                            sample.time.toEpochMilli() to sample.beatsPerMinute.toInt()
                        }
                    }
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            val bpRecords = runCatching {
                client.readRecords(
                    ReadRecordsRequest(
                        recordType = BloodPressureRecord::class,
                        timeRangeFilter = bpRange
                    )
                ).records.map { record ->
                    val ts = record.time.toEpochMilli()
                    // Match nearest HR sample recorded within ±90 seconds (Omron writes both at the same timestamp)
                    val matchedPulse = hrSamples
                        .filter { kotlin.math.abs(it.first - ts) <= 90_000L }
                        .minByOrNull { kotlin.math.abs(it.first - ts) }
                        ?.second
                    BloodPressureEntity(
                        id = record.metadata.id.ifBlank { "hc-bp-$ts" },
                        dateKey = DateKeys.formatDateKey(ts),
                        systolicMmHg = record.systolic.inMillimetersOfMercury,
                        diastolicMmHg = record.diastolic.inMillimetersOfMercury,
                        pulseBpm = matchedPulse,
                        recordedAtEpochMs = ts,
                        sourcePackage = record.metadata.dataOrigin.packageName,
                        updatedAt = System.currentTimeMillis(),
                        synced = true
                    )
                }
            }.getOrDefault(emptyList())
            if (bpRecords.isNotEmpty()) {
                repository.saveBloodPressure(bpRecords)
                bpCount = bpRecords.size
            }
        }

        return HealthSyncResult(
            steps = steps,
            workoutsCount = sessions.size,
            sleepSessionsCount = sleepCount,
            bloodPressureCount = bpCount
        )
    }

    suspend fun writeSleepSession(
        context: Context,
        startEpochMs: Long,
        endEpochMs: Long
    ): Boolean {
        if (endEpochMs <= startEpochMs) return false
        val client = clientOrNull(context) ?: return false
        val granted = runCatching {
            client.permissionController.getGrantedPermissions()
        }.getOrNull() ?: return false
        if (HealthPermission.getWritePermission(SleepSessionRecord::class) !in granted) {
            return false
        }
        val offset = ZoneOffset.systemDefault().rules.getOffset(Instant.ofEpochMilli(startEpochMs))
        val endOffset = ZoneOffset.systemDefault().rules.getOffset(Instant.ofEpochMilli(endEpochMs))
        val record = SleepSessionRecord(
            startTime = Instant.ofEpochMilli(startEpochMs),
            startZoneOffset = offset,
            endTime = Instant.ofEpochMilli(endEpochMs),
            endZoneOffset = endOffset,
            metadata = Metadata.manualEntry(),
            title = "Sleep Mode"
        )
        return runCatching {
            client.insertRecords(listOf(record))
            true
        }.getOrDefault(false)
    }

    fun sourceLabel(packageName: String): String {
        return when {
            packageName.contains("fitness", ignoreCase = true) -> "Google Fit"
            packageName.contains("omron", ignoreCase = true) -> "Omron"
            packageName.contains("vivo", ignoreCase = true) -> "Vivo"
            packageName.contains("samsung", ignoreCase = true) -> "Samsung"
            packageName.contains("healthtracker", ignoreCase = true) -> "In-app"
            packageName.isBlank() -> "HC"
            else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    fun exerciseTypeLabel(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Running"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "Treadmill"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "Stationary Bike"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Swimming"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Hiking"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_BADMINTON -> "Badminton"
        ExerciseSessionRecord.EXERCISE_TYPE_CRICKET -> "Cricket"
        ExerciseSessionRecord.EXERCISE_TYPE_SOCCER -> "Football"
        ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS -> "Calisthenics"
        ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL -> "Elliptical"
        ExerciseSessionRecord.EXERCISE_TYPE_PILATES -> "Pilates"
        else -> "Workout"
    }
}
