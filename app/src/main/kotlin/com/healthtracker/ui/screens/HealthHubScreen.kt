package com.healthtracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.healthtracker.data.model.ActivitySessionEntity
import com.healthtracker.data.model.FoodLogEntity
import com.healthtracker.data.model.MealEntity
import com.healthtracker.ui.HealthUiState

enum class HealthSection(val label: String) {
    FOOD("Food"),
    MEDS("Meds"),
    ACTIVE("Active"),
    BP("Vitals")
}

@Composable
fun HealthHubScreen(
    state: HealthUiState,
    section: HealthSection,
    onSelectSection: (HealthSection) -> Unit,
    onSaveMeal: (
        existingId: String?,
        name: String,
        calories: Int,
        protein: Float,
        carbs: Float,
        fat: Float,
        fiber: Float,
        sodiumMg: Int,
        logNow: Boolean
    ) -> Unit,
    onLogMeal: (MealEntity, Float) -> Unit,
    onDeleteMeal: (String) -> Unit,
    onDeleteFoodLog: (String) -> Unit,
    onUpdateFoodLogQuantity: (FoodLogEntity, Float) -> Unit,
    onSaveMed: (
        existingId: String?,
        name: String,
        dosage: String,
        scheduleLabel: String,
        stockCount: Int,
        dosesPerDay: Int
    ) -> Unit,
    onRefillMed: (String, Int) -> Unit,
    onToggleMed: (String, Int) -> Unit,
    onSelectMedDate: (String) -> Unit,
    onShiftMedDate: (Int) -> Unit,
    onDeleteMed: (String) -> Unit,
    onStartSleep: () -> Unit,
    onEndSleep: () -> Unit,
    onSyncActivity: () -> Unit,
    onSyncHealthConnect: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onDeleteSleep: (String) -> Unit,
    onSaveSleepSession: (existingId: String?, dateKey: String, startEpochMs: Long, endEpochMs: Long) -> Unit,
    onSaveManualActivity: (title: String, exerciseType: Int, startEpochMs: Long, endEpochMs: Long, caloriesKcal: Double) -> Unit,
    onUpdateActivitySession: (ActivitySessionEntity, String, Double, Long) -> Unit,
    onDeleteActivitySession: (String) -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenDigitalWellbeing: () -> Unit,
    onAddManualBp: (Int, Int, Int?) -> Unit,
    onDeleteBp: (String) -> Unit,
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
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HealthSection.entries.forEach { tab ->
                FilterChip(
                    selected = section == tab,
                    onClick = { onSelectSection(tab) },
                    label = { Text(tab.label) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (section) {
            HealthSection.FOOD -> FoodScreen(
                state = state,
                onSaveMeal = onSaveMeal,
                onLogMeal = onLogMeal,
                onDeleteMeal = onDeleteMeal,
                onDeleteFoodLog = onDeleteFoodLog,
                onUpdateFoodLogQuantity = onUpdateFoodLogQuantity
            )
            HealthSection.MEDS -> MedsScreen(
                state = state,
                onSaveMed = onSaveMed,
                onRefillMed = onRefillMed,
                onToggleMed = onToggleMed,
                onSelectMedDate = onSelectMedDate,
                onShiftMedDate = onShiftMedDate,
                onDeleteMed = onDeleteMed
            )
            HealthSection.ACTIVE -> SleepScreen(
                state = state,
                onStartSleep = onStartSleep,
                onEndSleep = onEndSleep,
                onSyncActivity = onSyncActivity,
                onSyncHealthConnect = onSyncHealthConnect,
                onRequestHealthConnect = onRequestHealthConnect,
                onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                onDeleteSleep = onDeleteSleep,
                onSaveSleepSession = onSaveSleepSession,
                onSaveManualActivity = onSaveManualActivity,
                onUpdateActivitySession = onUpdateActivitySession,
                onDeleteActivitySession = onDeleteActivitySession,
                onOpenUsageSettings = onOpenUsageSettings,
                onOpenDigitalWellbeing = onOpenDigitalWellbeing,
                onUpdateGoals = onUpdateGoals
            )
            HealthSection.BP -> BpScreen(
                state = state,
                onAddManualBp = onAddManualBp,
                onDeleteBp = onDeleteBp,
                onSyncHealthConnect = onSyncHealthConnect,
                onRequestBpPermission = onRequestHealthConnect
            )
        }
    }
}
