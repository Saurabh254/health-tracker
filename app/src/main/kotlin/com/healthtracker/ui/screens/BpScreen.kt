package com.healthtracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.healthtracker.data.DateKeys
import com.healthtracker.data.repository.BpClassifier
import com.healthtracker.health.HealthConnectManager
import com.healthtracker.ui.HealthUiState
import com.healthtracker.ui.theme.HealthTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BpScreen(
    state: HealthUiState,
    onAddManualBp: (Int, Int, Int?) -> Unit,
    onDeleteBp: (String) -> Unit,
    onSyncHealthConnect: () -> Unit,
    onRequestBpPermission: () -> Unit
) {
    val hc = HealthTheme.colors
    var showAddSheet by remember { mutableStateOf(false) }
    val latest = state.latestBloodPressure

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                containerColor = hc.bp.accent,
                contentColor = com.healthtracker.ui.theme.onAccentColor(hc.bp.accent),
                modifier = Modifier.padding(bottom = 86.dp),
                onClick = { showAddSheet = true }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Log Vitals")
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vitals",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = if (state.hasBpPermission) onSyncHealthConnect else onRequestBpPermission,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (state.hasBpPermission) "Sync" else "Allow Vitals")
                    }
                }
            }

            // Latest BP Hero Tile
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = hc.bp.softContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = hc.bp.accent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Latest", style = MaterialTheme.typography.titleMedium, color = hc.bp.onSoftContainer, modifier = Modifier.weight(1f))
                            if (latest != null) {
                                BpBadge(BpClassifier.classify(latest.systolicMmHg, latest.diastolicMmHg))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (latest != null) {
                                    "${latest.systolicMmHg.roundToInt()} / ${latest.diastolicMmHg.roundToInt()} mmHg"
                                } else "—",
                                style = MaterialTheme.typography.displaySmall,
                                color = hc.bp.onSoftContainer
                            )
                            val pulse = latest?.pulseBpm
                            if (pulse != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = hc.bp.accent.copy(alpha = 0.14f),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                ) {
                                    Text(
                                        text = "Pulse $pulse bpm",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = hc.bp.accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        if (latest != null) {
                            Text(
                                text = "Last measured ${DateKeys.formatDisplayDate(latest.dateKey)} at ${DateKeys.formatTime(latest.recordedAtEpochMs)} · ${HealthConnectManager.sourceLabel(latest.sourcePackage)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = hc.bp.onSoftContainer.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }

            // 7d Vitals Summary Strip (zero extra queries — computed from recentBloodPressure)
            val sevenDaysAgo = DateKeys.shiftDays(DateKeys.today(), -6)
            val last7 = state.recentBloodPressure.filter { it.dateKey >= sevenDaysAgo }
            if (last7.isNotEmpty()) {
                item {
                    val avgSys = last7.map { it.systolicMmHg }.average().roundToInt()
                    val avgDia = last7.map { it.diastolicMmHg }.average().roundToInt()
                    val pulses = last7.mapNotNull { it.pulseBpm }
                    val avgPulse = if (pulses.isNotEmpty()) pulses.average().roundToInt() else null
                    val minSys = last7.minOf { it.systolicMmHg.roundToInt() }
                    val maxSys = last7.maxOf { it.systolicMmHg.roundToInt() }
                    val todayCount = last7.count { it.dateKey == DateKeys.today() }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text("7d avg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$avgSys/$avgDia", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text("Range (sys)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$minSys–$maxSys", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(if (avgPulse != null) "Avg pulse" else "Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (avgPulse != null) "$avgPulse bpm" else "$todayCount logs",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Full BP Log History
            if (state.recentBloodPressure.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (state.hasBpPermission) "No vitals synced yet" else "Tap Allow Vitals to sync from Omron via Health Connect",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.recentBloodPressure, key = { it.id }) { reading ->
                    val cat = BpClassifier.classify(reading.systolicMmHg, reading.diastolicMmHg)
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
                                        append("${reading.systolicMmHg.roundToInt()} / ${reading.diastolicMmHg.roundToInt()} mmHg")
                                        reading.pulseBpm?.let { append("  ·  $it bpm") }
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = hc.bp.onSoftContainer
                                )
                                Text(
                                    text = "${DateKeys.formatDisplayDate(reading.dateKey)} · ${DateKeys.formatTime(reading.recordedAtEpochMs)} · ${HealthConnectManager.sourceLabel(reading.sourcePackage)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = hc.bp.onSoftContainer.copy(alpha = 0.72f)
                                )
                            }
                            BpBadge(cat)
                            IconButton(onClick = { onDeleteBp(reading.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = hc.bp.onSoftContainer.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        var sys by remember { mutableStateOf("") }
        var dia by remember { mutableStateOf("") }
        var pulse by remember { mutableStateOf("") }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }, sheetState = sheetState) {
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
                        showAddSheet = false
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
