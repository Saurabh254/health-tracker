package com.healthtracker.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.healthtracker.data.model.BodyMetrics
import com.healthtracker.data.model.SettingsEntity
import com.healthtracker.ui.HealthUiState
import com.healthtracker.ui.theme.HealthTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: HealthUiState,
    onThemeModeChange: (String) -> Unit,
    onOpenUsageSettings: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    onRequestNotifications: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onPickAiModel: () -> Unit,
    onGenerateAi: () -> Unit,
    onExportBackup: () -> Unit,
    onOpenDigitalWellbeing: () -> Unit,
    onSaveBodyProfile: (
        heightCm: Float,
        weightKg: Float,
        proteinMode: String,
        proteinGPerKg: Float,
        useAdjustedWeight: Boolean,
        proteinIsCap: Boolean,
        applyEstimatedProteinGoal: Int?
    ) -> Unit,
    onSaveGoals: (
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
    val hc = HealthTheme.colors
    var water by remember(state.settings) { mutableStateOf(state.settings.waterGoalMl.toString()) }
    var sleep by remember(state.settings) { mutableStateOf(state.settings.sleepGoalMinutes.toString()) }
    var kcal by remember(state.settings) { mutableStateOf(state.settings.calorieGoal.toString()) }
    var protein by remember(state.settings) { mutableStateOf(state.settings.proteinGoalG.toString()) }
    var carbs by remember(state.settings) { mutableStateOf(state.settings.carbsGoalG.toString()) }
    var fat by remember(state.settings) { mutableStateOf(state.settings.fatGoalG.toString()) }
    var sodium by remember(state.settings) { mutableStateOf(state.settings.sodiumGoalMg.toString()) }
    var screen by remember(state.settings) { mutableStateOf(state.settings.screenTimeLimitMinutes.toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Appearance Toggle
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(SettingsEntity.THEME_LIGHT, "Light", Icons.Rounded.LightMode),
                            Triple(SettingsEntity.THEME_DARK, "Dark", Icons.Rounded.DarkMode),
                            Triple(SettingsEntity.THEME_SYSTEM, "System", Icons.Rounded.BrightnessAuto)
                        ).forEach { (mode, label, icon) ->
                            FilterChip(
                                selected = state.settings.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(label) },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Connections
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
                    Text(
                        text = "Connections",
                        style = MaterialTheme.typography.titleMedium
                    )
                    SettingsTabPermRow("Usage access", state.hasUsageAccess, hc.activity.accent, onOpenUsageSettings)
                    SettingsTabPermRow("Health Connect", state.hasHealthConnectPermission, hc.activity.accent, onRequestHealthConnect)
                    SettingsTabPermRow("Vitals (Omron BP & Pulse)", state.hasBpPermission, hc.bp.accent, onRequestHealthConnect)
                    SettingsTabPermRow("Notifications", state.hasNotificationPermission, hc.sleep.accent, onRequestNotifications)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Smart reminders (2h)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = state.settings.notificationsEnabled,
                            onCheckedChange = onToggleNotifications
                        )
                    }
                    FilledTonalButton(
                        onClick = onSendTestReminder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send test reminder now")
                    }
                    FilledTonalButton(
                        onClick = onExportBackup,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Export backup (JSON)")
                    }
                    if (state.hasUsageAccess) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Digital Wellbeing", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            FilledTonalButton(
                                onClick = onOpenDigitalWellbeing,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Open")
                            }
                        }
                    }
                }
            }
        }

        // AI Coach (Free-tier Gemini API OR optional local .task model)
        item {
            var geminiKeyInput by remember { mutableStateOf("") }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("AI Coach", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(
                            text = when {
                                state.hasGeminiKey -> "Gemini ${state.aiStatus.name.lowercase()}"
                                state.aiModelName != null -> "Local ${state.aiStatus.name.lowercase()}"
                                else -> "Rules fallback"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedTextField(
                        value = geminiKeyInput,
                        onValueChange = { geminiKeyInput = it },
                        label = { Text(if (state.hasGeminiKey) "Gemini key saved (paste to replace)" else "Gemini API key (free tier)") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onSaveGeminiKey(geminiKeyInput)
                                geminiKeyInput = ""
                            },
                            enabled = geminiKeyInput.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Key")
                        }
                        if (state.hasGeminiKey) {
                            FilledTonalButton(
                                onClick = {
                                    geminiKeyInput = ""
                                    onSaveGeminiKey("")
                                }
                            ) {
                                Text("Clear")
                            }
                        }
                        FilledTonalButton(
                            onClick = onGenerateAi,
                            enabled = state.hasGeminiKey || state.aiModelName != null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Refresh AI")
                        }
                    }
                    Text(
                        text = state.aiModelName?.let { "Local model: $it" }
                            ?: "Optional offline mode: import a Gemma .task model (loads only in foreground).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(onClick = onPickAiModel, modifier = Modifier.fillMaxWidth()) {
                        Text("Import offline .task model")
                    }
                }
            }
        }

        // Body, BMI & Flexible Protein Target
        item {
            var heightInput by remember(state.settings.heightCm) {
                mutableStateOf(if (state.settings.heightCm > 0f) state.settings.heightCm.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() } else "")
            }
            var weightInput by remember(state.settings.weightKg) {
                mutableStateOf(if (state.settings.weightKg > 0f) state.settings.weightKg.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() } else "")
            }
            var proteinMode by remember(state.settings.proteinMode) { mutableStateOf(state.settings.proteinMode) }
            var gPerKgInput by remember(state.settings.proteinGPerKg) {
                mutableStateOf(String.format(Locale.US, "%.2f", state.settings.proteinGPerKg).trimEnd('0').trimEnd('.'))
            }
            var useAdjusted by remember(state.settings.useAdjustedWeight) { mutableStateOf(state.settings.useAdjustedWeight) }
            var isCap by remember(state.settings.proteinIsCap) { mutableStateOf(state.settings.proteinIsCap) }

            val hVal = heightInput.toFloatOrNull() ?: 0f
            val wVal = weightInput.toFloatOrNull() ?: 0f
            val factorVal = gPerKgInput.toFloatOrNull() ?: state.settings.proteinGPerKg
            val bmi = BodyMetrics.bmi(hVal, wVal)
            val refKg = BodyMetrics.referenceWeightKg(hVal, wVal, useAdjusted)
            val estGrams = BodyMetrics.estimateProteinGrams(hVal, wVal, proteinMode, factorVal, useAdjusted)

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Body & BMI (Protein)",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (bmi != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "BMI ${String.format(Locale.US, "%.1f", bmi)} · ${BodyMetrics.bmiCategory(bmi)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = heightInput,
                            onValueChange = { heightInput = it },
                            label = { Text("Height (cm)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it },
                            label = { Text("Weight (kg)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Protein target mode",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            SettingsEntity.PROTEIN_MODE_MANUAL to "Manual",
                            SettingsEntity.PROTEIN_MODE_LOW_CAP to "Low-protein cap",
                            SettingsEntity.PROTEIN_MODE_HIGH to "High-protein",
                            SettingsEntity.PROTEIN_MODE_STANDARD to "Standard",
                            SettingsEntity.PROTEIN_MODE_CUSTOM to "Custom g/kg"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = proteinMode == mode,
                                onClick = {
                                    proteinMode = mode
                                    when (mode) {
                                        SettingsEntity.PROTEIN_MODE_LOW_CAP -> {
                                            if (factorVal > 0.85f || factorVal < 0.5f) gPerKgInput = "0.7"
                                            isCap = true
                                        }
                                        SettingsEntity.PROTEIN_MODE_HIGH -> {
                                            if (factorVal < 0.9f || factorVal > 1.4f) gPerKgInput = "1.1"
                                            isCap = false
                                        }
                                        SettingsEntity.PROTEIN_MODE_STANDARD -> {
                                            gPerKgInput = "0.8"
                                        }
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    if (proteinMode != SettingsEntity.PROTEIN_MODE_MANUAL) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (proteinMode != SettingsEntity.PROTEIN_MODE_STANDARD) {
                                OutlinedTextField(
                                    value = gPerKgInput,
                                    onValueChange = { gPerKgInput = it },
                                    label = {
                                        Text(
                                            when (proteinMode) {
                                                SettingsEntity.PROTEIN_MODE_LOW_CAP -> "g/kg (0.6–0.8)"
                                                SettingsEntity.PROTEIN_MODE_HIGH -> "g/kg (1.0–1.2)"
                                                else -> "g/kg"
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            FilterChip(
                                selected = useAdjusted,
                                onClick = { useAdjusted = true },
                                label = { Text("Adj wt") }
                            )
                            FilterChip(
                                selected = !useAdjusted,
                                onClick = { useAdjusted = false },
                                label = { Text("Actual wt") }
                            )
                        }
                        if (estGrams != null && refKg != null) {
                            val wtLabel = if (useAdjusted && bmi != null && (bmi >= 25f || bmi < 18.5f)) "adj" else "actual"
                            Text(
                                text = "Ref ${String.format(Locale.US, "%.1f", refKg)} kg ($wtLabel) → ~${estGrams}g protein/day",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "Enter height & weight above to calculate an estimate.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Treat protein as upper limit", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Warns when over target instead of asking for more",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = isCap, onCheckedChange = { isCap = it })
                    }

                    Text(
                        text = "Estimates only — individual protein needs vary. Follow your healthcare provider's target.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = {
                                onSaveBodyProfile(hVal, wVal, proteinMode, factorVal, useAdjusted, isCap, null)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save")
                        }
                        if (proteinMode != SettingsEntity.PROTEIN_MODE_MANUAL && estGrams != null) {
                            Button(
                                onClick = {
                                    protein = estGrams.toString()
                                    onSaveBodyProfile(hVal, wVal, proteinMode, factorVal, useAdjusted, isCap, estGrams)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Apply ~${estGrams}g")
                            }
                        }
                    }
                }
            }
        }

        // Daily Limits & Goals
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Daily Limits & Goals",
                        style = MaterialTheme.typography.titleMedium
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
                            label = { Text("Calories") },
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
                            onSaveGoals(
                                water.toIntOrNull() ?: state.settings.waterGoalMl,
                                sleep.toIntOrNull() ?: state.settings.sleepGoalMinutes,
                                kcal.toIntOrNull() ?: state.settings.calorieGoal,
                                protein.toIntOrNull() ?: state.settings.proteinGoalG,
                                carbs.toIntOrNull() ?: state.settings.carbsGoalG,
                                fat.toIntOrNull() ?: state.settings.fatGoalG,
                                sodium.toIntOrNull() ?: state.settings.sodiumGoalMg,
                                screen.toIntOrNull() ?: state.settings.screenTimeLimitMinutes
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Goals")
                    }
                }
            }
        }

        // About Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Health Tracker v0.26.0",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Local-first SQLite · Zero AccessibilityService",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                )
            }
        }
    }
}

@Composable
private fun SettingsTabPermRow(
    title: String,
    granted: Boolean,
    okColor: androidx.compose.ui.graphics.Color,
    onEnable: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        if (granted) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Connected", tint = okColor, modifier = Modifier.size(20.dp))
        } else {
            Spacer(modifier = Modifier.width(6.dp))
            FilledTonalButton(
                onClick = onEnable,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("Enable")
            }
        }
    }
}
