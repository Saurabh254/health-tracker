package com.healthtracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.healthtracker.HealthTrackerApplication
import com.healthtracker.coach.CoachReminder
import com.healthtracker.coach.GeminiCoachClient
import com.healthtracker.coach.HealthCoachEngine
import com.healthtracker.coach.LocalAiCoach
import com.healthtracker.coach.LocalAiStatus
import com.healthtracker.data.DateKeys
import com.healthtracker.notifications.NotificationHelper
import com.healthtracker.data.model.ActivitySessionEntity
import com.healthtracker.data.model.BloodPressureEntity
import com.healthtracker.data.model.DailyActivityMetricsEntity
import com.healthtracker.data.model.FoodLogEntity
import com.healthtracker.data.model.MealEntity
import com.healthtracker.data.model.MedicationEntity
import com.healthtracker.data.model.SettingsEntity
import com.healthtracker.data.model.SleepSessionEntity
import com.healthtracker.data.model.TaskEntity
import com.healthtracker.data.model.TaskTimeLogEntity
import com.healthtracker.data.model.WaterLogEntity
import com.healthtracker.data.repository.CalendarDaySummary
import com.healthtracker.data.repository.LimitAlert
import com.healthtracker.data.repository.LimitChecker
import com.healthtracker.data.repository.MedicationStatus
import com.healthtracker.data.repository.ProductivityTrends
import com.healthtracker.data.repository.StreakSummary
import com.healthtracker.data.repository.TrendsData
import com.healthtracker.data.repository.YesterdayRecap
import com.healthtracker.health.HealthConnectManager
import com.healthtracker.sleep.SleepController
import com.healthtracker.usage.ScreenTimeReader
import com.healthtracker.usage.ScreenTimeSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class TrendMetric(val title: String) {
    BP("Vitals"),
    SLEEP("Sleep"),
    STEPS("Steps"),
    CALORIES("Calories"),
    PROTEIN("Protein"),
    CARBS("Carbs"),
    FAT("Fat"),
    SODIUM("Sodium"),
    WATER("Water"),
    SCREEN("Screen Time"),
    MEDS("Med Adherence")
}

data class HealthUiState(
    val selectedDate: String = DateKeys.today(),
    val taskDate: String = DateKeys.today(),
    val medDate: String = DateKeys.today(),
    val settings: SettingsEntity = SettingsEntity(),
    val activeSleep: SleepSessionEntity? = null,
    val sleepForDate: List<SleepSessionEntity> = emptyList(),
    val recentSleep: List<SleepSessionEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val meals: List<MealEntity> = emptyList(),
    val foodLogs: List<FoodLogEntity> = emptyList(),
    val medications: List<MedicationStatus> = emptyList(),
    val medicationsForMedDate: List<MedicationStatus> = emptyList(),
    val yesterdayMissedMedsCount: Int = 0,
    val activityMetrics: DailyActivityMetricsEntity? = null,
    val activitySessions: List<ActivitySessionEntity> = emptyList(),
    val bloodPressureForDate: List<BloodPressureEntity> = emptyList(),
    val recentBloodPressure: List<BloodPressureEntity> = emptyList(),
    val trendsRangeDays: Int = 7,
    val focusedTrendMetric: TrendMetric? = null,
    val trends: TrendsData = TrendsData(emptyList(), emptyList()),
    val screenTime: ScreenTimeSummary = ScreenTimeSummary(),
    val hasUsageAccess: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val healthConnectAvailable: Boolean = false,
    val hasHealthConnectPermission: Boolean = false,
    val hasBpPermission: Boolean = false,
    val isSyncingHealthConnect: Boolean = false,
    val tasksForDate: List<TaskEntity> = emptyList(),
    val taskLogsForDate: List<TaskTimeLogEntity> = emptyList(),
    val runningTaskLog: TaskTimeLogEntity? = null,
    val calendarMonthSummaries: Map<String, CalendarDaySummary> = emptyMap(),
    val productivityTrendsRangeDays: Int = 7,
    val productivityTrends: ProductivityTrends = ProductivityTrends(emptyList(), emptyMap()),
    val yesterdayRecap: YesterdayRecap? = null,
    val carryOverTasksCount: Int = 0,
    val streaks: StreakSummary = StreakSummary(),
    val reminders: List<CoachReminder> = emptyList(),
    val aiStatus: LocalAiStatus = LocalAiStatus.NO_MODEL,
    val aiModelName: String? = null,
    val hasGeminiKey: Boolean = false
) {
    val totalSleepMs: Long get() = sleepForDate.sumOf { it.durationMs() }
    val totalWaterMl: Int get() = waterLogs.sumOf { it.amountMl }
    val totalCalories: Int get() = foodLogs.sumOf { it.calories }
    val totalProteinG: Float get() = foodLogs.sumOf { it.proteinG.toDouble() }.toFloat()
    val totalCarbsG: Float get() = foodLogs.sumOf { it.carbsG.toDouble() }.toFloat()
    val totalFatG: Float get() = foodLogs.sumOf { it.fatG.toDouble() }.toFloat()
    val totalFiberG: Float get() = foodLogs.sumOf { it.fiberG.toDouble() }.toFloat()
    val totalSodiumMg: Int get() = foodLogs.sumOf { it.sodiumMg }
    val medsTaken: Int get() = medications.sumOf { it.takenCount }
    val medsTotal: Int get() = medications.sumOf { it.totalDoses }
    val medDateTaken: Int get() = medicationsForMedDate.sumOf { it.takenCount }
    val medDateTotal: Int get() = medicationsForMedDate.sumOf { it.totalDoses }
    val totalActiveCaloriesKcal: Double
        get() {
            val baseHc = activityMetrics?.activeCaloriesKcal ?: 0.0
            val manualKcal = activitySessions
                .filter { it.sourcePackage.contains("healthtracker", ignoreCase = true) }
                .sumOf { it.caloriesKcal }
            val syncedSessionsKcal = activitySessions
                .filterNot { it.sourcePackage.contains("healthtracker", ignoreCase = true) }
                .sumOf { it.caloriesKcal }
            return kotlin.math.max(baseHc, syncedSessionsKcal) + manualKcal
        }
    val latestBloodPressure: BloodPressureEntity? get() = recentBloodPressure.firstOrNull()

    val limitAlerts: List<LimitAlert>
        get() = LimitChecker.evaluate(
            calories = totalCalories,
            calorieGoal = settings.calorieGoal,
            fatG = totalFatG,
            fatGoalG = settings.fatGoalG,
            sodiumMg = totalSodiumMg,
            sodiumGoalMg = settings.sodiumGoalMg,
            screenTimeMinutes = screenTime.totalMinutes,
            screenTimeLimitMinutes = settings.screenTimeLimitMinutes,
            proteinG = totalProteinG,
            proteinGoalG = settings.proteinGoalG,
            proteinIsCap = settings.proteinIsCap
        )
}

