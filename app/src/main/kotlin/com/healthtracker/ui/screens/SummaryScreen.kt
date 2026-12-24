package com.healthtracker.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healthtracker.coach.CoachReminder
import com.healthtracker.coach.ReminderCategory
import com.healthtracker.coach.ReminderTarget
import com.healthtracker.data.DateKeys
import com.healthtracker.data.repository.BpClassifier
import com.healthtracker.data.repository.LimitAlert
import com.healthtracker.ui.HealthUiState
import com.healthtracker.ui.TrendMetric
import com.healthtracker.ui.theme.HealthTheme
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    state: HealthUiState,
    onShiftDate: (Int) -> Unit,
    onStartSleep: () -> Unit,
    onEndSleep: () -> Unit,
    onAddManualBp: (Int, Int, Int?) -> Unit,
    onAddWater: (Int) -> Unit,
    onUndoWater: () -> Unit,
    onDeleteWater: (String) -> Unit,
    onToggleMed: (String, Int) -> Unit,
    onOpenTrend: (TrendMetric) -> Unit,
    onReminderClick: (ReminderTarget) -> Unit,
    onRefreshAi: () -> Unit,
    onRequestBpPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    showHeader: Boolean = true
) {
    val hc = HealthTheme.colors
    var showWaterSheet by remember { mutableStateOf(false) }
    var showBpSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact Top Bar with Date + Settings (hidden when embedded in Home toggle header)
        if (showHeader) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateKeys.formatDisplayDate(state.selectedDate),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onShiftDate(-1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
                    }
                    IconButton(
                        onClick = { onShiftDate(1) },
                        enabled = state.selectedDate != DateKeys.today()
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            }
        }

        // Coach Remediations Accordion at top of Home
        if (state.reminders.isNotEmpty()) {
            item {
                CoachAccordionCard(
                    reminders = state.reminders,
                    aiStatus = state.aiStatus,
                    onRefreshAi = onRefreshAi,
                    onClick = { onReminderClick(it.target) }
                )
            }
        }

        // Over-limit Warning Banner
        if (state.limitAlerts.isNotEmpty()) {
            item {
                LimitAlertsBanner(alerts = state.limitAlerts)
            }
        }

        // ROW 1: Blood Pressure | Sleep (compact square tiles)
        item {
            val latestBp = state.latestBloodPressure
            val bpCat = latestBp?.let { BpClassifier.classify(it.systolicMmHg, it.diastolicMmHg) }

            val goalMs = state.settings.sleepGoalMinutes * 60_000L
            val sleepProgress = if (goalMs > 0) (state.totalSleepMs.toFloat() / goalMs).coerceIn(0f, 1f) else 0f
            val sleepActive = state.activeSleep != null
            val sleepBg = if (sleepActive) hc.sleep.accent else hc.sleep.softContainer
            val sleepFg = if (sleepActive) com.healthtracker.ui.theme.onAccentColor(hc.sleep.accent) else hc.sleep.onSoftContainer
            val sleepAccent = if (sleepActive) com.healthtracker.ui.theme.onAccentColor(hc.sleep.accent) else hc.sleep.accent

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SquareTile(
                    icon = Icons.Rounded.Favorite,
                    title = "Vitals",
                    value = if (latestBp != null) {
                        "${latestBp.systolicMmHg.roundToInt()}/${latestBp.diastolicMmHg.roundToInt()}"
                    } else "—",
                    subLabel = when {
                        !state.hasBpPermission -> "Tap to allow Vitals"
                        latestBp != null -> buildString {
                            append(bpCat?.label ?: "Vitals")
                            latestBp.pulseBpm?.let { append(" · $it bpm") }
                            append(" · ${DateKeys.formatTime(latestBp.recordedAtEpochMs)}")
                        }
                        else -> "mmHg · bpm"
                    },
                    bg = hc.bp.softContainer,
                    fg = hc.bp.onSoftContainer,
                    accent = hc.bp.accent,
                    onClick = {
                        if (!state.hasBpPermission) onRequestBpPermission() else onOpenTrend(TrendMetric.BP)
                    },
                    trailingAction = {
                        MiniIconBtn(Icons.Rounded.Add, hc.bp.accent) { showBpSheet = true }
                    },
                    modifier = Modifier.weight(1f)
                )

                SquareTile(
                    icon = Icons.Rounded.Bedtime,
                    title = if (sleepActive) "Sleeping" else "Sleep",
                    value = if (state.totalSleepMs > 0L) DateKeys.formatDurationMs(state.totalSleepMs) else "—",
                    subLabel = "/ ${DateKeys.formatDurationMinutes(state.settings.sleepGoalMinutes.toLong())}",
                    progress = sleepProgress,
                    bg = sleepBg,
                    fg = sleepFg,
                    accent = sleepAccent,
                    onClick = { onOpenTrend(TrendMetric.SLEEP) },
                    trailingAction = {
                        MiniIconBtn(
                            icon = if (sleepActive) Icons.Rounded.Stop else Icons.Rounded.Bedtime,
                            tint = sleepAccent,
                            onClick = if (sleepActive) onEndSleep else onStartSleep
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ROW 2: Activity (Steps) | Water
        item {
            val metrics = state.activityMetrics
            val steps = metrics?.steps ?: 0L
            val stepsProgress = (steps / 8000f).coerceIn(0f, 1f)
            val waterProgress = if (state.settings.waterGoalMl > 0) {
                (state.totalWaterMl.toFloat() / state.settings.waterGoalMl).coerceIn(0f, 1f)
            } else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val burntKcal = state.totalActiveCaloriesKcal.toInt()
                val sessions = state.activitySessions
                val activitySub = buildString {
                    if (burntKcal > 0) append("$burntKcal kcal")
                    when {
                        sessions.size == 1 -> {
                            val s = sessions.first()
                            if (isNotEmpty()) append(" · ")
                            append("${s.title} ${DateKeys.formatDurationMs(s.durationMs)}")
                        }
                        sessions.size > 1 -> {
                            if (isNotEmpty()) append(" · ")
                            append("${sessions.size} workouts")
                        }
                        metrics != null && metrics.distanceMeters > 0 -> {
                            if (isNotEmpty()) append(" · ")
                            append("${String.format(Locale.US, "%.1f", metrics.distanceMeters / 1000.0)} km")
                        }
                    }
                    if (isEmpty()) append("Health Connect")
                }
                SquareTile(
                    icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    title = if (sessions.isNotEmpty() && steps == 0L) sessions.first().title else "Steps",
                    value = when {
                        metrics != null || steps > 0L -> "$steps"
                        burntKcal > 0 -> "$burntKcal"
                        else -> "—"
                    },
                    subLabel = activitySub,
                    progress = stepsProgress,
                    bg = hc.activity.softContainer,
                    fg = hc.activity.onSoftContainer,
                    accent = hc.activity.accent,
                    onClick = { onOpenTrend(TrendMetric.STEPS) },
                    modifier = Modifier.weight(1f)
                )

                SquareTile(
                    icon = Icons.Rounded.WaterDrop,
                    title = "Water",
                    value = "${state.totalWaterMl}",
                    subLabel = "/ ${state.settings.waterGoalMl} ml",
                    progress = waterProgress,
                    bg = hc.water.softContainer,
                    fg = hc.water.onSoftContainer,
                    accent = hc.water.accent,
                    onClick = { onOpenTrend(TrendMetric.WATER) },
                    trailingAction = {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (state.waterLogs.isNotEmpty()) {
                                MiniIconBtn(Icons.Rounded.Remove, hc.water.accent, onUndoWater)
                            }
                            MiniIconBtn(Icons.Rounded.Add, hc.water.accent) { onAddWater(100) }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ROW 3: Calories | Screen Time
        item {
            val kcalOver = state.settings.calorieGoal > 0 && state.totalCalories > state.settings.calorieGoal
            val kcalProgress = if (state.settings.calorieGoal > 0) {
                (state.totalCalories.toFloat() / state.settings.calorieGoal).coerceIn(0f, 1f)
            } else 0f

            val screenMin = state.screenTime.totalMinutes
            val screenLimit = state.settings.screenTimeLimitMinutes
            val screenOver = screenLimit > 0 && screenMin > screenLimit
            val screenProgress = if (screenLimit > 0) (screenMin.toFloat() / screenLimit).coerceIn(0f, 1f) else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SquareTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    title = "Calories",
                    value = "${state.totalCalories}",
                    subLabel = if (kcalOver) "+${state.totalCalories - state.settings.calorieGoal} over" else "/ ${state.settings.calorieGoal} kcal",
                    progress = kcalProgress,
                    bg = if (kcalOver) hc.dangerContainer else hc.food.softContainer,
                    fg = if (kcalOver) hc.danger else hc.food.onSoftContainer,
                    accent = if (kcalOver) hc.danger else hc.food.accent,
                    onClick = { onOpenTrend(TrendMetric.CALORIES) },
                    modifier = Modifier.weight(1f)
                )

                SquareTile(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = "Screen",
                    value = if (state.hasUsageAccess) DateKeys.formatDurationMinutes(screenMin) else "—",
                    subLabel = if (screenOver) "+${DateKeys.formatDurationMinutes(screenMin - screenLimit)} over" else "/ ${DateKeys.formatDurationMinutes(screenLimit.toLong())}",
                    progress = screenProgress,
                    bg = if (screenOver) hc.dangerContainer else hc.screen.softContainer,
                    fg = if (screenOver) hc.danger else hc.screen.onSoftContainer,
                    accent = if (screenOver) hc.danger else hc.screen.accent,
                    onClick = { onOpenTrend(TrendMetric.SCREEN) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ROW 4: Fat | Sodium (with instant over-limit red highlighting)
        item {
            val fatOver = state.settings.fatGoalG > 0 && state.totalFatG > state.settings.fatGoalG
            val fatProgress = if (state.settings.fatGoalG > 0) {
                (state.totalFatG / state.settings.fatGoalG).coerceIn(0f, 1f)
            } else 0f

            val naOver = state.settings.sodiumGoalMg > 0 && state.totalSodiumMg > state.settings.sodiumGoalMg
            val naProgress = if (state.settings.sodiumGoalMg > 0) {
                (state.totalSodiumMg.toFloat() / state.settings.sodiumGoalMg).coerceIn(0f, 1f)
            } else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SquareTile(
                    icon = Icons.Rounded.Opacity,
                    title = "Fat",
                    value = "${state.totalFatG.toInt()}g",
                    subLabel = if (fatOver) "+${(state.totalFatG - state.settings.fatGoalG).roundToInt()}g over" else "/ ${state.settings.fatGoalG}g",
                    progress = fatProgress,
                    bg = if (fatOver) hc.dangerContainer else hc.fat.copy(alpha = 0.12f),
                    fg = if (fatOver) hc.danger else MaterialTheme.colorScheme.onSurface,
                    accent = if (fatOver) hc.danger else hc.fat,
                    onClick = { onOpenTrend(TrendMetric.FAT) },
                    modifier = Modifier.weight(1f)
                )

                SquareTile(
                    icon = Icons.Rounded.Science,
                    title = "Sodium",
                    value = "${state.totalSodiumMg}",
                    subLabel = if (naOver) "+${state.totalSodiumMg - state.settings.sodiumGoalMg} mg over" else "/ ${state.settings.sodiumGoalMg} mg",
                    progress = naProgress,
                    bg = if (naOver) hc.dangerContainer else hc.sodium.copy(alpha = 0.12f),
                    fg = if (naOver) hc.danger else MaterialTheme.colorScheme.onSurface,
                    accent = if (naOver) hc.danger else hc.sodium,
                    onClick = { onOpenTrend(TrendMetric.SODIUM) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ROW 5: Protein | Carbs compact square tiles
        item {
            val proProgress = if (state.settings.proteinGoalG > 0) {
                (state.totalProteinG / state.settings.proteinGoalG).coerceIn(0f, 1f)
            } else 0f
            val carbProgress = if (state.settings.carbsGoalG > 0) {
                (state.totalCarbsG / state.settings.carbsGoalG).coerceIn(0f, 1f)
            } else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val proOver = state.settings.proteinIsCap && state.settings.proteinGoalG > 0 && state.totalProteinG > state.settings.proteinGoalG
                SquareTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    title = if (state.settings.proteinIsCap) "Protein cap" else "Protein",
                    value = "${state.totalProteinG.toInt()}g",
                    subLabel = if (proOver) "Over ${state.settings.proteinGoalG}g" else "/ ${state.settings.proteinGoalG}g",
                    progress = proProgress,
                    bg = if (proOver) hc.dangerContainer else hc.protein.copy(alpha = 0.12f),
                    fg = if (proOver) hc.danger else MaterialTheme.colorScheme.onSurface,
                    accent = if (proOver) hc.danger else hc.protein,
                    onClick = { onOpenTrend(TrendMetric.PROTEIN) },
                    modifier = Modifier.weight(1f)
                )

                SquareTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    title = "Carbs",
                    value = "${state.totalCarbsG.toInt()}g",
                    subLabel = "/ ${state.settings.carbsGoalG}g",
                    progress = carbProgress,
                    bg = hc.carbs.copy(alpha = 0.14f),
                    fg = MaterialTheme.colorScheme.onSurface,
                    accent = hc.carbs,
                    onClick = { onOpenTrend(TrendMetric.CARBS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Compact Meds Strip (click header -> Meds trend, tap chips -> toggle taken)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = hc.meds.softContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onOpenTrend(TrendMetric.MEDS) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Medication, contentDescription = null, tint = hc.meds.accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Meds", style = MaterialTheme.typography.titleMedium, color = hc.meds.onSoftContainer, modifier = Modifier.weight(1f))
                        Text("${state.medsTaken}/${state.medsTotal}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = hc.meds.accent)
                    }
                    if (state.medications.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            state.medications.forEach { item ->
                                if (item.totalDoses == 1) {
                                    FilterChip(
                                        selected = item.taken,
                                        onClick = { onToggleMed(item.medication.id, 0) },
                                        label = { Text(item.medication.name, fontSize = 12.sp) },
                                        leadingIcon = if (item.taken) {
                                            { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        } else null
                                    )
                                } else {
                                    val shorts = com.healthtracker.data.model.MedDoseLabels.shortLabels(item.totalDoses)
                                    shorts.forEachIndexed { idx, short ->
                                        val isTaken = idx in item.takenDoses
                                        FilterChip(
                                            selected = isTaken,
                                            onClick = { onToggleMed(item.medication.id, idx) },
                                            label = { Text("${item.medication.name} $short", fontSize = 12.sp) },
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
        }

        // Yesterday Recap Card (Health + Tasks performance)
        state.yesterdayRecap?.let { recap ->
            item {
                YesterdayRecapCard(recap = recap)
            }
        }

        // GitHub-style Contribution Streaks Grid (12 weeks × 7 days)
        if (state.streaks.heatmap.isNotEmpty()) {
            item {
                ContributionHeatmapCard(
                    heatmap = state.streaks.heatmap,
                    activeDays = state.streaks.activeDays
                )
            }
        }
    }

    if (showWaterSheet) {
        ModalBottomSheet(onDismissRequest = { showWaterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Water Log", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(12.dp))
                if (state.waterLogs.isEmpty()) {
                    Text("Empty", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.waterLogs, key = { it.id }) { log ->
                            Surface(shape = RoundedCornerShape(14.dp), color = hc.water.softContainer, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("+${log.amountMl} ml", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = hc.water.onSoftContainer, modifier = Modifier.weight(1f))
                                    Text(DateKeys.formatTime(log.loggedAtEpochMs), style = MaterialTheme.typography.bodySmall, color = hc.water.onSoftContainer.copy(alpha = 0.7f))
                                    IconButton(onClick = { onDeleteWater(log.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = hc.water.accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBpSheet) {
        var sys by remember { mutableStateOf("") }
        var dia by remember { mutableStateOf("") }
        var pulse by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showBpSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Log Vitals", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sys,
                        onValueChange = { sys = it },
                        label = { Text("Systolic") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dia,
                        onValueChange = { dia = it },
                        label = { Text("Diastolic") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pulse,
                        onValueChange = { pulse = it },
                        label = { Text("Pulse") },
                        placeholder = { Text("bpm") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        onAddManualBp(
                            sys.toIntOrNull() ?: 0,
                            dia.toIntOrNull() ?: 0,
                            pulse.toIntOrNull()?.takeIf { it > 0 }
                        )
                        showBpSheet = false
                    },
                    enabled = (sys.toIntOrNull() ?: 0) > 0 && (dia.toIntOrNull() ?: 0) > 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@Composable
private fun SquareTile(
    icon: ImageVector,
    title: String,
    value: String,
    subLabel: String,
    bg: Color,
    fg: Color,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        modifier = modifier
            .height(114.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = fg.copy(alpha = 0.85f),
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                trailingAction?.invoke()
            }

            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1
                )
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    strokeCap = StrokeCap.Round,
                    color = accent,
                    trackColor = fg.copy(alpha = 0.14f)
                )
            }
        }
    }
}

@Composable
private fun MiniIconBtn(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.size(26.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = tint.copy(alpha = 0.16f),
            contentColor = tint
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun YesterdayRecapCard(recap: com.healthtracker.data.repository.YesterdayRecap) {
    val hc = HealthTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Yesterday",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = hc.activity.softContainer
                ) {
                    Text(
                        text = "${recap.goalsMet}/${recap.goalsTracked} goals",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = hc.activity.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle yesterday recap",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Health",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RecapChip("Sleep", if (recap.sleepDurationMs > 0L) DateKeys.formatDurationMs(recap.sleepDurationMs) else "—", hc.sleep.softContainer, hc.sleep.onSoftContainer, Modifier.weight(1f))
                        RecapChip("Water", "${recap.waterMl}ml", hc.water.softContainer, hc.water.onSoftContainer, Modifier.weight(1f))
                        RecapChip("Steps", "${recap.steps}", hc.activity.softContainer, hc.activity.onSoftContainer, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val foodOver = recap.calories > recap.calorieGoal || recap.sodiumMg > recap.sodiumGoalMg || recap.fatG > recap.fatGoalG
                        RecapChip(
                            "Food",
                            "${recap.calories} kcal",
                            if (foodOver) hc.dangerContainer else hc.food.softContainer,
                            if (foodOver) hc.danger else hc.food.onSoftContainer,
                            Modifier.weight(1f)
                        )
                        RecapChip("Sodium", "${recap.sodiumMg}mg", hc.sodium.copy(alpha = 0.14f), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        RecapChip("Meds", "${recap.medsTaken}/${recap.medsTotal}", hc.meds.softContainer, hc.meds.onSoftContainer, Modifier.weight(1f))
                    }
                    Text(
                        text = "Tasks",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RecapChip("Completed", "${recap.tasksDone}/${recap.tasksTotal}", hc.screen.softContainer, hc.screen.onSoftContainer, Modifier.weight(1f))
                        RecapChip("Focus", DateKeys.formatDurationMinutes(recap.focusMinutes), hc.sleep.softContainer, hc.sleep.onSoftContainer, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ContributionHeatmapCard(
    heatmap: List<com.healthtracker.data.repository.HeatmapDay>,
    activeDays: Int
) {
    val isDark = MaterialTheme.colorScheme.background.red * 0.299f +
        MaterialTheme.colorScheme.background.green * 0.587f +
        MaterialTheme.colorScheme.background.blue * 0.114f < 0.5f

    val levelColors = remember(isDark) {
        if (isDark) {
            listOf(
                Color(0xFF1F2937), // 0 empty
                Color(0xFF0E4429), // 1
                Color(0xFF006D32), // 2
                Color(0xFF26A641), // 3
                Color(0xFF39D353)  // 4
            )
        } else {
            listOf(
                Color(0xFFE5E7EB), // 0 empty
                Color(0xFF9BE9A8), // 1
                Color(0xFF40C463), // 2
                Color(0xFF30A14E), // 3
                Color(0xFF216E39)  // 4
            )
        }
    }

    val todayKey = DateKeys.today()
    // Group 84 days into 12 columns (weeks) × 7 rows (days)
    val weeks = remember(heatmap) { heatmap.chunked(7) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Consistency",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$activeDays active days · 12w",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weeks.forEach { week ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (row in 0 until 7) {
                            val cell = week.getOrNull(row)
                            val color = cell?.let { levelColors[it.level.coerceIn(0, 4)] } ?: Color.Transparent
                            val isToday = cell?.dateKey == todayKey
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color)
                                    .then(
                                        if (isToday) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                        } else Modifier
                                    )
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Less",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp)
                )
                levelColors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 1.5.dp)
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.5.dp))
                            .background(c)
                    )
                }
                Text(
                    text = "More",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun StreakPill(label: String, days: Int, bg: Color, accent: Color) {
    Surface(shape = RoundedCornerShape(12.dp), color = bg) {
        Text(
            text = "🔥 ${days}d $label",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun RecapChip(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(shape = RoundedCornerShape(12.dp), color = bg, modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(label, fontSize = 10.sp, color = fg.copy(alpha = 0.7f))
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
        }
    }
}

@Composable
fun CoachAccordionCard(
    reminders: List<CoachReminder>,
    aiStatus: com.healthtracker.coach.LocalAiStatus = com.healthtracker.coach.LocalAiStatus.NO_MODEL,
    onRefreshAi: () -> Unit = {},
    onClick: (CoachReminder) -> Unit
) {
    val hc = HealthTheme.colors
    val urgentCount = reminders.count { it.isUrgent }
    var expanded by remember { mutableStateOf(false) }
    val isGenerating = aiStatus == com.healthtracker.coach.LocalAiStatus.GENERATING ||
        aiStatus == com.healthtracker.coach.LocalAiStatus.LOADING

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = hc.sleep.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Coach Remediations",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (urgentCount > 0) {
                    Surface(shape = RoundedCornerShape(8.dp), color = hc.dangerContainer) {
                        Text(
                            text = "$urgentCount urgent",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = hc.danger,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                } else {
                    Text(
                        text = "${reminders.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Centered AI Refresh button (manual trigger so free-tier quota is preserved)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        androidx.compose.material3.FilledTonalButton(
                            onClick = onRefreshAi,
                            enabled = !isGenerating,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isGenerating) "Refreshing AI…" else "Refresh with AI")
                        }
                    }

                    reminders.forEach { reminder ->
                        val (bg, fg) = when {
                            reminder.isUrgent -> hc.dangerContainer to hc.danger
                            reminder.category == ReminderCategory.MEDS || reminder.category == ReminderCategory.REFILL ->
                                hc.meds.softContainer to hc.meds.onSoftContainer
                            reminder.category == ReminderCategory.WATER ->
                                hc.water.softContainer to hc.water.onSoftContainer
                            reminder.category == ReminderCategory.FOOD ->
                                hc.food.softContainer to hc.food.onSoftContainer
                            reminder.category == ReminderCategory.ACTIVITY ->
                                hc.activity.softContainer to hc.activity.onSoftContainer
                            reminder.category == ReminderCategory.SCREEN ->
                                hc.screen.softContainer to hc.screen.onSoftContainer
                            else -> hc.sleep.softContainer to hc.sleep.onSoftContainer
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onClick(reminder) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = reminder.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = fg
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = reminder.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 16.sp,
                                    color = fg.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LimitAlertsBanner(alerts: List<LimitAlert>) {
    val hc = HealthTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = hc.dangerContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = hc.danger, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Limit Exceeded", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = hc.danger)
            }
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                alerts.forEach { alert ->
                    Surface(shape = RoundedCornerShape(8.dp), color = hc.danger.copy(alpha = 0.14f)) {
                        Text(
                            text = "${alert.metric} ${alert.detail}",
                            style = MaterialTheme.typography.labelSmall,
                            color = hc.danger,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OverLimitChip(text: String) {
    val hc = HealthTheme.colors
    Surface(shape = RoundedCornerShape(8.dp), color = hc.danger.copy(alpha = 0.16f)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = hc.danger,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun MacroBar(
    label: String,
    value: Float,
    goal: Int,
    unit: String = "g",
    modifier: Modifier = Modifier,
    warnOnOver: Boolean = false,
    barColor: Color = MaterialTheme.colorScheme.primary
) {
    val hc = HealthTheme.colors
    val isOver = warnOnOver && goal > 0 && value > goal
    val progress = if (goal > 0) (value / goal).coerceIn(0f, 1f) else 0f
    val accent = if (isOver) hc.danger else barColor

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isOver) hc.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (isOver) {
                Text(
                    text = "+${(value - goal).toInt()}$unit",
                    style = MaterialTheme.typography.labelSmall,
                    color = hc.danger,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = "${value.toInt()}$unit / $goal$unit",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (isOver) hc.danger else MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            strokeCap = StrokeCap.Round,
            color = accent,
            trackColor = accent.copy(alpha = 0.16f)
        )
    }
}
