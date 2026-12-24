package com.healthtracker.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthtracker.MainActivity
import com.healthtracker.coach.ReminderTarget
import com.healthtracker.data.DateKeys
import com.healthtracker.ui.screens.DockModeScreen
import com.healthtracker.ui.screens.HealthHubScreen
import com.healthtracker.ui.screens.HealthSection
import com.healthtracker.ui.screens.ProductivityScreen
import com.healthtracker.ui.screens.SettingsScreen
import com.healthtracker.ui.screens.SummaryScreen
import com.healthtracker.ui.screens.TrendsScreen
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

private enum class HomeRange(val label: String, val days: Int?) {
    TODAY("Today", null),
    WEEK("7d", 7),
    MONTH("30d", 30)
}

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private const val ROUTE_HOME = "home"
private const val ROUTE_HEALTH = "health"
private const val ROUTE_TASKS = "tasks"
private const val ROUTE_SETTINGS = "settings"

private val Tabs = listOf(
    NavTab(ROUTE_HOME, "Home", Icons.Rounded.Dashboard),
    NavTab(ROUTE_HEALTH, "Health", Icons.Rounded.Favorite),
    NavTab(ROUTE_TASKS, "Tasks", Icons.Rounded.TaskAlt),
    NavTab(ROUTE_SETTINGS, "Settings", Icons.Rounded.Settings)
)

