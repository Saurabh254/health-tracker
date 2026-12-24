package com.healthtracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.healthtracker.data.model.SettingsEntity
import com.healthtracker.ui.HealthUiState
import com.healthtracker.ui.theme.HealthTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: HealthUiState,
    onDismiss: () -> Unit,
    onThemeModeChange: (String) -> Unit,
    onOpenUsageSettings: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    onOpenDigitalWellbeing: () -> Unit,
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

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Appearance Toggle (Light / Dark / System)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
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

            // Permissions
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Connections",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SettingsPermissionRow("Usage access", state.hasUsageAccess, hc.activity.accent, onOpenUsageSettings)
                    SettingsPermissionRow("Health Connect", state.hasHealthConnectPermission, hc.activity.accent, onRequestHealthConnect)
                    SettingsPermissionRow("Blood pressure (Omron)", state.hasBpPermission, hc.bp.accent, onRequestHealthConnect)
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

            // Daily Limits & Goals
            Text(
                text = "Daily Limits & Goals",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Goals")
            }
        }
    }
}

@Composable
private fun SettingsPermissionRow(
    title: String,
    granted: Boolean,
    okColor: androidx.compose.ui.graphics.Color,
    onEnable: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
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
