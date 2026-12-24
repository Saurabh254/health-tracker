package com.healthtracker.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.healthtracker.data.DateKeys
import com.healthtracker.data.model.BloodPressureEntity
import com.healthtracker.data.model.MedDoseLabels
import com.healthtracker.data.model.SleepSource
import com.healthtracker.data.repository.BpCategory
import com.healthtracker.data.repository.BpClassifier
import com.healthtracker.health.HealthConnectManager
import com.healthtracker.ui.HealthUiState
import com.healthtracker.ui.TrendMetric
import com.healthtracker.ui.theme.HealthTheme
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrendsScreen(
    state: HealthUiState,
    onSelectRange: (Int) -> Unit,
    onClearFocus: () -> Unit,
    onDeleteBp: (String) -> Unit,
    onDeleteSleep: (String) -> Unit = {},
    onDeleteActivitySession: (String) -> Unit = {},
    onDeleteWater: (String) -> Unit = {},
    onDeleteFoodLog: (String) -> Unit = {},
    onToggleMed: (String, Int) -> Unit = { _, _ -> },
    onOpenHealthSection: ((HealthSection) -> Unit)? = null,
    onReminderClick: (com.healthtracker.coach.ReminderTarget) -> Unit = {},
    onRefreshAi: () -> Unit = {},
    showRangeRow: Boolean = true
) {
    val hc = HealthTheme.colors
    val days = state.trends.days
    val bpList = state.trends.bloodPressure
    val focus = state.focusedTrendMetric

    fun show(metric: TrendMetric): Boolean = focus == null || focus == metric

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showRangeRow || focus != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (focus != null) {
                        IconButton(onClick = onClearFocus) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "All trends")
                        }
                    }
                    Text(
                        text = focus?.title ?: "Trends",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (showRangeRow || focus != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(7, 14, 30).forEach { range ->
                                FilterChip(
                                    selected = state.trendsRangeDays == range,
                                    onClick = { onSelectRange(range) },
                                    label = { Text("${range}d") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (focus == null && state.reminders.isNotEmpty()) {
            item {
                CoachAccordionCard(
                    reminders = state.reminders,
                    aiStatus = state.aiStatus,
                    onRefreshAi = onRefreshAi,
                    onClick = { onReminderClick(it.target) }
                )
            }
        }

        // 1. Blood Pressure
        if (show(TrendMetric.BP)) {
            item {
                BloodPressureChartCard(
                    readings = bpList,
                    accentColor = hc.bp.accent,
                    diastolicColor = hc.bpDiastolic,
                    bgColor = hc.bp.softContainer,
                    fgColor = hc.bp.onSoftContainer,
                    expanded = focus == TrendMetric.BP
                )
            }
        }

        // 2. Sleep
        if (show(TrendMetric.SLEEP)) {
            item {
                val sleepGoalHours = state.settings.sleepGoalMinutes / 60f
                val vals = days.map { it.sleepHours }
                MetricBarChartCard(
                    title = "Sleep",
                    labels = days.map { it.shortLabel },
                    values = vals,
                    goalValue = sleepGoalHours,
                    barColor = hc.sleep.accent,
                    bgColor = hc.sleep.softContainer,
                    fgColor = hc.sleep.onSoftContainer,
                    overLimitColor = hc.danger,
                    warnWhenOver = false,
                    valueSuffix = "h",
                    expanded = focus == TrendMetric.SLEEP
                )
            }
        }

        // 3. Steps
        if (show(TrendMetric.STEPS)) {
            item {
                MetricBarChartCard(
                    title = "Steps",
                    labels = days.map { it.shortLabel },
                    values = days.map { it.steps.toFloat() },
                    goalValue = 8000f,
                    barColor = hc.activity.accent,
                    bgColor = hc.activity.softContainer,
                    fgColor = hc.activity.onSoftContainer,
                    overLimitColor = hc.danger,
                    warnWhenOver = false,
                    valueSuffix = "",
                    expanded = focus == TrendMetric.STEPS
                )
            }
        }

        // 4. Calories
        if (show(TrendMetric.CALORIES)) {
            item {
                MetricBarChartCard(
                    title = "Calories",
                    labels = days.map { it.shortLabel },
                    values = days.map { it.calories.toFloat() },
                    goalValue = state.settings.calorieGoal.toFloat(),
                    barColor = hc.food.accent,
                    bgColor = hc.food.softContainer,
                    fgColor = hc.food.onSoftContainer,
                    overLimitColor = hc.danger,
                    warnWhenOver = true,
                    valueSuffix = " kcal",
                    expanded = focus == TrendMetric.CALORIES
                )
            }
        }

        // 5. Protein
        if (show(TrendMetric.PROTEIN)) {
            item {
                MetricBarChartCard(
                    title = "Protein",
                    labels = days.map { it.shortLabel },
                    values = days.map { it.proteinG },
                    goalValue = state.settings.proteinGoalG.toFloat(),
                    barColor = hc.protein,
                    bgColor = hc.protein.copy(alpha = 0.12f),
                    fgColor = MaterialTheme.colorScheme.onSurface,
                    overLimitColor = hc.danger,
                    warnWhenOver = state.settings.proteinIsCap,
                    valueSuffix = "g",
                    expanded = focus == TrendMetric.PROTEIN
                )
            }
        }

        // 6. Carbs
        if (show(TrendMetric.CARBS)) {
            item {
                MetricBarChartCard(
                    title = "Carbs",
                    labels = days.map { it.shortLabel },
                    values = days.map { it.carbsG },
                    goalValue = state.settings.carbsGoalG.toFloat(),
                    barColor = hc.carbs,
                    bgColor = hc.carbs.copy(alpha = 0.14f),
                    fgColor = MaterialTheme.colorScheme.onSurface,
                    overLimitColor = hc.danger,
                    warnWhenOver = true,
                    valueSuffix = "g",
                    expanded = focus == TrendMetric.CARBS
                )
            }
        }

        // 7. Fat
        if (show(TrendMetric.FAT)) {
            item {
                MetricBarChartCard(
                    title = "Fat",
                    labels = days.map { it.shortLabel },
                    values = days.map { it.fatG },
                    goalValue = state.settings.fatGoalG.toFloat(),
                    barColor = hc.fat,
                    bgColor = hc.fat.copy(alpha = 0.12f),
                    fgColor = MaterialTheme.colorScheme.onSurface,
                    overLimitColor = hc.danger,
                    warnWhenOver = true,
                    valueSuffix = "g",
                    expanded = focus == TrendMetric.FAT
                )
            }
        }

        // 8. Sodium
        if (show(TrendMetric.SODIUM)) {
            item {
                MetricBarChartCard(
                    title = "Sodium",
                    labels = days.map { it.shortLabel },
                    values = days.map { it.sodiumMg.toFloat() },
                    goalValue = state.settings.sodiumGoalMg.toFloat(),
                    barColor = hc.sodium,
                    bgColor = hc.sodium.copy(alpha = 0.12f),
                    fgColor = MaterialTheme.colorScheme.onSurface,
                    overLimitColor = hc.danger,
                    warnWhenOver = true,
                    valueSuffix = "mg",
                    expanded = focus == TrendMetric.SODIUM
                )
            }
        }

        // 9. Water
        if (show(TrendMetric.WATER)) {
            item {
                MetricBarChartCard(
                    title = "Water",
                    labels = days.map { it.shortLabel },
                    values = days.map { it.waterMl.toFloat() },
                    goalValue = state.settings.waterGoalMl.toFloat(),
                    barColor = hc.water.accent,
                    bgColor = hc.water.softContainer,
                    fgColor = hc.water.onSoftContainer,
                    overLimitColor = hc.danger,
                    warnWhenOver = false,
                    valueSuffix = "ml",
                    expanded = focus == TrendMetric.WATER
                )
            }
        }

        // 10. Screen Time
        if (show(TrendMetric.SCREEN)) {
            item {
                MetricBarChartCard(
                    title = "Screen Time",
                    labels = days.map { it.shortLabel },
                    values = days.map { it.screenTimeMinutes.toFloat() },
                    goalValue = state.settings.screenTimeLimitMinutes.toFloat(),
                    barColor = hc.screen.accent,
                    bgColor = hc.screen.softContainer,
                    fgColor = hc.screen.onSoftContainer,
                    overLimitColor = hc.danger,
                    warnWhenOver = true,
                    valueSuffix = "m",
                    expanded = focus == TrendMetric.SCREEN
                )
            }
        }

        // 11. Med Adherence
        if (show(TrendMetric.MEDS)) {
            item {
                val pctValues = days.map { if (it.medsTotal > 0) (it.medsTaken * 100f / it.medsTotal) else 0f }
                MetricBarChartCard(
                    title = "Med Adherence",
                    labels = days.map { it.shortLabel },
                    values = pctValues,
                    goalValue = 100f,
                    barColor = hc.meds.accent,
                    bgColor = hc.meds.softContainer,
                    fgColor = hc.meds.onSoftContainer,
                    overLimitColor = hc.danger,
                    warnWhenOver = false,
                    valueSuffix = "%",
                    forcedMax = 100f,
                    expanded = focus == TrendMetric.MEDS
                )
            }
        }

        // Focused Metric Detail Section — complete underlying records, logs & actions
        if (focus != null) {
            item {
                val targetSection = when (focus) {
                    TrendMetric.BP -> HealthSection.BP
                    TrendMetric.SLEEP, TrendMetric.STEPS, TrendMetric.SCREEN -> HealthSection.ACTIVE
                    TrendMetric.CALORIES, TrendMetric.PROTEIN, TrendMetric.CARBS, TrendMetric.FAT, TrendMetric.SODIUM -> HealthSection.FOOD
                    TrendMetric.MEDS -> HealthSection.MEDS
                    TrendMetric.WATER -> null
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (focus) {
                            TrendMetric.BP -> "All Vitals Readings (${state.recentBloodPressure.size})"
                            TrendMetric.SLEEP -> "Sleep Sessions (${state.recentSleep.size})"
                            TrendMetric.STEPS -> "Activity & Workouts (${DateKeys.formatDisplayDate(state.selectedDate)})"
                            TrendMetric.SCREEN -> "Top Apps (${DateKeys.formatDisplayDate(state.selectedDate)})"
                            TrendMetric.WATER -> "Water Logs (${DateKeys.formatDisplayDate(state.selectedDate)})"
                            TrendMetric.MEDS -> "Medications (${state.medsTaken}/${state.medsTotal} doses)"
                            else -> "Food Contributors (${DateKeys.formatDisplayDate(state.selectedDate)})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (targetSection != null && onOpenHealthSection != null) {
                        TextButton(onClick = { onOpenHealthSection(targetSection) }) {
                            Text("Manage →")
                        }
                    }
                }
            }

            when (focus) {
                TrendMetric.BP -> {
                    if (state.recentBloodPressure.isEmpty()) {
                        item { EmptyDetailCard("No vitals readings yet") }
                    } else {
                        items(state.recentBloodPressure, key = { "det-bp-${it.id}" }) { r ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = hc.bp.softContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = buildString {
                                                append("${r.systolicMmHg.roundToInt()} / ${r.diastolicMmHg.roundToInt()} mmHg")
                                                r.pulseBpm?.let { append(" · $it bpm") }
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = hc.bp.onSoftContainer
                                        )
                                        Text(
                                            text = "${DateKeys.formatDisplayDate(r.dateKey)} · ${DateKeys.formatTime(r.recordedAtEpochMs)} · ${HealthConnectManager.sourceLabel(r.sourcePackage)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = hc.bp.onSoftContainer.copy(alpha = 0.72f)
                                        )
                                    }
                                    BpBadge(BpClassifier.classify(r.systolicMmHg, r.diastolicMmHg))
                                    IconButton(onClick = { onDeleteBp(r.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = hc.bp.onSoftContainer.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }
                    }
                }

                TrendMetric.SLEEP -> {
                    val sessions = state.recentSleep.filter { !it.isActive }
                    if (sessions.isEmpty()) {
                        item { EmptyDetailCard("No sleep sessions recorded yet") }
                    } else {
                        items(sessions, key = { "det-sl-${it.id}" }) { s ->
                            val sourceName = when (s.source) {
                                SleepSource.MANUAL_MODE -> "Sleep Mode"
                                SleepSource.HEALTH_CONNECT -> "Health Connect"
                                SleepSource.DEVICE_ACTIVITY -> "Device Activity"
                                else -> s.source
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${DateKeys.formatDurationMs(s.durationMs())} · ${DateKeys.formatDisplayDate(s.dateKey)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${DateKeys.formatTime(s.startEpochMs)} – ${s.endEpochMs?.let { DateKeys.formatTime(it) } ?: "Active"} · $sourceName",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSleep(s.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                                    }
                                }
                            }
                        }
                    }
                }

                TrendMetric.STEPS -> {
                    val m = state.activityMetrics
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = hc.activity.softContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatPill("Steps", "${m?.steps ?: 0L}", hc.activity.onSoftContainer)
                                StatPill("Burnt", "${state.totalActiveCaloriesKcal.toInt()} kcal", hc.activity.onSoftContainer)
                                StatPill("Dist", String.format(Locale.US, "%.1f km", (m?.distanceMeters ?: 0.0) / 1000.0), hc.activity.onSoftContainer)
                                StatPill("Avg HR", m?.avgHeartRateBpm?.let { "$it" } ?: "—", hc.activity.onSoftContainer)
                            }
                        }
                    }
                    if (state.activitySessions.isEmpty()) {
                        item { EmptyDetailCard("No workouts synced for this day") }
                    } else {
                        items(state.activitySessions, key = { "det-act-${it.id}" }) { ws ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ws.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        val kcalPart = if (ws.caloriesKcal > 0.0) " · ${ws.caloriesKcal.roundToInt()} kcal" else ""
                                        val stepsPart = if (ws.steps > 0L) " · ${ws.steps} steps" else ""
                                        Text(
                                            text = "${DateKeys.formatDurationMs(ws.durationMs)}$kcalPart$stepsPart · ${DateKeys.formatTime(ws.startEpochMs)} – ${DateKeys.formatTime(ws.endEpochMs)} · ${HealthConnectManager.sourceLabel(ws.sourcePackage)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteActivitySession(ws.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete activity")
                                    }
                                }
                            }
                        }
                    }
                }

                TrendMetric.SCREEN -> {
                    val apps = state.screenTime.topApps
                    if (apps.isEmpty()) {
                        item { EmptyDetailCard(if (state.hasUsageAccess) "No app usage recorded yet" else "Grant Usage Access in Settings") }
                    } else {
                        val totalMin = state.screenTime.totalMinutes.coerceAtLeast(1L).toFloat()
                        items(apps, key = { "det-app-${it.packageName}" }) { app ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(app.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                        val appMinutes = app.durationMs / 60_000L
                                        Text(
                                            text = DateKeys.formatDurationMinutes(appMinutes),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = hc.screen.accent
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ((app.durationMs / 60_000f) / totalMin).coerceIn(0f, 1f) },
                                        color = hc.screen.accent,
                                        trackColor = hc.screen.softContainer,
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        }
                    }
                }

                TrendMetric.WATER -> {
                    if (state.waterLogs.isEmpty()) {
                        item { EmptyDetailCard("No water logged for this day") }
                    } else {
                        items(state.waterLogs, key = { "det-w-${it.id}" }) { w ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = hc.water.softContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${w.amountMl} ml", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = hc.water.onSoftContainer)
                                        Text(DateKeys.formatTime(w.loggedAtEpochMs), style = MaterialTheme.typography.bodySmall, color = hc.water.onSoftContainer.copy(alpha = 0.72f))
                                    }
                                    IconButton(onClick = { onDeleteWater(w.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = hc.water.onSoftContainer.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }
                    }
                }

                TrendMetric.MEDS -> {
                    if (state.medications.isEmpty()) {
                        item { EmptyDetailCard("No medications added yet") }
                    } else {
                        items(state.medications, key = { "det-med-${it.medication.id}" }) { status ->
                            val med = status.medication
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (status.taken) hc.meds.softContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(med.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            val stockText = med.daysRemaining?.let { "${med.stockCount} left · ~${it}d" } ?: "No stock set"
                                            Text(
                                                text = listOf(med.dosage, "${status.takenCount}/${status.totalDoses} doses", stockText)
                                                    .filter { it.isNotBlank() }.joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val labels = MedDoseLabels.labels(status.totalDoses)
                                        labels.forEachIndexed { idx, label ->
                                            val isTaken = idx in status.takenDoses
                                            FilterChip(
                                                selected = isTaken,
                                                onClick = { onToggleMed(med.id, idx) },
                                                label = { Text(label) },
                                                leadingIcon = if (isTaken) {
                                                    { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                                } else null
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // CALORIES / PROTEIN / CARBS / FAT / SODIUM — sorted by highest contributor first
                else -> {
                    val sortedLogs = when (focus) {
                        TrendMetric.PROTEIN -> state.foodLogs.sortedByDescending { it.proteinG }
                        TrendMetric.CARBS -> state.foodLogs.sortedByDescending { it.carbsG }
                        TrendMetric.FAT -> state.foodLogs.sortedByDescending { it.fatG }
                        TrendMetric.SODIUM -> state.foodLogs.sortedByDescending { it.sodiumMg }
                        else -> state.foodLogs.sortedByDescending { it.calories }
                    }
                    if (sortedLogs.isEmpty()) {
                        item { EmptyDetailCard("No food logged for this day") }
                    } else {
                        items(sortedLogs, key = { "det-food-${it.id}" }) { log ->
                            val badgeText = when (focus) {
                                TrendMetric.PROTEIN -> "${log.proteinG.roundToInt()}g P"
                                TrendMetric.CARBS -> "${log.carbsG.roundToInt()}g C"
                                TrendMetric.FAT -> "${log.fatG.roundToInt()}g F"
                                TrendMetric.SODIUM -> "${log.sodiumMg} mg"
                                else -> "${log.calories} kcal"
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(log.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "${DateKeys.formatTime(log.loggedAtEpochMs)} · ${log.calories} kcal · P ${log.proteinG.toInt()}g · C ${log.carbsG.toInt()}g · F ${log.fatG.toInt()}g · Na ${log.sodiumMg}mg",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteFoodLog(log.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BloodPressureChartCard(
    readings: List<BloodPressureEntity>,
    accentColor: Color,
    diastolicColor: Color,
    bgColor: Color,
    fgColor: Color,
    expanded: Boolean
) {
    val latest = readings.lastOrNull()
    val avgSys = if (readings.isNotEmpty()) readings.map { it.systolicMmHg }.average().roundToInt() else null
    val avgDia = if (readings.isNotEmpty()) readings.map { it.diastolicMmHg }.average().roundToInt() else null
    val pulseValues = readings.mapNotNull { it.pulseBpm }
    val avgPulse = if (pulseValues.isNotEmpty()) pulseValues.average().roundToInt() else null
    val hasPulse = pulseValues.isNotEmpty()
    val pulseColor = Color(0xFFF59E0B)
    val maxSys = readings.maxOfOrNull { it.systolicMmHg.roundToInt() }
    val minSys = readings.minOfOrNull { it.systolicMmHg.roundToInt() }

    Surface(shape = RoundedCornerShape(22.dp), color = bgColor, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Vitals", style = MaterialTheme.typography.titleMedium, color = fgColor, modifier = Modifier.weight(1f))
                if (latest != null) BpBadge(BpClassifier.classify(latest.systolicMmHg, latest.diastolicMmHg))
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (latest != null) "${latest.systolicMmHg.roundToInt()}/${latest.diastolicMmHg.roundToInt()}" else "—",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = fgColor
                )
                latest?.pulseBpm?.let { p ->
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "$p bpm",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = pulseColor,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (avgSys != null && avgDia != null) "Avg $avgSys/$avgDia mmHg" else "mmHg",
                    style = MaterialTheme.typography.bodySmall,
                    color = fgColor.copy(alpha = 0.72f),
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            if (latest != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Last measured ${DateKeys.formatDisplayDate(latest.dateKey)} at ${DateKeys.formatTime(latest.recordedAtEpochMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = fgColor.copy(alpha = 0.72f)
                )
            }

            if (expanded && minSys != null && maxSys != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatPill("Min Sys", "$minSys", fgColor)
                    StatPill("Avg Sys", "$avgSys", fgColor)
                    StatPill("Max Sys", "$maxSys", fgColor)
                    if (avgPulse != null) StatPill("Avg Pulse", "$avgPulse", fgColor) else StatPill("Count", "${readings.size}", fgColor)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(accentColor, "Systolic", fgColor)
                LegendDot(diastolicColor, "Diastolic", fgColor)
                if (hasPulse) LegendDot(pulseColor, "Pulse", fgColor)
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (readings.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    Text("No readings yet", style = MaterialTheme.typography.bodySmall, color = fgColor.copy(alpha = 0.6f))
                }
            } else {
                Canvas(modifier = Modifier.fillMaxWidth().height(if (expanded) 220.dp else 155.dp)) {
                    val minVal = 55f
                    val maxVal = max(165f, readings.maxOf { it.systolicMmHg.toFloat() } + 10f)
                    val span = max(1f, maxVal - minVal)
                    val topPad = 12.dp.toPx()
                    val bottomPad = 12.dp.toPx()
                    val chartHeight = size.height - topPad - bottomPad

                    fun yFor(v: Float): Float = topPad + chartHeight * (1f - ((v - minVal) / span))
                    fun xFor(i: Int): Float = if (readings.size == 1) size.width / 2f else {
                        i.toFloat() / (readings.size - 1).toFloat() * (size.width - 16.dp.toPx()) + 8.dp.toPx()
                    }

                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    listOf(140f, 120f, 80f).forEach { ref ->
                        val ry = yFor(ref)
                        drawLine(
                            color = fgColor.copy(alpha = if (ref == 140f) 0.35f else 0.18f),
                            start = Offset(0f, ry),
                            end = Offset(size.width, ry),
                            strokeWidth = 2f,
                            pathEffect = dash
                        )
                    }

                    val sysPath = Path()
                    val diaPath = Path()
                    val sysFill = Path()
                    readings.forEachIndexed { i, r ->
                        val x = xFor(i)
                        val ys = yFor(r.systolicMmHg.toFloat())
                        val yd = yFor(r.diastolicMmHg.toFloat())
                        if (i == 0) {
                            sysPath.moveTo(x, ys)
                            diaPath.moveTo(x, yd)
                            sysFill.moveTo(x, yd)
                            sysFill.lineTo(x, ys)
                        } else {
                            sysPath.lineTo(x, ys)
                            diaPath.lineTo(x, yd)
                            sysFill.lineTo(x, ys)
                        }
                    }
                    for (i in readings.indices.reversed()) {
                        sysFill.lineTo(xFor(i), yFor(readings[i].diastolicMmHg.toFloat()))
                    }
                    sysFill.close()

                    if (readings.size > 1) {
                        drawPath(
                            path = sysFill,
                            brush = Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.22f), diastolicColor.copy(alpha = 0.06f)))
                        )
                        drawPath(path = sysPath, color = accentColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(path = diaPath, color = diastolicColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

                        // Subtle dashed pulse line when pulse data is available
                        val pulsePath = Path()
                        var startedPulse = false
                        var pulseCount = 0
                        readings.forEachIndexed { i, r ->
                            val p = r.pulseBpm ?: return@forEachIndexed
                            val px = xFor(i)
                            val py = yFor(p.toFloat())
                            if (!startedPulse) {
                                pulsePath.moveTo(px, py)
                                startedPulse = true
                            } else {
                                pulsePath.lineTo(px, py)
                            }
                            pulseCount++
                        }
                        if (pulseCount > 1) {
                            drawPath(
                                path = pulsePath,
                                color = pulseColor,
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                )
                            )
                        }
                    }
                    readings.forEachIndexed { i, r ->
                        val x = xFor(i)
                        drawCircle(color = accentColor, radius = 4.5.dp.toPx(), center = Offset(x, yFor(r.systolicMmHg.toFloat())))
                        drawCircle(color = diastolicColor, radius = 4.dp.toPx(), center = Offset(x, yFor(r.diastolicMmHg.toFloat())))
                        r.pulseBpm?.let { p ->
                            drawCircle(color = pulseColor, radius = 3.5.dp.toPx(), center = Offset(x, yFor(p.toFloat())))
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(DateKeys.formatDisplayDate(readings.first().dateKey), style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.65f))
                    Text("120/80 · 140/90 ref", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.55f))
                    Text(DateKeys.formatDisplayDate(readings.last().dateKey), style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.65f))
                }
            }
        }
    }
}

@Composable
private fun MetricBarChartCard(
    title: String,
    labels: List<String>,
    values: List<Float>,
    goalValue: Float,
    barColor: Color,
    bgColor: Color,
    fgColor: Color,
    overLimitColor: Color,
    warnWhenOver: Boolean,
    valueSuffix: String,
    expanded: Boolean,
    forcedMax: Float? = null
) {
    val peak = forcedMax ?: max(max(goalValue * 1.18f, (values.maxOrNull() ?: 0f) * 1.12f), 1f)
    val latestValue = values.lastOrNull() ?: 0f
    val nonZero = values.filter { it > 0f }
    val avg = if (nonZero.isNotEmpty()) nonZero.average().toFloat() else 0f
    val maxV = values.maxOrNull() ?: 0f
    val minV = nonZero.minOrNull() ?: 0f
    val daysOver = if (warnWhenOver && goalValue > 0f) values.count { it > goalValue } else 0

    fun fmt(v: Float): String = if (valueSuffix == "h") {
        String.format(Locale.US, "%.1f", v) + "h"
    } else {
        "${v.roundToInt()}$valueSuffix"
    }

    Surface(shape = RoundedCornerShape(22.dp), color = bgColor, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = fgColor)
                    Text(
                        text = "Avg ${fmt(avg)} · ${if (warnWhenOver) "Limit" else "Goal"} ${fmt(goalValue)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = fgColor.copy(alpha = 0.7f)
                    )
                }
                val isOver = warnWhenOver && goalValue > 0f && latestValue > goalValue
                Text(
                    text = if (latestValue > 0f) fmt(latestValue) else "—",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isOver) overLimitColor else barColor
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatPill("Min", fmt(minV), fgColor)
                    StatPill("Avg", fmt(avg), fgColor)
                    StatPill("Max", fmt(maxV), fgColor)
                    if (warnWhenOver) StatPill("Over", "$daysOver d", if (daysOver > 0) overLimitColor else fgColor)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(if (expanded) 190.dp else 108.dp)) {
                val n = values.size.coerceAtLeast(1)
                val gap = if (n > 15) 3.dp.toPx() else 7.dp.toPx()
                val totalGap = gap * (n - 1)
                val barW = ((size.width - totalGap) / n).coerceAtLeast(4f)
                val corner = CornerRadius(barW / 2f, barW / 2f)

                if (goalValue > 0f && goalValue <= peak) {
                    val gy = size.height * (1f - (goalValue / peak))
                    drawLine(
                        color = if (warnWhenOver) overLimitColor.copy(alpha = 0.55f) else fgColor.copy(alpha = 0.3f),
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }

                values.forEachIndexed { idx, value ->
                    val x = idx * (barW + gap)
                    drawRoundRect(
                        color = fgColor.copy(alpha = 0.08f),
                        topLeft = Offset(x, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = corner
                    )
                    if (value > 0f) {
                        val ratio = (value / peak).coerceIn(0.04f, 1f)
                        val barH = size.height * ratio
                        val color = if (warnWhenOver && goalValue > 0f && value > goalValue) overLimitColor else barColor
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = corner
                        )
                    }
                }
            }

            if (labels.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                val step = when {
                    labels.size <= 7 -> 1
                    labels.size <= 14 -> 2
                    else -> 5
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    labels.forEachIndexed { i, lbl ->
                        val show = i % step == 0 || i == labels.lastIndex
                        Text(if (show) lbl else "", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, fgColor: Color) {
    Surface(shape = RoundedCornerShape(10.dp), color = fgColor.copy(alpha = 0.08f)) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.65f))
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fgColor)
        }
    }
}

@Composable
fun BpBadge(category: BpCategory) {
    val hc = HealthTheme.colors
    val (bg, fg) = when (category) {
        BpCategory.NORMAL -> hc.activity.softContainer to hc.activity.accent
        BpCategory.ELEVATED -> hc.food.softContainer to hc.food.accent
        BpCategory.HIGH_STAGE_1 -> hc.sodium.copy(alpha = 0.16f) to hc.sodium
        BpCategory.HIGH_STAGE_2 -> hc.dangerContainer to hc.danger
    }
    Surface(shape = RoundedCornerShape(10.dp), color = bg) {
        Text(
            text = category.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String, fgColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.78f))
    }
}

@Composable
private fun EmptyDetailCard(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