@Composable
fun HealthTrackerApp(
    viewModel: HealthViewModel,
    selectedTab: String,
    openDockInitially: Boolean = false,
    onConsumeDockRequest: () -> Unit = {},
    onSelectTab: (String) -> Unit,
    onPickAiModel: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    onRequestNotifications: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = rememberHazeState()

    var homeRange by remember { mutableStateOf(HomeRange.TODAY) } // Today stats by default
    var healthSection by remember { mutableStateOf(HealthSection.FOOD) }
    var showDockMode by remember { mutableStateOf(false) }

    LaunchedEffect(openDockInitially) {
        if (openDockInitially) {
            showDockMode = true
            onConsumeDockRequest()
        }
    }

    val activeTopTab = when (selectedTab) {
        MainActivity.TAB_FOOD -> ROUTE_HEALTH
        MainActivity.TAB_MEDS -> ROUTE_HEALTH
        MainActivity.TAB_SLEEP -> ROUTE_HEALTH
        MainActivity.TAB_TASKS, ROUTE_TASKS -> ROUTE_TASKS
        MainActivity.TAB_TRENDS -> ROUTE_HOME
        ROUTE_HEALTH -> ROUTE_HEALTH
        ROUTE_SETTINGS -> ROUTE_SETTINGS
        else -> ROUTE_HOME
    }

    LaunchedEffect(selectedTab) {
        when (selectedTab) {
            MainActivity.TAB_FOOD -> healthSection = HealthSection.FOOD
            MainActivity.TAB_MEDS -> healthSection = HealthSection.MEDS
            MainActivity.TAB_SLEEP -> healthSection = HealthSection.ACTIVE
            MainActivity.TAB_TRENDS -> homeRange = HomeRange.WEEK
        }
    }

    val navigateReminder: (ReminderTarget) -> Unit = { target ->
        when (target) {
            ReminderTarget.FOOD -> {
                healthSection = HealthSection.FOOD
                onSelectTab(ROUTE_HEALTH)
            }
            ReminderTarget.MEDS -> {
                healthSection = HealthSection.MEDS
                onSelectTab(ROUTE_HEALTH)
            }
            ReminderTarget.ACTIVE -> {
                healthSection = HealthSection.ACTIVE
                onSelectTab(ROUTE_HEALTH)
            }
            ReminderTarget.TASKS -> onSelectTab(ROUTE_TASKS)
            ReminderTarget.HOME -> {
                homeRange = HomeRange.TODAY
                viewModel.selectDate(DateKeys.today())
                onSelectTab(MainActivity.TAB_SUMMARY)
            }
        }
    }

    // Back closes Dock Mode first, then walks back to Home (Today stats), then exits.
    BackHandler(enabled = showDockMode || activeTopTab != ROUTE_HOME || state.focusedTrendMetric != null || homeRange != HomeRange.TODAY) {
        when {
            showDockMode -> showDockMode = false
            activeTopTab == ROUTE_HOME && state.focusedTrendMetric != null -> viewModel.focusTrendMetric(null)
            activeTopTab == ROUTE_HOME && homeRange != HomeRange.TODAY -> homeRange = HomeRange.TODAY
            else -> {
                viewModel.focusTrendMetric(null)
                viewModel.selectDate(DateKeys.today())
                homeRange = HomeRange.TODAY
                onSelectTab(MainActivity.TAB_SUMMARY)
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .statusBarsPadding()
        ) {
            when (activeTopTab) {
                ROUTE_HEALTH -> HealthHubScreen(
                    state = state,
                    section = healthSection,
                    onSelectSection = { healthSection = it },
                    onSaveMeal = viewModel::saveMeal,
                    onLogMeal = viewModel::logMeal,
                    onDeleteMeal = viewModel::deleteMeal,
                    onDeleteFoodLog = viewModel::deleteFoodLog,
                    onUpdateFoodLogQuantity = viewModel::updateFoodLogQuantity,
                    onSaveMed = viewModel::saveMedication,
                    onRefillMed = viewModel::refillMedication,
                    onToggleMed = viewModel::toggleMedForMedDate,
                    onSelectMedDate = viewModel::selectMedDate,
                    onShiftMedDate = viewModel::shiftMedDate,
                    onDeleteMed = viewModel::deleteMedication,
                    onStartSleep = viewModel::startSleepMode,
                    onEndSleep = viewModel::endSleepMode,
                    onSyncActivity = viewModel::syncActivitySleep,
                    onSyncHealthConnect = viewModel::syncHealthConnect,
                    onRequestHealthConnect = onRequestHealthConnect,
                    onOpenHealthConnectSettings = viewModel::openHealthConnectSettings,
                    onDeleteSleep = viewModel::deleteSleep,
                    onSaveSleepSession = viewModel::saveSleepSession,
                    onSaveManualActivity = viewModel::saveManualActivity,
                    onUpdateActivitySession = viewModel::updateActivitySession,
                    onDeleteActivitySession = viewModel::deleteActivitySession,
                    onOpenUsageSettings = viewModel::openUsageAccessSettings,
                    onOpenDigitalWellbeing = viewModel::openDigitalWellbeing,
                    onAddManualBp = viewModel::addManualBloodPressure,
                    onDeleteBp = viewModel::deleteBloodPressure,
                    onUpdateGoals = viewModel::updateGoals
                )

                ROUTE_TASKS -> ProductivityScreen(
                    state = state,
                    onSelectDate = viewModel::selectTaskDate,
                    onShiftDate = viewModel::shiftTaskDate,
                    onSaveTask = viewModel::saveTask,
                    onToggleTaskDone = viewModel::toggleTaskDone,
                    onDeleteTask = viewModel::deleteTask,
                    onToggleTimer = viewModel::toggleTaskTimer,
                    onAddManualTime = viewModel::addManualTaskTime,
                    onDeleteTimeLog = viewModel::deleteTaskTimeLog,
                    onCarryOverTasks = viewModel::carryOverYesterdayTasks,
                    onSelectTrendsRange = viewModel::selectProductivityRange
                )

                ROUTE_SETTINGS -> SettingsScreen(
                    state = state,
                    onThemeModeChange = viewModel::updateThemeMode,
                    onOpenUsageSettings = viewModel::openUsageAccessSettings,
                    onRequestHealthConnect = onRequestHealthConnect,
                    onRequestNotifications = onRequestNotifications,
                    onToggleNotifications = viewModel::setNotificationsEnabled,
                    onSendTestReminder = viewModel::sendTestReminder,
                    onSaveGeminiKey = viewModel::saveGeminiApiKey,
                    onPickAiModel = onPickAiModel,
                    onGenerateAi = viewModel::generateAiCoaching,
                    onExportBackup = viewModel::exportBackup,
                    onOpenDigitalWellbeing = viewModel::openDigitalWellbeing,
                    onSaveBodyProfile = viewModel::updateBodyProfile,
                    onSaveGoals = viewModel::updateGoals
                )

                else -> Column(modifier = Modifier.fillMaxSize()) {
                    // Top header with right-aligned Today | 7d | 30d toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hello! Saurabh",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        if (state.hasHealthConnectPermission) {
                            IconButton(
                                onClick = viewModel::syncHealthConnect,
                                enabled = !state.isSyncingHealthConnect,
                                modifier = Modifier.size(34.dp)
                            ) {
                                if (state.isSyncingHealthConnect) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Sync,
                                        contentDescription = "Sync Health Connect",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.size(4.dp))
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            HomeRange.entries.forEach { range ->
                                val selected = homeRange == range
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            homeRange = range
                                            viewModel.focusTrendMetric(null)
                                            if (range == HomeRange.TODAY) {
                                                viewModel.selectDate(DateKeys.today())
                                            }
                                            range.days?.let { viewModel.selectTrendsRange(it) }
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = range.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (state.selectedDate != DateKeys.today() && homeRange == HomeRange.TODAY && state.focusedTrendMetric == null) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .clickable { viewModel.selectDate(DateKeys.today()) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Showing ${DateKeys.formatDisplayDate(state.selectedDate)} · Tap for Today",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    if (homeRange == HomeRange.TODAY && state.focusedTrendMetric == null) {
                        SummaryScreen(
                            state = state,
                            onShiftDate = viewModel::shiftDate,
                            onStartSleep = viewModel::startSleepMode,
                            onEndSleep = viewModel::endSleepMode,
                            onAddManualBp = viewModel::addManualBloodPressure,
                            onAddWater = viewModel::addWater,
                            onUndoWater = viewModel::undoLastWater,
                            onDeleteWater = viewModel::deleteWater,
                            onToggleMed = viewModel::toggleMed,
                            onOpenTrend = { metric ->
                                viewModel.focusTrendMetric(metric)
                            },
                            onReminderClick = navigateReminder,
                            onRefreshAi = viewModel::generateAiCoaching,
                            onRequestBpPermission = onRequestHealthConnect,
                            onOpenSettings = { onSelectTab(ROUTE_SETTINGS) },
                            showHeader = false
                        )
                    } else {
                        TrendsScreen(
                            state = state,
                            onSelectRange = { days ->
                                viewModel.selectTrendsRange(days)
                                homeRange = if (days == 30) HomeRange.MONTH else HomeRange.WEEK
                            },
                            onClearFocus = { viewModel.focusTrendMetric(null) },
                            onDeleteBp = viewModel::deleteBloodPressure,
                            onDeleteSleep = viewModel::deleteSleep,
                            onDeleteActivitySession = viewModel::deleteActivitySession,
                            onDeleteWater = viewModel::deleteWater,
                            onDeleteFoodLog = viewModel::deleteFoodLog,
                            onToggleMed = viewModel::toggleMed,
                            onOpenHealthSection = { sec ->
                                viewModel.focusTrendMetric(null)
                                healthSection = sec
                                onSelectTab(ROUTE_HEALTH)
                            },
                            onReminderClick = navigateReminder,
                            onRefreshAi = viewModel::generateAiCoaching,
                            showRangeRow = false
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
        )

        GlassBottomBar(
            tabs = Tabs,
            selectedRoute = activeTopTab,
            onSelect = { route ->
                when (route) {
                    ROUTE_HOME -> {
                        viewModel.focusTrendMetric(null)
                        viewModel.selectDate(DateKeys.today())
                        onSelectTab(MainActivity.TAB_SUMMARY)
                    }
                    ROUTE_HEALTH -> onSelectTab(ROUTE_HEALTH)
                    ROUTE_TASKS -> onSelectTab(ROUTE_TASKS)
                    ROUTE_SETTINGS -> onSelectTab(ROUTE_SETTINGS)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            hazeModifier = Modifier.hazeEffect(
                state = hazeState,
                style = remember {
                    HazeStyle(
                        backgroundColor = Color.Transparent,
                        tint = HazeTint(Color.Transparent),
                        blurRadius = 24.dp,
                        noiseFactor = 0.04f
                    )
                }
            )
        )

        if (showDockMode) {
            DockModeScreen(
                state = state,
                onStartSleep = viewModel::startSleepMode,
                onExit = { showDockMode = false }
            )
        }
    }
    }
}

@Composable
private fun GlassBottomBar(
    tabs: List<NavTab>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    hazeModifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(30.dp)

    val glassFill = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                Color(0xFF1F2A3A).copy(alpha = 0.58f),
                Color(0xFF0F1722).copy(alpha = 0.44f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.68f),
                Color(0xFFF1F5F9).copy(alpha = 0.50f)
            )
        }
    )

    val glassBorder = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.14f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.90f),
                Color.White.copy(alpha = 0.35f),
                Color.White.copy(alpha = 0.65f)
            )
        }
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 20.dp else 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.5f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.18f)
            )
            .clip(shape)
            .then(hazeModifier)
            .background(glassFill)
            .border(width = 1.dp, brush = glassBorder, shape = shape)
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = selectedRoute == tab.route
                val pillColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.28f else 0.16f)
                    } else {
                        Color.Transparent
                    },
                    label = "pillColor"
                )
                val tintColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.72f else 0.64f)
                    },
                    label = "tintColor"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(tab.route) }
                        )
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tintColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = tintColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
