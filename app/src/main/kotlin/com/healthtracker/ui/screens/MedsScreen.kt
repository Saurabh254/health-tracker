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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healthtracker.data.DateKeys
import com.healthtracker.data.model.MedDoseLabels
import com.healthtracker.data.model.MedicationEntity
import com.healthtracker.ui.HealthUiState
import com.healthtracker.ui.theme.HealthTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MedsScreen(
    state: HealthUiState,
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
    onDeleteMed: (String) -> Unit
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingMed by remember { mutableStateOf<MedicationEntity?>(null) }
    val hc = HealthTheme.colors
    val todayKey = DateKeys.today()
    val yesterdayKey = DateKeys.shiftDays(todayKey, -1)
    val isToday = state.medDate == todayKey
    val isPastDate = !isToday
    val displayMeds = state.medicationsForMedDate

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                containerColor = hc.meds.accent,
                contentColor = com.healthtracker.ui.theme.onAccentColor(hc.meds.accent),
                modifier = Modifier.padding(bottom = 86.dp),
                onClick = {
                    editingMed = null
                    showEditor = true
                }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add medication")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 176.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Meds",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${state.medDateTaken} / ${state.medDateTotal}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isPastDate) hc.food.accent else hc.meds.accent
                        )
                    }

                    // Compact date switcher + 1-tap Yesterday recovery chip (never affects Home/Food)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = { onShiftMedDate(-1) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day", modifier = Modifier.size(20.dp))
                                }
                                Text(
                                    text = DateKeys.formatDisplayDate(state.medDate),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPastDate) hc.food.accent else MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = { onShiftMedDate(1) },
                                    enabled = !isToday,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day", modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        if (isToday && displayMeds.isNotEmpty()) {
                            val missed = state.yesterdayMissedMedsCount
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (missed > 0) hc.food.softContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectMedDate(yesterdayKey) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = if (missed > 0) hc.food.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (missed > 0) "Yesterday · $missed left" else "Yesterday",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (missed > 0) hc.food.accent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else if (isPastDate) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = hc.meds.softContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectMedDate(todayKey) }
                            ) {
                                Text(
                                    text = "Back to Today",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = hc.meds.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Safety banner when editing a past day so user never confuses it with today
                    if (isPastDate) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = hc.food.softContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Logging for ${DateKeys.formatDisplayDate(state.medDate)} · Updates stock, streaks & recap",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = hc.food.onSoftContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            if (displayMeds.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tap + to add a medication",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(displayMeds, key = { it.medication.id }) { status ->
                    val med = status.medication
                    val daysLeft = med.daysRemaining
                    val isCritical = daysLeft != null && daysLeft <= 3
                    val isLow = daysLeft != null && daysLeft in 4..7

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = when {
                            isCritical -> hc.dangerContainer
                            status.taken -> hc.meds.softContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .then(
                                if (status.totalDoses == 1) Modifier.clickable { onToggleMed(med.id, 0) }
                                else Modifier
                            )
                    ) {
                        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (status.taken) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (status.taken) hc.meds.accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = med.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val details = buildList {
                                        if (med.dosage.isNotBlank()) add(med.dosage)
                                        if (status.totalDoses > 1) add("${status.takenCount}/${status.totalDoses} doses")
                                        if (med.scheduleLabel.isNotBlank()) add(med.scheduleLabel)
                                        if (status.totalDoses == 1 && status.taken) {
                                            status.takenAtEpochMs?.let { ts ->
                                                val loggedSameDay = DateKeys.formatDateKey(ts) == state.medDate
                                                add(
                                                    if (loggedSameDay) DateKeys.formatTime(ts)
                                                    else "Logged ${DateKeys.formatDisplayDate(DateKeys.formatDateKey(ts))}"
                                                )
                                            }
                                        }
                                    }.joinToString(" · ")
                                    if (details.isNotBlank()) {
                                        Text(
                                            text = details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingMed = med
                                        showEditor = true
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteMed(med.id) },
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

                            // Per-dose toggle chips (Morning / Afternoon / Evening) for multi-dose meds
                            if (status.totalDoses > 1) {
                                Spacer(modifier = Modifier.height(6.dp))
                                val doseLabels = MedDoseLabels.labels(status.totalDoses)
                                FlowRow(
                                    modifier = Modifier.padding(start = 36.dp, end = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    doseLabels.forEachIndexed { idx, label ->
                                        val takenAt = status.takenDoses[idx]
                                        val isTaken = takenAt != null
                                        FilterChip(
                                            selected = isTaken,
                                            onClick = { onToggleMed(med.id, idx) },
                                            label = {
                                                val chipText = when {
                                                    takenAt == null -> label
                                                    DateKeys.formatDateKey(takenAt) == state.medDate ->
                                                        "$label · ${DateKeys.formatTime(takenAt)}"
                                                    else -> "$label · Logged"
                                                }
                                                Text(
                                                    text = chipText,
                                                    fontSize = 12.sp
                                                )
                                            },
                                            leadingIcon = if (isTaken) {
                                                { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                            } else null
                                        )
                                    }
                                }
                            }

                            // Stock count & days remaining bar
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 36.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val badgeBg = when {
                                    isCritical -> hc.danger.copy(alpha = 0.16f)
                                    isLow -> hc.food.softContainer
                                    else -> hc.meds.accent.copy(alpha = 0.14f)
                                }
                                val badgeFg = when {
                                    isCritical -> hc.danger
                                    isLow -> hc.food.accent
                                    else -> hc.meds.accent
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                                    Text(
                                        text = when {
                                            daysLeft == null -> "No stock set"
                                            isCritical -> "${med.stockCount} left · ${daysLeft}d · REORDER"
                                            else -> "${med.stockCount} left · ~${daysLeft}d"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                listOf(10, 15, 30).forEach { qty ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = hc.meds.accent.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onRefillMed(med.id, qty) }
                                    ) {
                                        Text(
                                            text = "+$qty",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = hc.meds.accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        MedEditorSheet(
            initial = editingMed,
            onDismiss = {
                showEditor = false
                editingMed = null
            },
            onSave = { id, name, dose, schedule, stock, perDay ->
                onSaveMed(id, name, dose, schedule, stock, perDay)
                showEditor = false
                editingMed = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MedEditorSheet(
    initial: MedicationEntity?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, Int, Int) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var dosage by remember(initial) { mutableStateOf(initial?.dosage ?: "") }
    var schedule by remember(initial) { mutableStateOf(initial?.scheduleLabel ?: "") }
    var stock by remember(initial) { mutableStateOf(initial?.stockCount?.takeIf { it > 0 }?.toString() ?: "") }
    var perDay by remember(initial) { mutableStateOf((initial?.dosesPerDay ?: 1).toString()) }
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
                text = if (initial == null) "Add Medication" else "Edit Medication",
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
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Dose") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Time") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = stock,
                    onValueChange = { stock = it },
                    label = { Text("Pills in hand") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = perDay,
                    onValueChange = { perDay = it },
                    label = { Text("Per day") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = {
                    onSave(
                        initial?.id,
                        name,
                        dosage,
                        schedule,
                        stock.toIntOrNull() ?: 0,
                        perDay.toIntOrNull()?.coerceAtLeast(1) ?: 1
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