private data class DateStreams(
    val dateKey: String,
    val sleepForDate: List<SleepSessionEntity>,
    val waterLogs: List<WaterLogEntity>,
    val foodLogs: List<FoodLogEntity>,
    val medLogs: Map<String, Map<Int, Long>>,
    val activityMetrics: DailyActivityMetricsEntity?,
    val activitySessions: List<ActivitySessionEntity>,
    val bpForDate: List<BloodPressureEntity>
)

private data class TaskDateStreams(
    val dateKey: String,
    val tasks: List<TaskEntity>,
    val taskLogs: List<TaskTimeLogEntity>
)

private data class MedDateStreams(
    val dateKey: String,
    val medLogs: Map<String, Map<Int, Long>>,
    val yesterdayMedLogs: Map<String, Map<Int, Long>>
)

private data class StatusState(
    val hasUsageAccess: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val hcAvailable: Boolean = false,
    val hcGranted: Boolean = false,
    val hcBpGranted: Boolean = false,
    val hcSyncing: Boolean = false,
    val screenTime: ScreenTimeSummary = ScreenTimeSummary(),
    val trendsRangeDays: Int = 7,
    val focusedTrendMetric: TrendMetric? = null,
    val trends: TrendsData = TrendsData(emptyList(), emptyList()),
    val calendarSummaries: Map<String, CalendarDaySummary> = emptyMap(),
    val productivityRangeDays: Int = 7,
    val productivityTrends: ProductivityTrends = ProductivityTrends(emptyList(), emptyMap()),
    val peakActivePeriod: String? = null,
    val yesterdayRecap: YesterdayRecap? = null,
    val carryOverTasksCount: Int = 0,
    val streaks: StreakSummary = StreakSummary(),
    val aiStatus: LocalAiStatus = LocalAiStatus.NO_MODEL,
    val aiModelName: String? = null,
    val hasGeminiKey: Boolean = false,
    val aiReminders: List<CoachReminder> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class HealthViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as HealthTrackerApplication
    private val repository = app.repository
    private val localAi = LocalAiCoach(app)
    private val geminiAi = GeminiCoachClient(app)

    private val todayKey = MutableStateFlow(DateKeys.today())
    private val selectedDate = MutableStateFlow(DateKeys.today())
    private val taskDate = MutableStateFlow(DateKeys.today())
    private val medDate = MutableStateFlow(DateKeys.today())
    private val status = MutableStateFlow(
        StatusState(
            hasUsageAccess = SleepController.hasUsageStatsPermission(app),
            hasNotificationPermission = NotificationHelper.hasNotificationPermission(app),
            hcAvailable = HealthConnectManager.isAvailable(app),
            aiStatus = localAi.status,
            aiModelName = localAi.getModelDisplayName(),
            hasGeminiKey = geminiAi.hasApiKey()
        )
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val dateStreams = selectedDate.flatMapLatest { date ->
        combine(
            repository.observeSleepForDate(date),
            repository.observeWaterForDate(date),
            repository.observeFoodForDate(date),
            repository.observeMedLogsForDate(date),
            repository.observeActivityMetrics(date),
            repository.observeActivitySessions(date),
            repository.observeBloodPressureForDate(date)
        ) { args ->
            @Suppress("UNCHECKED_CAST")
            DateStreams(
                dateKey = date,
                sleepForDate = args[0] as List<SleepSessionEntity>,
                waterLogs = args[1] as List<WaterLogEntity>,
                foodLogs = args[2] as List<FoodLogEntity>,
                medLogs = (args[3] as List<com.healthtracker.data.model.MedLogEntity>)
                    .groupBy { it.medicationId }
                    .mapValues { (_, list) -> list.associate { it.doseIndex to it.takenAtEpochMs } },
                activityMetrics = args[4] as DailyActivityMetricsEntity?,
                activitySessions = args[5] as List<ActivitySessionEntity>,
                bpForDate = args[6] as List<BloodPressureEntity>
            )
        }
    }

    private val taskDateStreams = taskDate.flatMapLatest { date ->
        combine(
            repository.observeTasksForDate(date),
            repository.observeTaskLogsForDate(date)
        ) { tasks, logs ->
            TaskDateStreams(dateKey = date, tasks = tasks, taskLogs = logs)
        }
    }

    private val medDateStreams = combine(
        medDate,
        medDate.flatMapLatest { repository.observeMedLogsForDate(it) },
        todayKey.flatMapLatest { repository.observeMedLogsForDate(DateKeys.shiftDays(it, -1)) }
    ) { date, logs, yLogs ->
        MedDateStreams(
            dateKey = date,
            medLogs = logs.groupBy { it.medicationId }
                .mapValues { (_, list) -> list.associate { it.doseIndex to it.takenAtEpochMs } },
            yesterdayMedLogs = yLogs.groupBy { it.medicationId }
                .mapValues { (_, list) -> list.associate { it.doseIndex to it.takenAtEpochMs } }
        )
    }

    private val globalStreams = combine(
        repository.observeSettings(),
        repository.observeActiveSleep(),
        repository.observeRecentSleep(),
        repository.observeMeals(),
        repository.observeMedications(),
        repository.observeRecentBloodPressure(),
        repository.observeRunningTaskLog(),
        todayKey.flatMapLatest { repository.observeTasksForDate(it) }
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        GlobalStreams(
            settings = args[0] as SettingsEntity,
            activeSleep = args[1] as SleepSessionEntity?,
            recentSleep = args[2] as List<SleepSessionEntity>,
            meals = args[3] as List<MealEntity>,
            medications = args[4] as List<MedicationEntity>,
            recentBp = args[5] as List<BloodPressureEntity>,
            runningTaskLog = args[6] as TaskTimeLogEntity?,
            todayTasks = args[7] as List<TaskEntity>
        )
    }

    val uiState: StateFlow<HealthUiState> = combine(
        dateStreams,
        taskDateStreams,
        medDateStreams,
        globalStreams,
        status
    ) { dateData, taskData, medData, global, st ->
        val yTotal = global.medications.sumOf { it.dosesPerDay.coerceAtLeast(1) }
        val yTaken = global.medications.sumOf { m ->
            val maxD = m.dosesPerDay.coerceAtLeast(1)
            medData.yesterdayMedLogs[m.id].orEmpty().keys.count { it in 0 until maxD }
        }
        HealthUiState(
            selectedDate = dateData.dateKey,
            taskDate = taskData.dateKey,
            medDate = medData.dateKey,
            settings = global.settings,
            activeSleep = global.activeSleep,
            sleepForDate = dateData.sleepForDate,
            recentSleep = global.recentSleep,
            waterLogs = dateData.waterLogs,
            meals = global.meals,
            foodLogs = dateData.foodLogs,
            medications = global.medications.map { med ->
                MedicationStatus(
                    medication = med,
                    takenDoses = dateData.medLogs[med.id].orEmpty()
                )
            },
            medicationsForMedDate = global.medications.map { med ->
                MedicationStatus(
                    medication = med,
                    takenDoses = medData.medLogs[med.id].orEmpty()
                )
            },
            yesterdayMissedMedsCount = (yTotal - yTaken).coerceAtLeast(0),
            activityMetrics = dateData.activityMetrics,
            activitySessions = dateData.activitySessions,
            bloodPressureForDate = dateData.bpForDate,
            recentBloodPressure = global.recentBp,
            trendsRangeDays = st.trendsRangeDays,
            focusedTrendMetric = st.focusedTrendMetric,
            trends = st.trends,
            screenTime = st.screenTime,
            hasUsageAccess = st.hasUsageAccess,
            hasNotificationPermission = st.hasNotificationPermission,
            healthConnectAvailable = st.hcAvailable,
            hasHealthConnectPermission = st.hcGranted,
            hasBpPermission = st.hcBpGranted,
            isSyncingHealthConnect = st.hcSyncing,
            tasksForDate = taskData.tasks,
            taskLogsForDate = taskData.taskLogs,
            runningTaskLog = global.runningTaskLog,
            calendarMonthSummaries = st.calendarSummaries,
            productivityTrendsRangeDays = st.productivityRangeDays,
            productivityTrends = st.productivityTrends,
            yesterdayRecap = st.yesterdayRecap,
            carryOverTasksCount = st.carryOverTasksCount,
            streaks = st.streaks,
            aiStatus = st.aiStatus,
            aiModelName = st.aiModelName,
            hasGeminiKey = st.hasGeminiKey,
            reminders = if (st.aiReminders.isNotEmpty()) st.aiReminders else HealthCoachEngine.generate(
                snapshot = com.healthtracker.data.repository.DailySnapshot(
                    dateKey = dateData.dateKey,
                    sleepDurationMs = dateData.sleepForDate.sumOf { it.durationMs() },
                    isSleepActive = global.activeSleep != null,
                    waterMl = dateData.waterLogs.sumOf { it.amountMl },
                    waterGoalMl = global.settings.waterGoalMl,
                    sleepGoalMinutes = global.settings.sleepGoalMinutes,
                    medsTaken = global.medications.sumOf { m ->
                        val maxD = m.dosesPerDay.coerceAtLeast(1)
                        dateData.medLogs[m.id].orEmpty().keys.count { it in 0 until maxD }
                    },
                    medsTotal = global.medications.sumOf { it.dosesPerDay.coerceAtLeast(1) },
                    calories = dateData.foodLogs.sumOf { it.calories },
                    calorieGoal = global.settings.calorieGoal,
                    proteinG = dateData.foodLogs.sumOf { it.proteinG.toDouble() }.toFloat(),
                    proteinGoalG = global.settings.proteinGoalG,
                    proteinIsCap = global.settings.proteinIsCap,
                    proteinMode = global.settings.proteinMode,
                    heightCm = global.settings.heightCm,
                    weightKg = global.settings.weightKg,
                    carbsG = dateData.foodLogs.sumOf { it.carbsG.toDouble() }.toFloat(),
                    fatG = dateData.foodLogs.sumOf { it.fatG.toDouble() }.toFloat(),
                    fatGoalG = global.settings.fatGoalG,
                    sodiumMg = dateData.foodLogs.sumOf { it.sodiumMg },
                    sodiumGoalMg = global.settings.sodiumGoalMg,
                    steps = dateData.activityMetrics?.steps ?: 0L
                ),
                settings = global.settings,
                meds = global.medications.map { med ->
                    MedicationStatus(med, dateData.medLogs[med.id].orEmpty())
                },
                tasksToday = global.todayTasks,
                screenTimeMinutes = st.screenTime.totalMinutes,
                healthTrends = st.trends,
                productivityTrends = st.productivityTrends,
                hourOfDay = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY),
                lastWakeEpochMs = dateData.sleepForDate.mapNotNull { it.endEpochMs }.maxOrNull(),
                peakActivePeriod = st.peakActivePeriod
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HealthUiState(
            hasUsageAccess = status.value.hasUsageAccess,
            healthConnectAvailable = status.value.hcAvailable
        )
    )

    private data class GlobalStreams(
        val settings: SettingsEntity,
        val activeSleep: SleepSessionEntity?,
        val recentSleep: List<SleepSessionEntity>,
        val meals: List<MealEntity>,
        val medications: List<MedicationEntity>,
        val recentBp: List<BloodPressureEntity>,
        val runningTaskLog: TaskTimeLogEntity?,
        val todayTasks: List<TaskEntity>
    )

    fun onAppResumed() {
        viewModelScope.launch {
            val currentToday = DateKeys.today()
            val prevToday = todayKey.value
            if (currentToday != prevToday) {
                todayKey.value = currentToday
                if (selectedDate.value == prevToday) selectedDate.value = currentToday
                if (taskDate.value == prevToday) taskDate.value = currentToday
                if (medDate.value == prevToday) medDate.value = currentToday
            }

            val hasUsage = SleepController.hasUsageStatsPermission(app)
            val hcAvailable = HealthConnectManager.isAvailable(app)
            val hcGranted = if (hcAvailable) HealthConnectManager.hasPermissions(app) else false
            val hcBpGranted = if (hcAvailable) HealthConnectManager.hasBloodPressurePermission(app) else false

            // Recover exact morning unlock time from UsageStatsManager (no AccessibilityService!)
            val active = uiState.value.activeSleep
            if (active != null) {
                val dur = SleepController.finishIfUnlockedSinceStart(app, repository, active.startEpochMs)
                if (dur != null) {
                    _messages.tryEmit("Sleep logged · ${DateKeys.formatDurationMs(dur)}")
                }
            }

            val screenTime = if (hasUsage && selectedDate.value <= currentToday) {
                withContext(Dispatchers.IO) {
                    ScreenTimeReader.readForDate(app, selectedDate.value)
                }
            } else {
                ScreenTimeSummary()
            }

            status.value = status.value.copy(
                hasUsageAccess = hasUsage,
                hasNotificationPermission = NotificationHelper.hasNotificationPermission(app),
                hcAvailable = hcAvailable,
                hcGranted = hcGranted,
                hcBpGranted = hcBpGranted,
                screenTime = screenTime
            )

            if (hasUsage && selectedDate.value <= currentToday) {
                SleepController.syncDeviceActivitySleep(app, repository, selectedDate.value)
            }
            if (hcGranted && selectedDate.value <= currentToday) {
                syncHealthConnectInternal(selectedDate.value, announce = false)
            }
            refreshTrends()
            refreshProductivityData()
        }
    }

    fun selectDate(dateKey: String) {
        if (selectedDate.value == dateKey) return
        selectedDate.value = dateKey
        viewModelScope.launch {
            val isNotFuture = dateKey <= DateKeys.today()
            if (status.value.hasUsageAccess) {
                val st = if (isNotFuture) {
                    withContext(Dispatchers.IO) { ScreenTimeReader.readForDate(app, dateKey) }
                } else {
                    ScreenTimeSummary()
                }
                status.value = status.value.copy(screenTime = st)
            }
            if (status.value.hcGranted && isNotFuture) {
                syncHealthConnectInternal(dateKey, announce = false)
            }
        }
    }

    fun selectTaskDate(dateKey: String) {
        taskDate.value = dateKey
        refreshProductivityData()
    }

    fun shiftTaskDate(deltaDays: Int) {
        taskDate.value = DateKeys.shiftDays(taskDate.value, deltaDays)
        refreshProductivityData()
    }

    fun selectMedDate(dateKey: String) {
        val today = DateKeys.today()
        medDate.value = if (dateKey > today) today else dateKey
    }

    fun shiftMedDate(deltaDays: Int) {
        val next = DateKeys.shiftDays(medDate.value, deltaDays)
        val today = DateKeys.today()
        medDate.value = if (next > today) today else next
    }

    fun refreshProductivityData(
        rangeDays: Int = status.value.productivityRangeDays
    ) {
        viewModelScope.launch {
            val today = DateKeys.today()
            val calStart = DateKeys.shiftDays(today, -65)
            val calEnd = DateKeys.shiftDays(today, 35)
            val summaries = withContext(Dispatchers.IO) {
                repository.getCalendarMonthSummary(calStart, calEnd)
            }
            val trends = withContext(Dispatchers.IO) {
                repository.getProductivityTrends(rangeDays)
            }
            val peakPeriod = withContext(Dispatchers.IO) {
                repository.getPeakActivePeriod()
            }
            val yesterday = withContext(Dispatchers.IO) {
                repository.getYesterdayRecap()
            }
            val streaks = withContext(Dispatchers.IO) {
                repository.getStreaks()
            }
            val carryOver = withContext(Dispatchers.IO) {
                repository.countCarryOverCandidates(taskDate.value)
            }
            status.value = status.value.copy(
                calendarSummaries = summaries,
                productivityRangeDays = rangeDays,
                productivityTrends = trends,
                peakActivePeriod = peakPeriod,
                yesterdayRecap = yesterday,
                carryOverTasksCount = carryOver,
                streaks = streaks
            )
        }
    }

    fun selectProductivityRange(days: Int) {
        refreshProductivityData(days)
    }

    // --- Productivity Task CRUD & Timer ---
    fun saveTask(
        existingId: String?,
        title: String,
        category: String,
        effort: String,
        isImportant: Boolean,
        targetMinutes: Int,
        colorIndex: Int
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val existing = existingId?.let { id -> uiState.value.tasksForDate.find { it.id == id } }
        val task = existing?.copy(
            title = trimmed,
            category = category,
            effort = effort,
            isImportant = isImportant,
            targetMinutes = targetMinutes.coerceAtLeast(5),
            colorIndex = colorIndex
        ) ?: TaskEntity(
            title = trimmed,
            category = category,
            effort = effort,
            isImportant = isImportant,
            dateKey = taskDate.value,
            targetMinutes = targetMinutes.coerceAtLeast(5),
            colorIndex = colorIndex
        )
        viewModelScope.launch {
            repository.saveTask(task)
            refreshProductivityData()
        }
    }

    fun toggleTaskDone(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskDone(task)
            refreshProductivityData()
        }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch {
            repository.deleteTask(id)
            refreshProductivityData()
        }
    }

    fun toggleTaskTimer(taskId: String) {
        viewModelScope.launch {
            val running = uiState.value.runningTaskLog
            if (running != null && running.taskId == taskId) {
                repository.stopRunningTaskTimer()
            } else {
                repository.startTaskTimer(taskId, taskDate.value)
            }
            refreshProductivityData()
        }
    }

    fun addManualTaskTime(taskId: String, minutes: Int) {
        viewModelScope.launch {
            repository.addManualTaskTime(taskId, taskDate.value, minutes)
            refreshProductivityData()
        }
    }

    fun deleteTaskTimeLog(id: String) {
        viewModelScope.launch {
            repository.deleteTaskTimeLog(id)
            refreshProductivityData()
        }
    }

    fun carryOverYesterdayTasks() {
        viewModelScope.launch {
            val count = repository.carryOverUnfinishedTasks(taskDate.value)
            refreshProductivityData()
            _messages.tryEmit(
                if (count > 0) "Carried over $count task${if (count == 1) "" else "s"}"
                else "Nothing left to carry over"
            )
        }
    }

    fun selectTrendsRange(days: Int) {
        status.value = status.value.copy(trendsRangeDays = days)
        refreshTrends(days)
    }

    fun focusTrendMetric(metric: TrendMetric?) {
        status.value = status.value.copy(focusedTrendMetric = metric)
        if (metric != null) refreshTrends()
    }

    fun updateThemeMode(themeMode: String) {
        viewModelScope.launch {
            repository.updateThemeMode(themeMode)
        }
    }

    fun refreshTrends(days: Int = status.value.trendsRangeDays) {
        viewModelScope.launch {
            val screenMap = if (status.value.hasUsageAccess) {
                withContext(Dispatchers.IO) {
                    val today = DateKeys.today()
                    val map = mutableMapOf<String, Long>()
                    val lookback = minOf(days, 7)
                    for (i in 0 until lookback) {
                        val key = DateKeys.shiftDays(today, -i)
                        map[key] = ScreenTimeReader.readForDate(app, key).totalMinutes
                    }
                    map
                }
            } else {
                emptyMap()
            }
            val data = withContext(Dispatchers.IO) {
                repository.getTrendsData(days, screenMap)
            }
            status.value = status.value.copy(trends = data)
        }
    }

    fun shiftDate(deltaDays: Int) {
        val next = DateKeys.shiftDays(selectedDate.value, deltaDays)
        selectedDate.value = next
        viewModelScope.launch {
            val isNotFuture = next <= DateKeys.today()
            if (status.value.hasUsageAccess) {
                val st = if (isNotFuture) {
                    withContext(Dispatchers.IO) { ScreenTimeReader.readForDate(app, next) }
                } else {
                    ScreenTimeSummary()
                }
                status.value = status.value.copy(screenTime = st)
                if (isNotFuture) {
                    SleepController.syncDeviceActivitySleep(app, repository, next)
                }
            }
            if (status.value.hcGranted && isNotFuture) {
                syncHealthConnectInternal(next, announce = false)
            }
        }
    }

    // --- Health Connect ---
    fun onHealthConnectPermissionsResult(granted: Set<String>) {
        val hasAny = HealthConnectManager.permissions.any { it in granted }
        val hasBp = androidx.health.connect.client.permission.HealthPermission.getReadPermission(
            androidx.health.connect.client.records.BloodPressureRecord::class
        ) in granted
        status.value = status.value.copy(hcGranted = hasAny, hcBpGranted = hasBp)
        if (hasAny) {
            syncHealthConnect()
        } else {
            _messages.tryEmit("Health Connect permission denied")
        }
    }

    fun syncHealthConnect() {
        viewModelScope.launch {
            syncHealthConnectInternal(selectedDate.value, announce = true)
        }
    }

    private suspend fun syncHealthConnectInternal(dateKey: String, announce: Boolean) {
        if (dateKey > DateKeys.today()) return
        if (!HealthConnectManager.isAvailable(app)) {
            if (announce) _messages.tryEmit("Health Connect unavailable")
            return
        }
        status.value = status.value.copy(hcSyncing = true)
        val result = withContext(Dispatchers.IO) {
            HealthConnectManager.syncForDate(app, repository, dateKey)
        }
        status.value = status.value.copy(hcSyncing = false)
        refreshTrends()
        if (announce && result != null) {
            _messages.tryEmit(
                "Synced · ${result.steps} steps, ${result.workoutsCount} workouts, ${result.bloodPressureCount} BP"
            )
        }
    }

    fun openHealthConnectSettings() = HealthConnectManager.openHealthConnectSettings(app)

    // --- Vitals (Blood Pressure & Pulse) ---
    fun addManualBloodPressure(systolic: Int, diastolic: Int, pulseBpm: Int? = null) {
        if (systolic <= 0 || diastolic <= 0) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.saveBloodPressure(
                listOf(
                    BloodPressureEntity(
                        id = UUID.randomUUID().toString(),
                        dateKey = selectedDate.value,
                        systolicMmHg = systolic.toDouble(),
                        diastolicMmHg = diastolic.toDouble(),
                        pulseBpm = pulseBpm?.takeIf { it > 0 },
                        recordedAtEpochMs = now,
                        sourcePackage = app.packageName,
                        updatedAt = now,
                        synced = false
                    )
                )
            )
            refreshTrends()
        }
    }

    fun deleteBloodPressure(id: String) {
        viewModelScope.launch {
            repository.deleteBloodPressure(id)
            refreshTrends()
        }
    }

    // --- Sleep & Digital Wellbeing ---
    fun startSleepMode() {
        viewModelScope.launch {
            SleepController.startSleepMode(repository)
            _messages.tryEmit("Sleep mode started")
        }
    }

    fun endSleepMode() {
        viewModelScope.launch {
            val dur = SleepController.endSleepModeAndSync(app, repository)
            if (dur != null) {
                _messages.tryEmit("Sleep saved · ${DateKeys.formatDurationMs(dur)}")
                refreshTrends()
            }
        }
    }

    fun syncActivitySleep() {
        viewModelScope.launch {
            if (!SleepController.hasUsageStatsPermission(app)) {
                _messages.tryEmit("Grant Usage Access first")
                SleepController.openUsageAccessSettings(app)
                return@launch
            }
            val detected = SleepController.syncDeviceActivitySleep(app, repository, selectedDate.value)
            val st = withContext(Dispatchers.IO) { ScreenTimeReader.readForDate(app, selectedDate.value) }
            status.value = status.value.copy(screenTime = st)
            refreshTrends()
            if (detected != null) {
                _messages.tryEmit("Synced · ${DateKeys.formatDurationMs(detected.durationMs)}")
            } else {
                _messages.tryEmit("No 2h+ screen-off gap found")
            }
        }
    }

    fun deleteSleep(id: String) {
        viewModelScope.launch {
            repository.deleteSleep(id)
            refreshTrends()
        }
    }

    fun saveSleepSession(existingId: String?, dateKey: String, startEpochMs: Long, endEpochMs: Long) {
        if (endEpochMs <= startEpochMs) {
            _messages.tryEmit("End time must be after start time")
            return
        }
        viewModelScope.launch {
            repository.saveSleepSession(existingId, dateKey, startEpochMs, endEpochMs)
            refreshTrends()
            _messages.tryEmit(if (existingId == null) "Sleep logged" else "Sleep updated")
        }
    }

    fun saveManualActivity(
        title: String,
        exerciseType: Int,
        startEpochMs: Long,
        endEpochMs: Long,
        caloriesKcal: Double
    ) {
        if (endEpochMs <= startEpochMs) return
        viewModelScope.launch {
            repository.saveManualActivitySession(
                dateKey = selectedDate.value,
                title = title,
                exerciseType = exerciseType,
                startEpochMs = startEpochMs,
                endEpochMs = endEpochMs,
                caloriesKcal = caloriesKcal,
                sourcePackage = app.packageName
            )
            refreshTrends()
            _messages.tryEmit("$title logged")
        }
    }

    fun deleteActivitySession(id: String) {
        viewModelScope.launch {
            repository.deleteActivitySession(id)
            refreshTrends()
        }
    }

    fun updateActivitySession(
        existing: ActivitySessionEntity,
        title: String,
        caloriesKcal: Double,
        steps: Long
    ) {
        viewModelScope.launch {
            repository.updateActivitySession(existing, title, caloriesKcal, steps)
            refreshTrends()
            _messages.tryEmit("Activity updated")
        }
    }

    fun openUsageAccessSettings() = SleepController.openUsageAccessSettings(app)
    fun openDigitalWellbeing() = ScreenTimeReader.openDigitalWellbeing(app)

    // --- Water ---
    fun addWater(amountMl: Int = 100) {
        viewModelScope.launch {
            repository.addWater(amountMl, selectedDate.value)
            refreshTrends()
        }
    }

    fun undoLastWater() {
        viewModelScope.launch {
            repository.undoLastWater(selectedDate.value)
            refreshTrends()
        }
    }

    fun deleteWater(id: String) {
        viewModelScope.launch {
            repository.deleteWater(id)
            refreshTrends()
        }
    }

    // --- Food Catalog CRUD ---
    fun saveMeal(
        existingId: String?,
        name: String,
        calories: Int,
        proteinG: Float,
        carbsG: Float,
        fatG: Float,
        fiberG: Float,
        sodiumMg: Int,
        logNow: Boolean
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val meal = if (existingId != null) {
            MealEntity(
                id = existingId,
                name = trimmed,
                calories = calories.coerceAtLeast(0),
                proteinG = proteinG.coerceAtLeast(0f),
                carbsG = carbsG.coerceAtLeast(0f),
                fatG = fatG.coerceAtLeast(0f),
                fiberG = fiberG.coerceAtLeast(0f),
                sodiumMg = sodiumMg.coerceAtLeast(0)
            )
        } else {
            MealEntity(
                name = trimmed,
                calories = calories.coerceAtLeast(0),
                proteinG = proteinG.coerceAtLeast(0f),
                carbsG = carbsG.coerceAtLeast(0f),
                fatG = fatG.coerceAtLeast(0f),
                fiberG = fiberG.coerceAtLeast(0f),
                sodiumMg = sodiumMg.coerceAtLeast(0)
            )
        }
        viewModelScope.launch {
            repository.saveMeal(meal, logImmediatelyDateKey = if (logNow) selectedDate.value else null)
            refreshTrends()
            _messages.tryEmit(if (existingId != null) "Updated ${meal.name}" else "Saved ${meal.name}")
        }
    }

    fun logMeal(meal: MealEntity, multiplier: Float = 1f) {
        viewModelScope.launch {
            repository.logMeal(meal, selectedDate.value, multiplier)
            refreshTrends()
            val label = if (multiplier == 1f) meal.name else "${meal.name} (${multiplier}×)"
            _messages.tryEmit("Logged $label")
        }
    }

    fun deleteMeal(id: String) {
        viewModelScope.launch { repository.deleteMeal(id) }
    }

    fun deleteFoodLog(id: String) {
        viewModelScope.launch {
            repository.deleteFoodLog(id)
            refreshTrends()
        }
    }

    fun updateFoodLogQuantity(log: com.healthtracker.data.model.FoodLogEntity, multiplier: Float) {
        viewModelScope.launch {
            val baseMeal = log.mealId?.let { id -> uiState.value.meals.find { it.id == id } }
            repository.updateFoodLogQuantity(log, baseMeal, multiplier)
            refreshTrends()
        }
    }

    // --- Meds ---
    fun saveMedication(
        existingId: String?,
        name: String,
        dosage: String,
        scheduleLabel: String,
        stockCount: Int,
        dosesPerDay: Int
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.saveMedication(
                if (existingId != null) {
                    MedicationEntity(
                        id = existingId,
                        name = trimmed,
                        dosage = dosage.trim(),
                        scheduleLabel = scheduleLabel.trim(),
                        stockCount = stockCount.coerceAtLeast(0),
                        dosesPerDay = dosesPerDay.coerceAtLeast(1)
                    )
                } else {
                    MedicationEntity(
                        name = trimmed,
                        dosage = dosage.trim(),
                        scheduleLabel = scheduleLabel.trim(),
                        stockCount = stockCount.coerceAtLeast(0),
                        dosesPerDay = dosesPerDay.coerceAtLeast(1)
                    )
                }
            )
            refreshTrends()
        }
    }

    fun refillMedication(id: String, addUnits: Int) {
        viewModelScope.launch {
            repository.refillMedication(id, addUnits)
            _messages.tryEmit("Refilled +$addUnits")
        }
    }

    // --- Notifications ---
    fun onNotificationPermissionResult(granted: Boolean) {
        status.value = status.value.copy(hasNotificationPermission = granted)
        if (granted) _messages.tryEmit("Smart reminders enabled")
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateNotificationsEnabled(enabled)
        }
    }

    fun sendTestReminder() {
        val top = uiState.value.reminders.firstOrNull()
        if (top != null) {
            NotificationHelper.showReminder(app, top, notificationId = 4099)
            _messages.tryEmit("Sent: ${top.title}")
        } else {
            _messages.tryEmit("All caught up — no pending reminders")
        }
    }

    // --- AI Coach Lifecycle (manual Gemini trigger to save free-tier quota; local .task loads only in foreground) ---
    fun onAppStarted() {
        viewModelScope.launch {
            if (!geminiAi.hasApiKey() && localAi.getSavedModelPath() != null) {
                status.value = status.value.copy(aiStatus = LocalAiStatus.LOADING)
                localAi.loadIfConfigured()
                status.value = status.value.copy(aiStatus = localAi.status, aiModelName = localAi.getModelDisplayName())
            }
        }
    }

    fun saveGeminiApiKey(key: String) {
        geminiAi.saveApiKey(key)
        val hasKey = geminiAi.hasApiKey()
        status.value = status.value.copy(hasGeminiKey = hasKey)
        if (hasKey) {
            _messages.tryEmit("Gemini key saved — generating tips…")
            generateAiCoaching()
        } else {
            status.value = status.value.copy(aiReminders = emptyList())
            _messages.tryEmit("Gemini key cleared")
        }
    }

    fun onAppStopped() {
        localAi.close()
        status.value = status.value.copy(aiStatus = localAi.status)
    }

    fun importAiModel(uri: android.net.Uri) {
        viewModelScope.launch {
            status.value = status.value.copy(aiStatus = LocalAiStatus.LOADING)
            val result = localAi.importModelFromUri(uri)
            if (result.isSuccess) {
                _messages.tryEmit("Local AI model imported")
                onAppStarted()
            } else {
                status.value = status.value.copy(aiStatus = LocalAiStatus.ERROR)
                _messages.tryEmit("Failed to import model")
            }
        }
    }

    fun generateAiCoaching() {
        viewModelScope.launch {
            val snapshot = repository.getDailySnapshot(selectedDate.value)
            val meds = repository.getMedicationStatuses(selectedDate.value)
            val lastWake = repository.getLatestWakeEpochMs(selectedDate.value)?.let { DateKeys.formatTime(it) }
            val pending = meds.filter { !it.taken }.flatMap { status ->
                if (status.totalDoses > 1) {
                    status.pendingDoseIndices.map { idx ->
                        "${status.medication.name} (${com.healthtracker.data.model.MedDoseLabels.labelFor(status.totalDoses, idx)})"
                    }
                } else {
                    listOf(status.medication.name)
                }
            }
            val lowStock = meds.filter { (it.medication.daysRemaining ?: 999) <= 5 }
                .map { "${it.medication.name} (${it.medication.daysRemaining}d)" }
            val important = uiState.value.tasksForDate.filter { it.isImportant && !it.isDone }.map { it.title }
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)

            // Prefer free-tier Gemini API when configured (0 MB on device)
            if (geminiAi.hasApiKey()) {
                status.value = status.value.copy(aiStatus = LocalAiStatus.GENERATING)
                val result = geminiAi.generateReminders(
                    snapshot = snapshot,
                    pendingMeds = pending,
                    lowStockMeds = lowStock,
                    importantTasks = important,
                    screenMinutes = uiState.value.screenTime.totalMinutes,
                    peakPeriod = status.value.peakActivePeriod,
                    lastWakeTime = lastWake,
                    hourOfDay = hour
                )
                result.onSuccess { tips ->
                    status.value = status.value.copy(
                        aiStatus = LocalAiStatus.READY,
                        aiReminders = tips
                    )
                    _messages.tryEmit("Updated with Gemini AI")
                }.onFailure { err ->
                    status.value = status.value.copy(aiStatus = LocalAiStatus.ERROR)
                    _messages.tryEmit(err.message ?: "Gemini failed")
                }
                return@launch
            }

            if (localAi.getSavedModelPath() == null) {
                _messages.tryEmit("Add a Gemini key or import a .task model in Settings")
                return@launch
            }
            status.value = status.value.copy(aiStatus = LocalAiStatus.LOADING)
            if (!localAi.loadIfConfigured()) {
                status.value = status.value.copy(aiStatus = localAi.status)
                return@launch
            }
            status.value = status.value.copy(aiStatus = LocalAiStatus.GENERATING)
            val aiList = localAi.generateReminders(
                snapshot = snapshot,
                pendingMeds = pending,
                lowStockMeds = lowStock,
                importantTasks = important,
                screenMinutes = uiState.value.screenTime.totalMinutes,
                peakPeriod = status.value.peakActivePeriod,
                lastWakeTime = lastWake
            )
            status.value = status.value.copy(
                aiStatus = localAi.status,
                aiReminders = aiList
            )
        }
    }

    override fun onCleared() {
        localAi.close()
        super.onCleared()
    }

    fun exportBackup() {
        viewModelScope.launch {
            val json = withContext(Dispatchers.IO) { repository.exportBackupJson() }
            val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(android.content.Intent.EXTRA_SUBJECT, "Health Tracker Backup")
                putExtra(android.content.Intent.EXTRA_TEXT, json)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = android.content.Intent.createChooser(sendIntent, "Export Backup").apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { app.startActivity(chooser) }
        }
    }

    fun toggleMed(medicationId: String, doseIndex: Int = 0) {
        viewModelScope.launch {
            repository.toggleMedTaken(medicationId, selectedDate.value, doseIndex)
            refreshTrends()
            refreshProductivityData()
        }
    }

    fun toggleMedForMedDate(medicationId: String, doseIndex: Int = 0) {
        val targetDate = medDate.value
        val medName = uiState.value.medicationsForMedDate
            .firstOrNull { it.medication.id == medicationId }
            ?.medication?.name
            ?: "Medication"
        viewModelScope.launch {
            val nowTaken = repository.toggleMedTaken(medicationId, targetDate, doseIndex)
            refreshTrends()
            refreshProductivityData()
            if (targetDate != DateKeys.today()) {
                val dayLabel = DateKeys.formatDisplayDate(targetDate)
                _messages.tryEmit(
                    if (nowTaken) "Marked $medName taken · $dayLabel"
                    else "Unmarked $medName · $dayLabel"
                )
            }
        }
    }

    fun deleteMedication(id: String) {
        viewModelScope.launch {
            repository.deleteMedication(id)
            refreshTrends()
        }
    }

    // --- Goals & Body Profile (BMI / Flexible Protein Target) ---
    fun updateBodyProfile(
        heightCm: Float,
        weightKg: Float,
        proteinMode: String,
        proteinGPerKg: Float,
        useAdjustedWeight: Boolean,
        proteinIsCap: Boolean,
        applyEstimatedProteinGoal: Int?
    ) {
        viewModelScope.launch {
            val current = uiState.value.settings
            repository.updateSettings(
                current.copy(
                    heightCm = heightCm.coerceIn(0f, 260f),
                    weightKg = weightKg.coerceIn(0f, 400f),
                    proteinMode = proteinMode,
                    proteinGPerKg = proteinGPerKg.coerceIn(0.3f, 2.5f),
                    useAdjustedWeight = useAdjustedWeight,
                    proteinIsCap = proteinIsCap,
                    proteinGoalG = applyEstimatedProteinGoal?.coerceAtLeast(15) ?: current.proteinGoalG
                )
            )
            _messages.tryEmit(
                if (applyEstimatedProteinGoal != null) "Body profile saved · Protein set to ${applyEstimatedProteinGoal}g"
                else "Body profile saved"
            )
        }
    }

    fun updateGoals(
        waterGoalMl: Int,
        sleepGoalMinutes: Int,
        calorieGoal: Int,
        proteinGoalG: Int,
        carbsGoalG: Int,
        fatGoalG: Int,
        sodiumGoalMg: Int,
        screenTimeLimitMinutes: Int
    ) {
        viewModelScope.launch {
            repository.updateSettings(
                uiState.value.settings.copy(
                    waterGoalMl = waterGoalMl.coerceAtLeast(500),
                    sleepGoalMinutes = sleepGoalMinutes.coerceAtLeast(60),
                    calorieGoal = calorieGoal.coerceAtLeast(500),
                    proteinGoalG = proteinGoalG.coerceAtLeast(10),
                    carbsGoalG = carbsGoalG.coerceAtLeast(10),
                    fatGoalG = fatGoalG.coerceAtLeast(10),
                    sodiumGoalMg = sodiumGoalMg.coerceAtLeast(500),
                    screenTimeLimitMinutes = screenTimeLimitMinutes.coerceAtLeast(15)
                )
            )
        }
    }
}
