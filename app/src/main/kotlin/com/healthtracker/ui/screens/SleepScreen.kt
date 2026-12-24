package com.healthtracker.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.healthtracker.data.DateKeys
import com.healthtracker.data.model.ActivityPresets
import com.healthtracker.data.model.ActivitySessionEntity
import com.healthtracker.data.model.SleepSessionEntity
import com.healthtracker.data.model.SleepSource
import com.healthtracker.health.HealthConnectManager
import com.healthtracker.ui.HealthUiState
import com.healthtracker.ui.theme.HealthTheme
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SleepScreen(
    state: HealthUiState,
    onStartSleep: () -> Unit,
    onEndSleep: () -> Unit,
    onSyncActivity: () -> Unit,
    onSyncHealthConnect: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onDeleteSleep: (String) -> Unit,
    onSaveSleepSession: (existingId: String?, dateKey: String, startEpochMs: Long, endEpochMs: Long) -> Unit = { _, _, _, _ -> },
    onSaveManualActivity: (title: String, exerciseType: Int, startEpochMs: Long, endEpochMs: Long, caloriesKcal: Double) -> Unit = { _, _, _, _, _ -> },
    onUpdateActivitySession: (ActivitySessionEntity, String, Double, Long) -> Unit = { _, _, _, _ -> },
    onDeleteActivitySession: (String) -> Unit = {},
    onOpenUsageSettings: () -> Unit,
    onOpenDigitalWellbeing: () -> Unit,
    onUpdateGoals: (
        waterMl: Int,
        sleepMin: Int,
        kcal: Int,
        protein: Int,
        carbs: Int,
        fat: Int,
        sodiumMg: Int,
        screenTimeLimitMin: Int
    ) -> Unit
) {
    var showGoalsSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var editingSleep by remember { mutableStateOf<SleepSessionEntity?>(null) }
    var showActivitySheet by remember { mutableStateOf(false) }
    var editingActivity by remember { mutableStateOf<ActivitySessionEntity?>(null) }
    val hc = HealthTheme.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Activity",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showGoalsSheet = true }) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Goals")
                }
            }
        }

        // Sleep Mode Control Card
        item {
            val active = state.activeSleep
            var sleepNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(active?.id) {
                if (active != null) {
                    while (true) {
                        sleepNowMs = System.currentTimeMillis()
                        kotlinx.coroutines.delay(15_000L)
                    }
                }
            }
            val elapsedText = active?.let {
                " · ${DateKeys.formatDurationMs((sleepNowMs - it.startEpochMs).coerceAtLeast(0L))}"
            }.orEmpty()
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (active != null) hc.sleep.accent else hc.sleep.softContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (active != null) "Sleeping since ${DateKeys.formatTime(active.startEpochMs)}$elapsedText" else "Sleep Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (active != null) com.healthtracker.ui.theme.onAccentColor(hc.sleep.accent) else hc.sleep.onSoftContainer
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = if (active != null) onEndSleep else onStartSleep,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (active != null) Icons.Rounded.Stop else Icons.Rounded.Bedtime,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (active != null) "Wake up" else "Start Sleep")
                        }
                        FilledTonalButton(onClick = onSyncActivity) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync")
                        }
                    }
                }
            }
        }

        // Health Connect & Google Fit Workouts
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = hc.activity.softContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.AutoMirrored.Rounded.DirectionsRun,
                            contentDescription = null,
                            tint = hc.activity.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Activities & Fit",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { showActivitySheet = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Log")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        if (state.hasHealthConnectPermission) {
                            FilledTonalButton(
                                onClick = onSyncHealthConnect,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(if (state.isSyncingHealthConnect) "Syncing…" else "Sync")
                            }
                        } else {
                            FilledTonalButton(
                                onClick = onRequestHealthConnect,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Connect")
                            }
                        }
                    }

                    // Prominent Calories Burnt + Steps + Avg HR strip (Health Connect + in-app workouts)
                    Spacer(modifier = Modifier.height(12.dp))
                    val m = state.activityMetrics
                    val totalBurnt = state.totalActiveCaloriesKcal.toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = hc.activity.accent.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text("Burnt", style = MaterialTheme.typography.labelSmall, color = hc.activity.onSoftContainer.copy(alpha = 0.72f))
                                Text(
                                    text = if (m != null || totalBurnt > 0) "$totalBurnt kcal" else "—",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = hc.activity.onSoftContainer
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = hc.activity.accent.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text("Steps", style = MaterialTheme.typography.labelSmall, color = hc.activity.onSoftContainer.copy(alpha = 0.72f))
                                Text(
                                    text = if (m != null) "${m.steps}" else "—",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = hc.activity.onSoftContainer
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = hc.activity.accent.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                val hasDist = (m?.distanceMeters ?: 0.0) > 50.0
                                Text(
                                    if (hasDist) "Distance" else "Avg HR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = hc.activity.onSoftContainer.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = when {
                                        hasDist -> "${String.format(java.util.Locale.US, "%.1f", m!!.distanceMeters / 1000.0)} km"
                                        m?.avgHeartRateBpm != null -> "${m.avgHeartRateBpm} bpm"
                                        else -> "—"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = hc.activity.onSoftContainer
                                )
                            }
                        }
                    }

                    if (state.activitySessions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        state.activitySessions.forEach { session ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { editingActivity = session }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = hc.activity.onSoftContainer
                                    )
                                    val kcalText = if (session.caloriesKcal > 0.0) " · ${session.caloriesKcal.roundToInt()} kcal" else ""
                                    val stepsText = if (session.steps > 0L) " · ${session.steps} steps" else ""
                                    Text(
                                        text = "${DateKeys.formatTime(session.startEpochMs)} – ${DateKeys.formatTime(session.endEpochMs)}$kcalText$stepsText · ${HealthConnectManager.sourceLabel(session.sourcePackage)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = hc.activity.onSoftContainer.copy(alpha = 0.76f)
                                    )
                                }
                                Text(
                                    text = DateKeys.formatDurationMs(session.durationMs),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = hc.activity.onSoftContainer
                                )
                                IconButton(
                                    onClick = { editingActivity = session },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit activity",
                                        tint = hc.activity.onSoftContainer.copy(alpha = 0.72f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteActivitySession(session.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete activity",
                                        tint = hc.activity.onSoftContainer.copy(alpha = 0.72f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap + Log to add Badminton, Walk, Run, etc. or Sync from Google Fit",
                            style = MaterialTheme.typography.bodySmall,
                            color = hc.activity.onSoftContainer.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }

        // Digital Wellbeing / Screen Time Card
        item {
            val screenMinutes = state.screenTime.totalMinutes
            val limitMin = state.settings.screenTimeLimitMinutes
            val isOver = limitMin > 0 && screenMinutes > limitMin
            val progress = if (limitMin > 0) (screenMinutes.toFloat() / limitMin).coerceIn(0f, 1f) else 0f

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isOver) hc.dangerContainer else hc.screen.softContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = if (isOver) hc.danger else hc.screen.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Screen Time",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = if (state.hasUsageAccess) onOpenDigitalWellbeing else onOpenUsageSettings,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (state.hasUsageAccess) "Wellbeing" else "Enable")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (state.hasUsageAccess) DateKeys.formatDurationMinutes(screenMinutes) else "—",
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "/ ${DateKeys.formatDurationMinutes(limitMin.toLong())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        strokeCap = StrokeCap.Round,
                        color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )

                    if (state.screenTime.topApps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        state.screenTime.topApps.forEach { app ->
                            val share = if (state.screenTime.totalDurationMs > 0) {
                                (app.durationMs.toFloat() / state.screenTime.totalDurationMs).coerceIn(0f, 1f)
                            } else 0f
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = DateKeys.formatDurationMs(app.durationMs),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                LinearProgressIndicator(
                                    progress = { share },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    strokeCap = StrokeCap.Round,
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            }
                        }
                    }
                }
            }
        }

        // Permissions Card (only shown when something still needs setup)
        if (!state.hasUsageAccess || !state.hasHealthConnectPermission) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PermissionRow(
                            title = "Usage access",
                            granted = state.hasUsageAccess,
                            onEnable = onOpenUsageSettings
                        )
                        PermissionRow(
                            title = "Health Connect",
                            granted = state.hasHealthConnectPermission,
                            onEnable = if (state.healthConnectAvailable) onRequestHealthConnect else onOpenHealthConnectSettings
                        )
                    }
                }
            }
        }

        // Sleep History (with Add & Edit support)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sleep History",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        editingSleep = null
                        showSleepSheet = true
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Add")
                }
            }
        }

        if (state.recentSleep.isNotEmpty()) {
            items(state.recentSleep, key = { it.id }) { session ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = DateKeys.formatDisplayDate(session.dateKey),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when (session.source) {
                                        SleepSource.HEALTH_CONNECT -> "Health Connect"
                                        SleepSource.DEVICE_ACTIVITY -> "Device Activity"
                                        else -> "Sleep Mode"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            val range = if (session.endEpochMs != null) {
                                "${DateKeys.formatTime(session.startEpochMs)} – ${DateKeys.formatTime(session.endEpochMs)}"
                            } else {
                                "Since ${DateKeys.formatTime(session.startEpochMs)}"
                            }
                            Text(
                                text = range,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (session.isActive) "Active" else DateKeys.formatDurationMs(session.durationMs()),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!session.isActive) {
                            IconButton(
                                onClick = {
                                    editingSleep = session
                                    showSleepSheet = true
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit sleep",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDeleteSleep(session.id) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSleepSheet) {
        SleepEditorSheet(
            initial = editingSleep,
            defaultDateKey = state.selectedDate,
            onDismiss = {
                showSleepSheet = false
                editingSleep = null
            },
            onSave = { existingId, dateKey, startMs, endMs ->
                onSaveSleepSession(existingId, dateKey, startMs, endMs)
                showSleepSheet = false
                editingSleep = null
            }
        )
    }

    if (showActivitySheet) {
        ActivityEditorSheet(
            weightKg = state.settings.weightKg,
            onDismiss = { showActivitySheet = false },
            onSave = { title, type, startMs, endMs, kcal ->
                onSaveManualActivity(title, type, startMs, endMs, kcal)
                showActivitySheet = false
            }
        )
    }

    editingActivity?.let { session ->
        EditActivitySheet(
            session = session,
            weightKg = state.settings.weightKg,
            onDismiss = { editingActivity = null },
            onSave = { title, kcal, steps ->
                onUpdateActivitySession(session, title, kcal, steps)
                editingActivity = null
            }
        )
    }

    if (showGoalsSheet) {
        var water by remember { mutableStateOf(state.settings.waterGoalMl.toString()) }
        var sleep by remember { mutableStateOf(state.settings.sleepGoalMinutes.toString()) }
        var kcal by remember { mutableStateOf(state.settings.calorieGoal.toString()) }
        var protein by remember { mutableStateOf(state.settings.proteinGoalG.toString()) }
        var carbs by remember { mutableStateOf(state.settings.carbsGoalG.toString()) }
        var fat by remember { mutableStateOf(state.settings.fatGoalG.toString()) }
        var sodium by remember { mutableStateOf(state.settings.sodiumGoalMg.toString()) }
        var screen by remember { mutableStateOf(state.settings.screenTimeLimitMinutes.toString()) }
        val goalsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(onDismissRequest = { showGoalsSheet = false }, sheetState = goalsSheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Daily Limits & Goals",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = water,
                        onValueChange = { water = it },
                        label = { Text("Water (ml)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sleep,
                        onValueChange = { sleep = it },
                        label = { Text("Sleep (min)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = kcal,
                        onValueChange = { kcal = it },
                        label = { Text("Calories (kcal)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sodium,
                        onValueChange = { sodium = it },
                        label = { Text("Sodium (mg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it },
                        label = { Text("Protein (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it },
                        label = { Text("Carbs (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it },
                        label = { Text("Fat (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = screen,
                    onValueChange = { screen = it },
                    label = { Text("Screen limit (min)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onUpdateGoals(
                            water.toIntOrNull() ?: state.settings.waterGoalMl,
                            sleep.toIntOrNull() ?: state.settings.sleepGoalMinutes,
                            kcal.toIntOrNull() ?: state.settings.calorieGoal,
                            protein.toIntOrNull() ?: state.settings.proteinGoalG,
                            carbs.toIntOrNull() ?: state.settings.carbsGoalG,
                            fat.toIntOrNull() ?: state.settings.fatGoalG,
                            sodium.toIntOrNull() ?: state.settings.sodiumGoalMg,
                            screen.toIntOrNull() ?: state.settings.screenTimeLimitMinutes
                        )
                        showGoalsSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    onEnable: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        if (granted) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = "Enabled",
                tint = MaterialTheme.colorScheme.primary
            )
        } else {
            FilledTonalButton(
                onClick = onEnable,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("Enable")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepEditorSheet(
    initial: SleepSessionEntity?,
    defaultDateKey: String,
    onDismiss: () -> Unit,
    onSave: (existingId: String?, dateKey: String, startEpochMs: Long, endEpochMs: Long) -> Unit
) {
    val context = LocalContext.current
    var dateKey by remember(initial) { mutableStateOf(initial?.dateKey ?: defaultDateKey) }
    val initStartCal = remember(initial) {
        Calendar.getInstance().apply {
            if (initial != null) timeInMillis = initial.startEpochMs
            else { set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 0) }
        }
    }
    val initEndCal = remember(initial) {
        Calendar.getInstance().apply {
            if (initial?.endEpochMs != null) timeInMillis = initial.endEpochMs
            else { set(Calendar.HOUR_OF_DAY, 6); set(Calendar.MINUTE, 30) }
        }
    }

    var startH by remember(initial) { mutableIntStateOf(initStartCal.get(Calendar.HOUR_OF_DAY)) }
    var startM by remember(initial) { mutableIntStateOf(initStartCal.get(Calendar.MINUTE)) }
    var endH by remember(initial) { mutableIntStateOf(initEndCal.get(Calendar.HOUR_OF_DAY)) }
    var endM by remember(initial) { mutableIntStateOf(initEndCal.get(Calendar.MINUTE)) }

    fun computeBounds(): Pair<Long, Long> {
        val parts = dateKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val mo = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
        val endCal = Calendar.getInstance().apply {
            set(y, mo, d, endH, endM, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startCal = Calendar.getInstance().apply {
            set(y, mo, d, startH, startM, 0)
            set(Calendar.MILLISECOND, 0)
            // If start time is >= end time, sleep started the previous evening (overnight)
            if (timeInMillis >= endCal.timeInMillis) add(Calendar.DAY_OF_YEAR, -1)
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }

    val (sMs, eMs) = computeBounds()
    val durMs = (eMs - sMs).coerceAtLeast(0L)
    val sleepSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sleepSheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Add Sleep" else "Edit Sleep",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            // Wake date selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Wake date", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { dateKey = DateKeys.shiftDays(dateKey, -1) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
                }
                Text(DateKeys.formatDisplayDate(dateKey), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { dateKey = DateKeys.shiftDays(dateKey, 1) }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = {
                        TimePickerDialog(context, { _, h, m -> startH = h; startM = m }, startH, startM, false).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Sleep: ${DateKeys.formatTime(sMs)}")
                }
                FilledTonalButton(
                    onClick = {
                        TimePickerDialog(context, { _, h, m -> endH = h; endM = m }, endH, endM, false).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Wake: ${DateKeys.formatTime(eMs)}")
                }
            }

            Text(
                text = "Duration: ${DateKeys.formatDurationMs(durMs)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Button(
                onClick = { onSave(initial?.id, dateKey, sMs, eMs) },
                enabled = durMs >= 60_000L,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (initial == null) "Save Sleep" else "Update Sleep")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ActivityEditorSheet(
    weightKg: Float,
    onDismiss: () -> Unit,
    onSave: (title: String, exerciseType: Int, startEpochMs: Long, endEpochMs: Long, caloriesKcal: Double) -> Unit
) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(ActivityPresets.ALL.first()) }
    var durationInput by remember { mutableStateOf("45") }
    val initCal = remember { Calendar.getInstance().apply { add(Calendar.MINUTE, -45) } }
    var startH by remember { mutableIntStateOf(initCal.get(Calendar.HOUR_OF_DAY)) }
    var startM by remember { mutableIntStateOf(initCal.get(Calendar.MINUTE)) }
    var kcalInput by remember(selected, durationInput) {
        mutableStateOf(
            ActivityPresets.estimateKcal(selected.met, weightKg, durationInput.toIntOrNull() ?: 45).toString()
        )
    }
    var customTitle by remember(selected) { mutableStateOf(selected.label) }

    val startCal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, startH)
        set(Calendar.MINUTE, startM)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val durMin = (durationInput.toIntOrNull() ?: 0).coerceAtLeast(1)
    val startMs = startCal.timeInMillis
    val endMs = startMs + durMin * 60_000L
    val activitySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = activitySheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Log Activity", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ActivityPresets.ALL.forEach { preset ->
                    FilterChip(
                        selected = selected.label == preset.label,
                        onClick = { selected = preset },
                        label = { Text(preset.label) }
                    )
                }
            }

            OutlinedTextField(
                value = customTitle,
                onValueChange = { customTitle = it },
                label = { Text("Activity name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 30, 45, 60, 90).forEach { m ->
                    FilterChip(
                        selected = durationInput == m.toString(),
                        onClick = { durationInput = m.toString() },
                        label = { Text("${m}m") }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = durationInput,
                    onValueChange = { durationInput = it },
                    label = { Text("Minutes") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = kcalInput,
                    onValueChange = { kcalInput = it },
                    label = { Text("Burnt (kcal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            FilledTonalButton(
                onClick = {
                    TimePickerDialog(context, { _, h, m -> startH = h; startM = m }, startH, startM, false).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Time: ${DateKeys.formatTime(startMs)} – ${DateKeys.formatTime(endMs)}")
            }

            Button(
                onClick = {
                    onSave(
                        customTitle.ifBlank { selected.label },
                        selected.exerciseType,
                        startMs,
                        endMs,
                        kcalInput.toDoubleOrNull() ?: 0.0
                    )
                },
                enabled = (durationInput.toIntOrNull() ?: 0) > 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Activity")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditActivitySheet(
    session: ActivitySessionEntity,
    weightKg: Float,
    onDismiss: () -> Unit,
    onSave: (title: String, caloriesKcal: Double, steps: Long) -> Unit
) {
    var title by remember(session) { mutableStateOf(session.title) }
    var kcalInput by remember(session) {
        mutableStateOf(if (session.caloriesKcal > 0.0) session.caloriesKcal.roundToInt().toString() else "")
    }
    var stepsInput by remember(session) {
        mutableStateOf(if (session.steps > 0L) session.steps.toString() else "")
    }
    val durationMin = (session.durationMs / 60_000L).toInt().coerceAtLeast(1)
    val matchedPreset = ActivityPresets.ALL.find {
        it.exerciseType == session.exerciseType || session.title.contains(it.label, ignoreCase = true)
    } ?: ActivityPresets.ALL.last()
    val estKcal = ActivityPresets.estimateKcal(matchedPreset.met, weightKg, durationMin)
    val editSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = editSheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Edit Activity", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                text = "${DateKeys.formatTime(session.startEpochMs)} – ${DateKeys.formatTime(session.endEpochMs)} · ${DateKeys.formatDurationMs(session.durationMs)} · ${HealthConnectManager.sourceLabel(session.sourcePackage)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Activity name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = kcalInput,
                    onValueChange = { kcalInput = it },
                    label = { Text("Burnt (kcal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = stepsInput,
                    onValueChange = { stepsInput = it },
                    label = { Text("Steps") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            FilledTonalButton(
                onClick = { kcalInput = estKcal.toString() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Use estimate (~$estKcal kcal for ${durationMin}m)")
            }
            Text(
                text = "Your edited values stay saved even after syncing with Health Connect again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    onSave(
                        title,
                        kcalInput.toDoubleOrNull() ?: session.caloriesKcal,
                        stepsInput.toLongOrNull() ?: session.steps
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Changes")
            }
        }
    }
}
