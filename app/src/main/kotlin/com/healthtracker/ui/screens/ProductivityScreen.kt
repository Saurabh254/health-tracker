package com.healthtracker.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healthtracker.data.DateKeys
import com.healthtracker.data.model.TaskCategories
import com.healthtracker.data.model.TaskEffort
import com.healthtracker.data.model.TaskEntity
import com.healthtracker.data.model.TaskTimeLogEntity
import com.healthtracker.ui.HealthUiState
import com.healthtracker.ui.theme.HealthTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private val TaskPalette = listOf(
    Color(0xFF4F46E5), // Indigo
    Color(0xFF0EA5E9), // Sky
    Color(0xFF10B981), // Emerald
    Color(0xFFF59E0B), // Amber
    Color(0xFFEC4899), // Pink
    Color(0xFF8B5CF6), // Violet
    Color(0xFFF97316), // Orange
    Color(0xFF14B8A6)  // Teal
)

private enum class ProductivitySection(val label: String) {
    TODAY("Today"),
    CALENDAR("Calendar"),
    TRENDS("Trends")
}

private enum class TaskFilter(val label: String) {
    ALL("All"),
    IMPORTANT("★ Important"),
    HIGH("High"),
    OPEN("Open")
}

private data class PieSlice(
    val label: String,
    val minutes: Float,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductivityScreen(
    state: HealthUiState,
    onSelectDate: (String) -> Unit,
    onShiftDate: (Int) -> Unit,
    onSaveTask: (existingId: String?, title: String, category: String, effort: String, isImportant: Boolean, targetMin: Int, colorIndex: Int) -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit,
    onToggleTimer: (String) -> Unit,
    onAddManualTime: (String, Int) -> Unit,
    onDeleteTimeLog: (String) -> Unit,
    onCarryOverTasks: () -> Unit = {},
    onSelectTrendsRange: (Int) -> Unit
) {
    val hc = HealthTheme.colors
    var section by remember { mutableStateOf(ProductivitySection.TODAY) }
    var calendarMode by remember { mutableStateOf("MONTH") }
    var taskFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var showEditor by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }

    // Live ticker for running timer
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.runningTaskLog?.id) {
        if (state.runningTaskLog != null) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val durationByTaskMs = remember(state.taskLogsForDate, nowMs, state.runningTaskLog) {
        val map = mutableMapOf<String, Long>()
        state.taskLogsForDate.forEach { log ->
            val dur = log.durationMs(if (log.isRunning) nowMs else System.currentTimeMillis())
            map[log.taskId] = (map[log.taskId] ?: 0L) + dur
        }
        map
    }

    val totalDayMinutes = (durationByTaskMs.values.sum() / 60_000L)
    val filteredTasks = remember(state.tasksForDate, taskFilter) {
        when (taskFilter) {
            TaskFilter.ALL -> state.tasksForDate
            TaskFilter.IMPORTANT -> state.tasksForDate.filter { it.isImportant }
            TaskFilter.HIGH -> state.tasksForDate.filter { it.effort == TaskEffort.HIGH }
            TaskFilter.OPEN -> state.tasksForDate.filter { !it.isDone }
        }
    }
    val dailyPieSlices = remember(state.tasksForDate, durationByTaskMs) {
        state.tasksForDate.mapNotNull { task ->
            val ms = durationByTaskMs[task.id] ?: 0L
            if (ms > 0L) {
                PieSlice(
                    label = task.title,
                    minutes = ms / 60_000f,
                    color = TaskPalette[task.colorIndex.mod(TaskPalette.size)]
                )
            } else null
        }.sortedByDescending { it.minutes }
    }

    Scaffold(
        floatingActionButton = {
            if (section != ProductivitySection.TRENDS) {
                FloatingActionButton(
                    containerColor = hc.sleep.accent,
                    contentColor = com.healthtracker.ui.theme.onAccentColor(hc.sleep.accent),
                    modifier = Modifier.padding(bottom = 86.dp),
                    onClick = {
                        editingTask = null
                        showEditor = true
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add task")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 176.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Section Switcher
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tasks",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (section == ProductivitySection.TODAY) {
                            IconButton(onClick = { onShiftDate(-1) }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
                            }
                            Text(
                                text = DateKeys.formatDisplayDate(state.taskDate),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(onClick = { onShiftDate(1) }) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProductivitySection.entries.forEach { tab ->
                            FilterChip(
                                selected = section == tab,
                                onClick = { section = tab },
                                label = { Text(tab.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            when (section) {
                ProductivitySection.TODAY -> {
                    // Running Timer Banner
                    val running = state.runningTaskLog
                    if (running != null) {
                        item {
                            val runningTask = state.tasksForDate.find { it.id == running.taskId }
                            val elapsedSec = ((nowMs - running.startEpochMs).coerceAtLeast(0L)) / 1000L
                            val onTimerBg = com.healthtracker.ui.theme.onAccentColor(hc.sleep.accent)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = hc.sleep.accent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = runningTask?.title ?: "Running",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = onTimerBg
                                        )
                                        Text(
                                            text = formatStopwatch(elapsedSec),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = onTimerBg
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = { onToggleTimer(running.taskId) },
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = onTimerBg.copy(alpha = 0.20f),
                                            contentColor = onTimerBg
                                        )
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = "Stop")
                                    }
                                }
                            }
                        }
                    }

                    // Daily Time Donut Pie Chart + Done/Target summary
                    item {
                        val doneCount = state.tasksForDate.count { it.isDone }
                        val targetMin = state.tasksForDate.sumOf { it.targetMinutes }.toLong()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DonutChartCard(
                                title = "Daily Time",
                                centerValue = if (totalDayMinutes > 0L) {
                                    DateKeys.formatDurationMinutes(totalDayMinutes)
                                } else "0m",
                                slices = dailyPieSlices,
                                bgColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            if (state.tasksForDate.isNotEmpty() || state.carryOverTasksCount > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (state.tasksForDate.isNotEmpty()) {
                                        Text(
                                            text = "$doneCount/${state.tasksForDate.size} done · ${DateKeys.formatDurationMinutes(totalDayMinutes)} / ${DateKeys.formatDurationMinutes(targetMin)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                    if (state.carryOverTasksCount > 0 && state.taskDate == DateKeys.today()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = hc.sleep.softContainer,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(onClick = onCarryOverTasks)
                                        ) {
                                            Text(
                                                text = "Carry over ${state.carryOverTasksCount} from yesterday",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = hc.sleep.accent,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick Filter Chips
                    if (state.tasksForDate.isNotEmpty()) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TaskFilter.entries.forEach { f ->
                                    FilterChip(
                                        selected = taskFilter == f,
                                        onClick = { taskFilter = f },
                                        label = { Text(f.label, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }

                    // Tasks List
                    if (filteredTasks.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (state.tasksForDate.isEmpty()) "Tap + to add a task" else "No matching tasks",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredTasks, key = { it.id }) { task ->
                            val spentMs = durationByTaskMs[task.id] ?: 0L
                            val isRunning = state.runningTaskLog?.taskId == task.id
                            TaskRowCard(
                                task = task,
                                spentMs = spentMs,
                                isRunning = isRunning,
                                onToggleDone = { onToggleTaskDone(task) },
                                onToggleTimer = { onToggleTimer(task.id) },
                                onAdd15 = { onAddManualTime(task.id, 15) },
                                onEdit = {
                                    editingTask = task
                                    showEditor = true
                                },
                                onDelete = { onDeleteTask(task.id) }
                            )
                        }
                    }

                    // Time Logs for Selected Day
                    if (state.taskLogsForDate.isNotEmpty()) {
                        item {
                            Text(
                                text = "Sessions",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(state.taskLogsForDate.filter { !it.isRunning }, key = { it.id }) { log ->
                            val title = state.tasksForDate.find { it.id == log.taskId }?.title ?: "Task"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = "${DateKeys.formatTime(log.startEpochMs)} – ${log.endEpochMs?.let { DateKeys.formatTime(it) } ?: "…"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = DateKeys.formatDurationMs(log.durationMs()),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { onDeleteTimeLog(log.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                ProductivitySection.CALENDAR -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = calendarMode == "MONTH",
                                onClick = { calendarMode = "MONTH" },
                                label = { Text("Month") }
                            )
                            FilterChip(
                                selected = calendarMode == "DAY",
                                onClick = { calendarMode = "DAY" },
                                label = { Text("Day Timeline") }
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (calendarMode == "DAY") {
                                Text(
                                    text = DateKeys.formatDurationMinutes(totalDayMinutes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = hc.sleep.accent
                                )
                            }
                        }
                    }

                    if (calendarMode == "MONTH") {
                        item {
                            MonthCalendarCard(
                                selectedDate = state.taskDate,
                                summaries = state.calendarMonthSummaries,
                                onSelectDate = { dateKey ->
                                    if (dateKey == state.taskDate) {
                                        calendarMode = "DAY"
                                    } else {
                                        onSelectDate(dateKey)
                                    }
                                }
                            )
                        }

                        item {
                            val daySummary = state.calendarMonthSummaries[state.taskDate]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = DateKeys.formatDisplayDate(state.taskDate),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${daySummary?.tasksDone ?: 0}/${daySummary?.tasksTotal ?: 0} done · ${DateKeys.formatDurationMinutes(daySummary?.totalMinutes ?: 0L)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilterChip(
                                    selected = false,
                                    onClick = { calendarMode = "DAY" },
                                    label = { Text("Timeline →") }
                                )
                            }
                        }

                        if (state.tasksForDate.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No tasks for this day",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(state.tasksForDate, key = { it.id }) { task ->
                                TaskRowCard(
                                    task = task,
                                    spentMs = durationByTaskMs[task.id] ?: 0L,
                                    isRunning = state.runningTaskLog?.taskId == task.id,
                                    onToggleDone = { onToggleTaskDone(task) },
                                    onToggleTimer = { onToggleTimer(task.id) },
                                    onAdd15 = { onAddManualTime(task.id, 15) },
                                    onEdit = {
                                        editingTask = task
                                        showEditor = true
                                    },
                                    onDelete = { onDeleteTask(task.id) }
                                )
                            }
                        }
                    } else {
                        item {
                            DayTimelineCard(
                                selectedDate = state.taskDate,
                                tasks = state.tasksForDate,
                                logs = state.taskLogsForDate,
                                nowMs = nowMs,
                                onShiftDate = onShiftDate,
                                onEditTask = { task ->
                                    editingTask = task
                                    showEditor = true
                                }
                            )
                        }

                        // Compact strip for tasks scheduled on this day with no time logged yet
                        val loggedTaskIds = state.taskLogsForDate.map { it.taskId }.toSet()
                        val unlogged = state.tasksForDate.filter { it.id !in loggedTaskIds }
                        if (unlogged.isNotEmpty()) {
                            item {
                                Text(
                                    text = "No time logged yet (${unlogged.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(unlogged, key = { "unlogged-${it.id}" }) { task ->
                                TaskRowCard(
                                    task = task,
                                    spentMs = 0L,
                                    isRunning = false,
                                    onToggleDone = { onToggleTaskDone(task) },
                                    onToggleTimer = { onToggleTimer(task.id) },
                                    onAdd15 = { onAddManualTime(task.id, 15) },
                                    onEdit = {
                                        editingTask = task
                                        showEditor = true
                                    },
                                    onDelete = { onDeleteTask(task.id) }
                                )
                            }
                        }
                    }
                }

                ProductivitySection.TRENDS -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(7, 14, 30).forEach { range ->
                                FilterChip(
                                    selected = state.productivityTrendsRangeDays == range,
                                    onClick = { onSelectTrendsRange(range) },
                                    label = { Text("${range}d") }
                                )
                            }
                        }
                    }

                    item {
                        val days = state.productivityTrends.days
                        val vals = days.map { it.focusMinutes.toFloat() }
                        val avg = vals.filter { it > 0f }.let { if (it.isEmpty()) 0 else it.average().roundToInt() }
                        SimpleBarTrendCard(
                            title = "Focus Time",
                            subtitle = "Avg ${DateKeys.formatDurationMinutes(avg.toLong())} · Total ${DateKeys.formatDurationMinutes(days.sumOf { it.focusMinutes })}",
                            labels = days.map { it.shortLabel },
                            values = vals,
                            barColor = hc.sleep.accent,
                            bgColor = hc.sleep.softContainer,
                            fgColor = hc.sleep.onSoftContainer,
                            suffix = "m"
                        )
                    }

                    item {
                        val days = state.productivityTrends.days
                        val pcts = days.map {
                            if (it.tasksTotal > 0) (it.tasksDone * 100f / it.tasksTotal) else 0f
                        }
                        val avgPct = pcts.filter { it > 0f }.let { if (it.isEmpty()) 0 else it.average().roundToInt() }
                        SimpleBarTrendCard(
                            title = "Completion Rate",
                            subtitle = "Avg $avgPct%",
                            labels = days.map { it.shortLabel },
                            values = pcts,
                            barColor = hc.activity.accent,
                            bgColor = hc.activity.softContainer,
                            fgColor = hc.activity.onSoftContainer,
                            suffix = "%",
                            forcedMax = 100f
                        )
                    }

                    item {
                        val catSlices = state.productivityTrends.minutesByCategory.entries
                            .sortedByDescending { it.value }
                            .mapIndexed { i, (cat, min) ->
                                PieSlice(
                                    label = cat,
                                    minutes = min.toFloat(),
                                    color = TaskPalette[i.mod(TaskPalette.size)]
                                )
                            }
                        val totalCatMin = state.productivityTrends.minutesByCategory.values.sum()
                        DonutChartCard(
                            title = "By Category (${state.productivityTrendsRangeDays}d)",
                            centerValue = DateKeys.formatDurationMinutes(totalCatMin),
                            slices = catSlices,
                            bgColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        TaskEditorSheet(
            initial = editingTask,
            onDismiss = {
                showEditor = false
                editingTask = null
            },
            onSave = { id, title, cat, effort, important, target, colorIdx ->
                onSaveTask(id, title, cat, effort, important, target, colorIdx)
                showEditor = false
                editingTask = null
            }
        )
    }
}

@Composable
private fun TaskRowCard(
    task: TaskEntity,
    spentMs: Long,
    isRunning: Boolean,
    onToggleDone: () -> Unit,
    onToggleTimer: () -> Unit,
    onAdd15: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = TaskPalette[task.colorIndex.mod(TaskPalette.size)]
    val targetMs = (task.targetMinutes.coerceAtLeast(1) * 60_000L)
    val progress = (spentMs.toFloat() / targetMs).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isRunning) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isRunning) Modifier.border(1.5.dp, accent, RoundedCornerShape(18.dp)) else Modifier
            )
    ) {
        Column(modifier = Modifier.padding(start = 8.dp, end = 6.dp, top = 8.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleDone) {
                    Icon(
                        imageVector = if (task.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "Toggle done",
                        tint = if (task.isDone) accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (task.isImportant) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = "Important",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                            maxLines = 1
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val (effortBg, effortFg, effortLabel) = when (task.effort) {
                            TaskEffort.HIGH -> Triple(Color(0xFFDC2626).copy(alpha = 0.14f), Color(0xFFDC2626), "High")
                            TaskEffort.LOW -> Triple(Color(0xFF059669).copy(alpha = 0.14f), Color(0xFF059669), "Low")
                            else -> Triple(Color(0xFFD97706).copy(alpha = 0.14f), Color(0xFFD97706), "Med")
                        }
                        Surface(shape = RoundedCornerShape(6.dp), color = effortBg) {
                            Text(
                                text = effortLabel,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = effortFg,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        Text(
                            text = "${task.category} · ${DateKeys.formatDurationMs(spentMs)} / ${task.targetMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalIconButton(
                    onClick = onToggleTimer,
                    modifier = Modifier.size(34.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = accent.copy(alpha = 0.18f),
                        contentColor = accent
                    )
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isRunning) "Stop timer" else "Start timer",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    strokeCap = StrokeCap.Round,
                    color = accent,
                    trackColor = accent.copy(alpha = 0.14f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onAdd15)
                ) {
                    Text(
                        text = "+15m",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DonutChartCard(
    title: String,
    centerValue: String,
    slices: List<PieSlice>,
    bgColor: Color
) {
    val total = slices.sumOf { it.minutes.toDouble() }.toFloat()

    Surface(shape = RoundedCornerShape(22.dp), color = bgColor, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(modifier = Modifier.size(124.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 20.dp.toPx()
                        val pad = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        if (total <= 0f) {
                            drawArc(
                                color = Color.Gray.copy(alpha = 0.18f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokeW)
                            )
                        } else {
                            var start = -90f
                            slices.forEach { slice ->
                                val sweep = (slice.minutes / total) * 360f
                                drawArc(
                                    color = slice.color,
                                    startAngle = start,
                                    sweepAngle = sweep.coerceAtLeast(2f),
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                )
                                start += sweep
                            }
                        }
                    }
                    Text(
                        text = centerValue,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (slices.isEmpty()) {
                        Text(
                            text = "No time logged",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        slices.take(6).forEach { slice ->
                            val pct = if (total > 0f) (slice.minutes * 100f / total).roundToInt() else 0
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(slice.color)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${DateKeys.formatDurationMinutes(slice.minutes.toLong())} · $pct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCalendarCard(
    selectedDate: String,
    summaries: Map<String, com.healthtracker.data.repository.CalendarDaySummary>,
    onSelectDate: (String) -> Unit
) {
    val hc = HealthTheme.colors
    var monthOffset by remember { mutableIntStateOf(0) }

    val baseCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(monthOffset) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(baseCal.time)
    }
    val year = baseCal.get(Calendar.YEAR)
    val month = baseCal.get(Calendar.MONTH)
    val daysInMonth = baseCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = (baseCal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Mon=0 .. Sun=6
    val todayKey = DateKeys.today()
    val gridLine = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { monthOffset-- }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev month")
                }
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { monthOffset++ }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                    Text(
                        text = d,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val totalCells = firstDayOfWeek + daysInMonth
            val rows = (totalCells + 6) / 7
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - firstDayOfWeek + 1
                        if (dayNum in 1..daysInMonth) {
                            val key = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayNum)
                            val sum = summaries[key]
                            val dayTasks = sum?.tasks.orEmpty()
                            val isSelected = key == selectedDate
                            val isToday = key == todayKey

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                        color = if (isSelected) hc.sleep.accent else gridLine
                                    )
                                    .background(
                                        if (isSelected) hc.sleep.softContainer.copy(alpha = 0.6f)
                                        else Color.Transparent
                                    )
                                    .clickable { onSelectDate(key) }
                                    .padding(horizontal = 2.dp, vertical = 3.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Google Calendar-style day number pill
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (isToday) hc.sleep.accent else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dayNum",
                                        fontSize = 10.sp,
                                        fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isToday) com.healthtracker.ui.theme.onAccentColor(hc.sleep.accent) else MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                // In-app task event bars inside the cell
                                dayTasks.take(3).forEach { task ->
                                    val barColor = TaskPalette[task.colorIndex.mod(TaskPalette.size)]
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(barColor.copy(alpha = if (task.isDone) 0.35f else 0.90f))
                                            .padding(horizontal = 3.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = if (task.isImportant) "★ ${task.title}" else task.title,
                                            fontSize = 7.5.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            textDecoration = if (task.isDone) TextDecoration.LineThrough else null
                                        )
                                    }
                                }

                                if (dayTasks.size > 3) {
                                    Text(
                                        text = "+${dayTasks.size - 3}",
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .border(0.5.dp, gridLine)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleBarTrendCard(
    title: String,
    subtitle: String,
    labels: List<String>,
    values: List<Float>,
    barColor: Color,
    bgColor: Color,
    fgColor: Color,
    suffix: String,
    forcedMax: Float? = null
) {
    val peak = forcedMax ?: max((values.maxOrNull() ?: 0f) * 1.15f, 1f)
    val latest = values.lastOrNull() ?: 0f

    Surface(shape = RoundedCornerShape(22.dp), color = bgColor, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = fgColor)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = fgColor.copy(alpha = 0.7f))
                }
                Text(
                    text = "${latest.roundToInt()}$suffix",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = barColor
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(116.dp)) {
                val n = values.size.coerceAtLeast(1)
                val gap = if (n > 15) 3.dp.toPx() else 7.dp.toPx()
                val barW = ((size.width - gap * (n - 1)) / n).coerceAtLeast(4f)
                val corner = CornerRadius(barW / 2f, barW / 2f)
                values.forEachIndexed { i, v ->
                    val x = i * (barW + gap)
                    drawRoundRect(
                        color = fgColor.copy(alpha = 0.08f),
                        topLeft = Offset(x, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = corner
                    )
                    if (v > 0f) {
                        val h = size.height * (v / peak).coerceIn(0.05f, 1f)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barW, h),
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
                        Text(
                            text = if (i % step == 0 || i == labels.lastIndex) lbl else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = fgColor.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorSheet(
    initial: TaskEntity?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, Boolean, Int, Int) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "Work") }
    var effort by remember(initial) { mutableStateOf(initial?.effort ?: TaskEffort.MEDIUM) }
    var isImportant by remember(initial) { mutableStateOf(initial?.isImportant ?: false) }
    var target by remember(initial) { mutableStateOf((initial?.targetMinutes ?: 30).toString()) }
    var colorIndex by remember(initial) { mutableIntStateOf(initial?.colorIndex ?: 0) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = target,
                onValueChange = { target = it },
                label = { Text("Target (min)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    TaskEffort.LOW to "Low",
                    TaskEffort.MEDIUM to "Medium",
                    TaskEffort.HIGH to "High"
                ).forEach { (code, lbl) ->
                    FilterChip(
                        selected = effort == code,
                        onClick = {
                            focusManager.clearFocus()
                            effort = code
                        },
                        label = { Text(lbl) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            FilterChip(
                selected = isImportant,
                onClick = {
                    focusManager.clearFocus()
                    isImportant = !isImportant
                },
                label = { Text("Important") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (isImportant) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TaskCategories.ALL.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            focusManager.clearFocus()
                            category = cat
                        },
                        label = { Text(cat) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TaskPalette.forEachIndexed { idx, color ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(color)
                            .then(
                                if (colorIndex == idx) {
                                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                } else Modifier
                            )
                            .clickable {
                                focusManager.clearFocus()
                                colorIndex = idx
                            }
                    )
                }
            }
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onSave(initial?.id, title, category, effort, isImportant, target.toIntOrNull() ?: 30, colorIndex)
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (initial == null) "Add Task" else "Update")
            }
        }
    }
}

private fun formatStopwatch(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

private data class TimelineBlock(
    val log: TaskTimeLogEntity,
    val task: TaskEntity?,
    val startMin: Int,
    val endMin: Int,
    val lane: Int,
    val totalLanes: Int
)

/**
 * Google Calendar-style vertical hourly Day View showing where time was spent on a specific day.
 */
@Composable
private fun DayTimelineCard(
    selectedDate: String,
    tasks: List<TaskEntity>,
    logs: List<TaskTimeLogEntity>,
    nowMs: Long,
    onShiftDate: (Int) -> Unit,
    onEditTask: (TaskEntity) -> Unit
) {
    val hc = HealthTheme.colors
    val taskById = remember(tasks) { tasks.associateBy { it.id } }

    // Parse weekday + day number header like Google Calendar ("WED 11")
    val headerCal = remember(selectedDate) {
        val parts = selectedDate.split("-")
        Calendar.getInstance().apply {
            if (parts.size == 3) {
                set(parts[0].toIntOrNull() ?: 2026, (parts[1].toIntOrNull() ?: 1) - 1, parts[2].toIntOrNull() ?: 1)
            }
        }
    }
    val dowLabel = remember(selectedDate) {
        SimpleDateFormat("EEE", Locale.getDefault()).format(headerCal.time).uppercase(Locale.getDefault())
    }
    val dayNumLabel = remember(selectedDate) { headerCal.get(Calendar.DAY_OF_MONTH).toString() }
    val monthYearLabel = remember(selectedDate) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(headerCal.time)
    }

    val isToday = selectedDate == DateKeys.today()
    val nowMin = remember(nowMs, isToday) {
        if (!isToday) -1 else {
            val c = Calendar.getInstance().apply { timeInMillis = nowMs }
            c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        }
    }

    // Build clamped minute-of-day blocks with simple greedy lane assignment for overlaps
    val rawBlocks = remember(selectedDate, logs, taskById, nowMs) {
        val (dayStartMs, _) = DateKeys.dayWindowBounds(selectedDate)
        logs.mapNotNull { log ->
            val endMs = (log.endEpochMs ?: nowMs).coerceAtLeast(log.startEpochMs + 60_000L)
            val sMin = ((log.startEpochMs - dayStartMs) / 60_000L).toInt().coerceIn(0, 23 * 60 + 55)
            val eMin = ((endMs - dayStartMs) / 60_000L).toInt().coerceIn(sMin + 5, 24 * 60)
            Triple(log, sMin, eMin)
        }.sortedWith(compareBy({ it.second }, { -it.third }))
    }

    val timelineBlocks = remember(rawBlocks, taskById) {
        // Assign greedy lanes within overlapping clusters
        val result = mutableListOf<TimelineBlock>()
        val active = mutableListOf<Pair<Int, Int>>() // (endMin, lane)
        val temp = mutableListOf<Triple<Triple<TaskTimeLogEntity, Int, Int>, Int, Int>>() // (raw, lane, clusterIdx)
        var clusterIdx = -1
        var clusterMaxEnd = -1
        val clusterMaxLane = mutableMapOf<Int, Int>()

        rawBlocks.forEach { item ->
            val sMin = item.second
            val eMin = item.third
            active.removeAll { it.first <= sMin }
            if (active.isEmpty() && sMin >= clusterMaxEnd) {
                clusterIdx++
                clusterMaxEnd = eMin
            } else {
                clusterMaxEnd = max(clusterMaxEnd, eMin)
            }
            val used = active.map { it.second }.toSet()
            var lane = 0
            while (lane in used) lane++
            active.add(eMin to lane)
            clusterMaxLane[clusterIdx] = max(clusterMaxLane[clusterIdx] ?: 0, lane)
            temp.add(Triple(item, lane, clusterIdx))
        }
        temp.forEach { (item, lane, cIdx) ->
            val totalLanes = (clusterMaxLane[cIdx] ?: 0) + 1
            result.add(
                TimelineBlock(
                    log = item.first,
                    task = taskById[item.first.taskId],
                    startMin = item.second,
                    endMin = item.third,
                    lane = lane,
                    totalLanes = totalLanes
                )
            )
        }
        result
    }

    // Smart visible hour range (defaults to 7 AM–11 PM, expands automatically for early/late logs)
    val startHour = remember(timelineBlocks, nowMin) {
        val earliest = timelineBlocks.minOfOrNull { it.startMin / 60 }
        val nowH = if (nowMin >= 0) nowMin / 60 else 12
        listOfNotNull(7, earliest, if (isToday) nowH - 1 else null).minOrNull()?.coerceIn(0, 12) ?: 7
    }
    val endHour = remember(timelineBlocks, nowMin) {
        val latest = timelineBlocks.maxOfOrNull { (it.endMin + 59) / 60 }
        val nowH = if (nowMin >= 0) (nowMin / 60) + 2 else 22
        listOfNotNull(23, latest, if (isToday) nowH else null).maxOrNull()?.coerceIn(18, 24) ?: 23
    }
    val hourCount = (endHour - startHour).coerceAtLeast(1)
    val hourHeight = 58.dp
    val gutterWidth = 48.dp
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(top = 12.dp, bottom = 14.dp, start = 8.dp, end = 10.dp)) {
            // Day Header (WED / 11 style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onShiftDate(-1) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = dowLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isToday) hc.sleep.accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isToday) hc.sleep.accent else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dayNumLabel,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isToday) com.healthtracker.ui.theme.onAccentColor(hc.sleep.accent) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = monthYearLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (logs.isEmpty()) "No time logged yet" else "${logs.size} session${if (logs.size == 1) "" else "s"} logged",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onShiftDate(1) }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                }
            }

            // Hourly vertical timeline canvas + positioned event cards
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(hourHeight * hourCount)
            ) {
                val eventsWidth = maxWidth - gutterWidth

                // Hour rows + divider lines
                for (i in 0..hourCount) {
                    val hour = startHour + i
                    val topOffset = hourHeight * i
                    if (hour < 24) {
                        val hLabel = when {
                            hour == 0 -> "12 AM"
                            hour < 12 -> "$hour AM"
                            hour == 12 -> "12 PM"
                            else -> "${hour - 12} PM"
                        }
                        Text(
                            text = hLabel,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .width(gutterWidth - 8.dp)
                                .offset(y = (topOffset - 7.dp).coerceAtLeast(0.dp))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = gutterWidth, y = topOffset)
                            .width(eventsWidth)
                            .height(0.75.dp)
                            .background(gridLineColor)
                    )
                }

                // Vertical axis divider
                Box(
                    modifier = Modifier
                        .offset(x = gutterWidth)
                        .width(0.75.dp)
                        .fillMaxHeight()
                        .background(gridLineColor)
                )

                // Current-time red indicator line (when viewing today)
                if (nowMin >= startHour * 60 && nowMin <= endHour * 60) {
                    val nowTop = hourHeight * ((nowMin - startHour * 60) / 60f)
                    Box(
                        modifier = Modifier
                            .offset(x = gutterWidth - 4.dp, y = nowTop - 4.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = gutterWidth, y = nowTop)
                            .width(eventsWidth)
                            .height(1.5.dp)
                            .background(Color(0xFFEF4444))
                    )
                }

                // Positioned time-log event blocks
                timelineBlocks.forEach { block ->
                    val clampedStart = block.startMin.coerceAtLeast(startHour * 60)
                    val clampedEnd = block.endMin.coerceAtMost(endHour * 60)
                    if (clampedEnd <= clampedStart) return@forEach

                    val topDp = hourHeight * ((clampedStart - startHour * 60) / 60f)
                    val heightDp = (hourHeight * ((clampedEnd - clampedStart) / 60f)).coerceAtLeast(24.dp)
                    val laneWidth = (eventsWidth - 6.dp) / block.totalLanes
                    val leftDp = gutterWidth + 4.dp + (laneWidth * block.lane)

                    val task = block.task
                    val baseColor = TaskPalette[(task?.colorIndex ?: 0).mod(TaskPalette.size)]
                    val prefix = if (task?.isDone == true) "[DONE] " else ""
                    val title = "$prefix${task?.title ?: "Session"}"
                    val timeText = buildString {
                        append(DateKeys.formatTime(block.log.startEpochMs))
                        append(" – ")
                        append(if (block.log.isRunning) "LIVE" else DateKeys.formatTime(block.log.endEpochMs ?: nowMs))
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = baseColor.copy(alpha = if (task?.isDone == true) 0.72f else 0.90f),
                        modifier = Modifier
                            .offset(x = leftDp, y = topDp + 1.dp)
                            .width((laneWidth - 3.dp).coerceAtLeast(48.dp))
                            .height((heightDp - 2.dp).coerceAtLeast(22.dp))
                            .border(
                                width = 0.75.dp,
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                if (task != null) onEditTask(task)
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 7.dp, vertical = if (heightDp >= 38.dp) 4.dp else 2.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = title,
                                fontSize = if (heightDp >= 38.dp) 11.sp else 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = if (heightDp >= 64.dp) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (heightDp >= 36.dp) {
                                Text(
                                    text = timeText,
                                    fontSize = 9.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
