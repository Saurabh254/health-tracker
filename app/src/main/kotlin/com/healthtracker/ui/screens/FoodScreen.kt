package com.healthtracker.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.healthtracker.data.DateKeys
import com.healthtracker.data.model.FoodLogEntity
import com.healthtracker.data.model.MealEntity
import com.healthtracker.ui.HealthUiState
import com.healthtracker.ui.theme.HealthTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FoodScreen(
    state: HealthUiState,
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
    onUpdateFoodLogQuantity: (FoodLogEntity, Float) -> Unit = { _, _ -> }
) {
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingMeal by remember { mutableStateOf<MealEntity?>(null) }
    var quickLogMeal by remember { mutableStateOf<MealEntity?>(null) }
    var editingFoodLog by remember { mutableStateOf<FoodLogEntity?>(null) }
    var query by remember { mutableStateOf("") }

    val filteredCatalog = remember(state.meals, query) {
        if (query.isBlank()) {
            emptyList()
        } else {
            state.meals.filter { it.name.contains(query.trim(), ignoreCase = true) }
        }
    }
    val recentMeals = remember(state.foodLogs, state.meals) {
        val mealById = state.meals.associateBy { it.id }
        state.foodLogs.mapNotNull { it.mealId?.let(mealById::get) }
            .distinctBy { it.id }
            .take(5)
    }

    val foodAlerts = state.limitAlerts.filter { it.metric != "Screen" }
    val hc = HealthTheme.colors

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                containerColor = hc.food.accent,
                contentColor = com.healthtracker.ui.theme.onAccentColor(hc.food.accent),
                modifier = Modifier.padding(bottom = 86.dp),
                onClick = {
                    editingMeal = null
                    showEditorSheet = true
                }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add preset")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 176.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Food",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            if (foodAlerts.isNotEmpty()) {
                item {
                    LimitAlertsBanner(alerts = foodAlerts)
                }
            }

            // Macro & Sodium Summary Strip
            item {
                val kcalOver = state.settings.calorieGoal > 0 && state.totalCalories > state.settings.calorieGoal
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (kcalOver) hc.dangerContainer else hc.food.softContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${state.totalCalories}",
                                style = MaterialTheme.typography.displaySmall,
                                color = if (kcalOver) hc.danger else hc.food.onSoftContainer
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "/ ${state.settings.calorieGoal} kcal",
                                style = MaterialTheme.typography.bodyMedium,
                                color = (if (kcalOver) hc.danger else hc.food.onSoftContainer).copy(alpha = 0.72f),
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = "Fiber ${state.totalFiberG.toInt()}g",
                                style = MaterialTheme.typography.labelLarge,
                                color = (if (kcalOver) hc.danger else hc.food.onSoftContainer).copy(alpha = 0.75f)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MacroBar(
                                label = if (state.settings.proteinIsCap) "Protein (cap)" else "Protein",
                                value = state.totalProteinG,
                                goal = state.settings.proteinGoalG,
                                unit = "g",
                                warnOnOver = state.settings.proteinIsCap,
                                barColor = hc.protein,
                                modifier = Modifier.weight(1f)
                            )
                            MacroBar("Carbs", state.totalCarbsG, state.settings.carbsGoalG, "g", Modifier.weight(1f), barColor = hc.carbs)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MacroBar(
                                label = "Fat",
                                value = state.totalFatG,
                                goal = state.settings.fatGoalG,
                                unit = "g",
                                warnOnOver = true,
                                barColor = hc.fat,
                                modifier = Modifier.weight(1f)
                            )
                            MacroBar(
                                label = "Sodium",
                                value = state.totalSodiumMg.toFloat(),
                                goal = state.settings.sodiumGoalMg,
                                unit = "mg",
                                warnOnOver = true,
                                barColor = hc.sodium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val kcalLeft = state.settings.calorieGoal - state.totalCalories
                        val naLeft = state.settings.sodiumGoalMg - state.totalSodiumMg
                        val fatLeft = (state.settings.fatGoalG - state.totalFatG).roundToInt()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = buildString {
                                append("Remaining: ")
                                append(if (kcalLeft >= 0) "$kcalLeft kcal" else "${-kcalLeft} kcal over")
                                append(" · ")
                                append(if (naLeft >= 0) "${naLeft}mg Na" else "${-naLeft}mg Na over")
                                append(" · ")
                                append(if (fatLeft >= 0) "${fatLeft}g fat" else "${-fatLeft}g fat over")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (kcalLeft < 0 || naLeft < 0 || fatLeft < 0) hc.danger else hc.food.onSoftContainer.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            // Food Catalog Header + Search
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Food Catalog",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${state.meals.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state.meals.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search food (e.g. roti, dal, maggi)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (query.isBlank()) {
                if (recentMeals.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Recent today",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                recentMeals.forEach { meal ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { quickLogMeal = meal },
                                        label = { Text("+ ${meal.name}") }
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (state.meals.isEmpty()) "Tap + to add your first food preset" else "Type to search your ${state.meals.size} food presets — catalog stays hidden until you search",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else if (filteredCatalog.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No matches for \"$query\" — tap + to create it",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredCatalog, key = { it.id }) { meal ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { quickLogMeal = meal }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val fit = evaluateFoodFit(
                                    calories = meal.calories,
                                    proteinG = meal.proteinG,
                                    fatG = meal.fatG,
                                    sodiumMg = meal.sodiumMg,
                                    multiplier = 1f,
                                    state = state
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = meal.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = fit.bgColor
                                    ) {
                                        Text(
                                            text = fit.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = fit.fgColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${meal.calories} kcal · P ${meal.proteinG.toInt()}g · C ${meal.carbsG.toInt()}g · F ${meal.fatG.toInt()}g · Na ${meal.sodiumMg}mg",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { quickLogMeal = meal },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Log")
                            }
                            IconButton(
                                onClick = {
                                    editingMeal = meal
                                    showEditorSheet = true
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit preset",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteMeal(meal.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete preset",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Selected Day Intake Log
            if (state.foodLogs.isNotEmpty()) {
                item {
                    Text(
                        text = DateKeys.formatDisplayDate(state.selectedDate),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(state.foodLogs, key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { editingFoodLog = log }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = log.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = DateKeys.formatTime(log.loggedAtEpochMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${log.calories} kcal · P ${log.proteinG.toInt()}g · C ${log.carbsG.toInt()}g · F ${log.fatG.toInt()}g · Na ${log.sodiumMg}mg",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteFoodLog(log.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete log",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        MealEditorSheet(
            initial = editingMeal,
            onDismiss = {
                showEditorSheet = false
                editingMeal = null
            },
            onSave = { id, name, kcal, p, c, f, fiber, sodium, logNow ->
                onSaveMeal(id, name, kcal, p, c, f, fiber, sodium, logNow)
                showEditorSheet = false
                editingMeal = null
            }
        )
    }

    quickLogMeal?.let { meal ->
        QuickLogSheet(
            title = meal.name,
            baseCalories = meal.calories,
            baseProteinG = meal.proteinG,
            baseCarbsG = meal.carbsG,
            baseFatG = meal.fatG,
            baseSodiumMg = meal.sodiumMg,
            state = state,
            subtractExistingLog = null,
            confirmLabel = "Log",
            onDismiss = { quickLogMeal = null },
            onConfirm = { multiplier ->
                onLogMeal(meal, multiplier)
                quickLogMeal = null
            }
        )
    }

    editingFoodLog?.let { log ->
        val baseMeal = log.mealId?.let { id -> state.meals.find { it.id == id } }
        val inferredQty = remember(log.id, baseMeal?.id) {
            when {
                baseMeal != null && baseMeal.calories > 0 ->
                    ((log.calories.toFloat() / baseMeal.calories.toFloat()) * 4f).roundToInt() / 4f
                baseMeal != null && baseMeal.carbsG > 0f ->
                    ((log.carbsG / baseMeal.carbsG) * 4f).roundToInt() / 4f
                else -> 1f
            }.coerceIn(0.25f, 20f)
        }
        QuickLogSheet(
            title = baseMeal?.name ?: log.name,
            baseCalories = baseMeal?.calories ?: log.calories,
            baseProteinG = baseMeal?.proteinG ?: log.proteinG,
            baseCarbsG = baseMeal?.carbsG ?: log.carbsG,
            baseFatG = baseMeal?.fatG ?: log.fatG,
            baseSodiumMg = baseMeal?.sodiumMg ?: log.sodiumMg,
            state = state,
            subtractExistingLog = log,
            initialMultiplier = inferredQty,
            confirmLabel = "Update quantity",
            onDismiss = { editingFoodLog = null },
            onConfirm = { multiplier ->
                onUpdateFoodLogQuantity(log, multiplier)
                editingFoodLog = null
            }
        )
    }
}

private data class FoodFitVerdict(
    val badge: String,
    val title: String,
    val detail: String,
    val bgColor: androidx.compose.ui.graphics.Color,
    val fgColor: androidx.compose.ui.graphics.Color
)

@Composable
private fun evaluateFoodFit(
    calories: Int,
    proteinG: Float,
    fatG: Float,
    sodiumMg: Int,
    multiplier: Float,
    state: HealthUiState,
    subtractExistingLog: FoodLogEntity? = null
): FoodFitVerdict {
    val hc = HealthTheme.colors
    val s = state.settings
    val curKcal = (state.totalCalories - (subtractExistingLog?.calories ?: 0)).coerceAtLeast(0)
    val curPro = (state.totalProteinG - (subtractExistingLog?.proteinG ?: 0f)).coerceAtLeast(0f)
    val curFat = (state.totalFatG - (subtractExistingLog?.fatG ?: 0f)).coerceAtLeast(0f)
    val curNa = (state.totalSodiumMg - (subtractExistingLog?.sodiumMg ?: 0)).coerceAtLeast(0)

    val newKcal = curKcal + (calories * multiplier).roundToInt()
    val newPro = curPro + (proteinG * multiplier)
    val newFat = curFat + (fatG * multiplier)
    val newNa = curNa + (sodiumMg * multiplier).roundToInt()

    val overReasons = mutableListOf<String>()
    val nearReasons = mutableListOf<String>()

    if (s.sodiumGoalMg > 0) {
        when {
            newNa > s.sodiumGoalMg -> overReasons.add("Sodium +${newNa - s.sodiumGoalMg}mg")
            newNa >= s.sodiumGoalMg * 0.85f -> nearReasons.add("Sodium (${newNa}/${s.sodiumGoalMg}mg)")
        }
    }
    if (s.proteinIsCap && s.proteinGoalG > 0) {
        when {
            newPro > s.proteinGoalG -> overReasons.add("Protein cap +${(newPro - s.proteinGoalG).roundToInt()}g")
            newPro >= s.proteinGoalG * 0.85f -> nearReasons.add("Protein (${newPro.roundToInt()}/${s.proteinGoalG}g)")
        }
    }
    if (s.fatGoalG > 0) {
        when {
            newFat > s.fatGoalG -> overReasons.add("Fat +${(newFat - s.fatGoalG).roundToInt()}g")
            newFat >= s.fatGoalG * 0.85f -> nearReasons.add("Fat (${newFat.roundToInt()}/${s.fatGoalG}g)")
        }
    }
    if (s.calorieGoal > 0) {
        when {
            newKcal > s.calorieGoal -> overReasons.add("Calories +${newKcal - s.calorieGoal} kcal")
            newKcal >= s.calorieGoal * 0.90f -> nearReasons.add("Calories ($newKcal/${s.calorieGoal})")
        }
    }

    val halfFits = multiplier > 0.5f &&
        (s.sodiumGoalMg <= 0 || curNa + (sodiumMg * 0.5f) <= s.sodiumGoalMg) &&
        (!s.proteinIsCap || s.proteinGoalG <= 0 || curPro + (proteinG * 0.5f) <= s.proteinGoalG) &&
        (s.fatGoalG <= 0 || curFat + (fatG * 0.5f) <= s.fatGoalG)

    return when {
        overReasons.size >= 2 || (s.sodiumGoalMg > 0 && newNa > s.sodiumGoalMg + 250) || (s.proteinIsCap && s.proteinGoalG > 0 && newPro > s.proteinGoalG + 5f) -> FoodFitVerdict(
            badge = "Skip",
            title = "✕ Better to skip today",
            detail = overReasons.joinToString(" · ") + if (halfFits) " — or try a smaller ½× portion" else "",
            bgColor = hc.dangerContainer,
            fgColor = hc.danger
        )
        overReasons.isNotEmpty() || nearReasons.isNotEmpty() -> FoodFitVerdict(
            badge = "Caution",
            title = "⚠ Have a small portion",
            detail = (overReasons + nearReasons).joinToString(" · ") + if (halfFits && overReasons.isNotEmpty()) " — ½× stays within limits" else "",
            bgColor = hc.food.softContainer,
            fgColor = hc.food.onSoftContainer
        )
        else -> FoodFitVerdict(
            badge = "OK",
            title = "✓ Good to have",
            detail = "Fits today's remaining limits (${(s.sodiumGoalMg - newNa).coerceAtLeast(0)}mg Na left" +
                if (s.proteinIsCap && s.proteinGoalG > 0) ", ${(s.proteinGoalG - newPro).coerceAtLeast(0f).roundToInt()}g protein left)" else ")",
            bgColor = hc.activity.softContainer,
            fgColor = hc.activity.onSoftContainer
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuickLogSheet(
    title: String,
    baseCalories: Int,
    baseProteinG: Float,
    baseCarbsG: Float,
    baseFatG: Float,
    baseSodiumMg: Int,
    state: HealthUiState,
    subtractExistingLog: FoodLogEntity?,
    initialMultiplier: Float = 1f,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (Float) -> Unit
) {
    var multiplier by remember(initialMultiplier) { mutableFloatStateOf(initialMultiplier) }
    var customInput by remember(initialMultiplier) { mutableStateOf(trimZero(initialMultiplier)) }
    val options = listOf(0.5f, 1f, 1.5f, 2f, 3f, 4f)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fit = evaluateFoodFit(
        calories = baseCalories,
        proteinG = baseProteinG,
        fatG = baseFatG,
        sodiumMg = baseSodiumMg,
        multiplier = multiplier,
        state = state,
        subtractExistingLog = subtractExistingLog
    )

    fun setQty(value: Float) {
        val clamped = value.coerceIn(0.25f, 20f)
        multiplier = clamped
        customInput = trimZero(clamped)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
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
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            // Instant "Can I have this?" verdict card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = fit.bgColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = fit.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = fit.fgColor
                    )
                    Text(
                        text = fit.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = fit.fgColor.copy(alpha = 0.88f)
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { factor ->
                    val label = if (factor == 0.5f) "½×" else if (factor % 1f == 0f) "${factor.toInt()}×" else "${factor}×"
                    FilterChip(
                        selected = multiplier == factor,
                        onClick = { setQty(factor) },
                        label = { Text(label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalIconButton(onClick = { setQty(multiplier - 0.5f) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                }
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { txt ->
                        customInput = txt
                        txt.toFloatOrNull()?.takeIf { it > 0f }?.let { multiplier = it.coerceIn(0.1f, 20f) }
                    },
                    label = { Text("Quantity (e.g. 0.5, 4)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalIconButton(onClick = { setQty(multiplier + 0.5f) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                }
            }
            Text(
                text = "${(baseCalories * multiplier).roundToInt()} kcal · " +
                    "P ${(baseProteinG * multiplier).roundToInt()}g · " +
                    "C ${(baseCarbsG * multiplier).roundToInt()}g · " +
                    "F ${(baseFatG * multiplier).roundToInt()}g · " +
                    "Na ${(baseSodiumMg * multiplier).roundToInt()}mg",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { onConfirm(multiplier) },
                enabled = multiplier > 0f,
                modifier = Modifier.fillMaxWidth()
            ) {
                val qtyText = if (multiplier % 1f == 0f) "${multiplier.toInt()}×" else "${trimZero(multiplier)}×"
                Text("$confirmLabel ($qtyText)")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MealEditorSheet(
    initial: MealEntity?,
    onDismiss: () -> Unit,
    onSave: (String?, String, Int, Float, Float, Float, Float, Int, Boolean) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var calories by remember(initial) { mutableStateOf(initial?.calories?.toString() ?: "") }
    var protein by remember(initial) { mutableStateOf(initial?.proteinG?.let { trimZero(it) } ?: "") }
    var carbs by remember(initial) { mutableStateOf(initial?.carbsG?.let { trimZero(it) } ?: "") }
    var fat by remember(initial) { mutableStateOf(initial?.fatG?.let { trimZero(it) } ?: "") }
    var fiber by remember(initial) { mutableStateOf(initial?.fiberG?.let { trimZero(it) } ?: "") }
    var sodium by remember(initial) { mutableStateOf(initial?.sodiumMg?.toString() ?: "") }
    var logNow by remember(initial) { mutableStateOf(initial == null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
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
                text = if (initial == null) "New Preset" else "Edit Preset",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = calories,
                    onValueChange = { calories = it },
                    label = { Text("kcal") },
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = carbs,
                    onValueChange = { carbs = it },
                    label = { Text("Carbs (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fat,
                    onValueChange = { fat = it },
                    label = { Text("Fat (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = fiber,
                onValueChange = { fiber = it },
                label = { Text("Fiber (g)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            if (initial == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Log now",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = logNow, onCheckedChange = { logNow = it })
                }
            }

            Button(
                onClick = {
                    onSave(
                        initial?.id,
                        name,
                        calories.toIntOrNull() ?: 0,
                        protein.toFloatOrNull() ?: 0f,
                        carbs.toFloatOrNull() ?: 0f,
                        fat.toFloatOrNull() ?: 0f,
                        fiber.toFloatOrNull() ?: 0f,
                        sodium.toIntOrNull() ?: 0,
                        logNow
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (initial == null) "Save" else "Update")
            }
        }
    }
}

private fun trimZero(value: Float): String {
    return if (value % 1f == 0f) value.toInt().toString() else value.toString()
}
