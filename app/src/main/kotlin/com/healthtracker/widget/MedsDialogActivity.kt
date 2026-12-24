package com.healthtracker.widget

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.healthtracker.HealthTrackerApplication
import com.healthtracker.MainActivity
import com.healthtracker.data.DateKeys
import com.healthtracker.data.model.MedDoseLabels
import com.healthtracker.data.repository.MedicationStatus
import com.healthtracker.ui.theme.HealthTrackerTheme
import kotlinx.coroutines.launch

/**
 * Translucent floating dialog launched from QuickActionsWidget's Meds button.
 */
class MedsDialogActivity : ComponentActivity() {

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as HealthTrackerApplication).repository
        val today = DateKeys.today()

        setContent {
            HealthTrackerTheme {
                var items by remember { mutableStateOf<List<MedicationStatus>>(emptyList()) }
                var loaded by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()

                LaunchedEffect(Unit) {
                    items = repository.getMedicationStatuses(today)
                    loaded = true
                }

                Dialog(
                    onDismissRequest = { finish() },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 6.dp
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Meds",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { finish() }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                                }
                            }

                            if (loaded && items.isEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No medications added",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                TextButton(
                                    onClick = {
                                        startActivity(
                                            Intent(this@MedsDialogActivity, MainActivity::class.java).apply {
                                                putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_MEDS)
                                            }
                                        )
                                        finish()
                                    }
                                ) {
                                    Text("Manage meds")
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(items, key = { it.medication.id }) { status ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .then(
                                                    if (status.totalDoses == 1) {
                                                        Modifier.clickable {
                                                            scope.launch {
                                                                repository.toggleMedTaken(status.medication.id, today, 0)
                                                                items = repository.getMedicationStatuses(today)
                                                            }
                                                        }
                                                    } else Modifier
                                                )
                                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (status.taken) {
                                                        Icons.Rounded.CheckCircle
                                                    } else {
                                                        Icons.Rounded.RadioButtonUnchecked
                                                    },
                                                    contentDescription = null,
                                                    tint = if (status.taken) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = status.medication.name,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    val meta = buildList {
                                                        if (status.medication.dosage.isNotBlank()) add(status.medication.dosage)
                                                        if (status.totalDoses > 1) add("${status.takenCount}/${status.totalDoses} doses")
                                                        if (status.medication.scheduleLabel.isNotBlank()) add(status.medication.scheduleLabel)
                                                    }.joinToString(" · ")
                                                    if (meta.isNotBlank()) {
                                                        Text(
                                                            text = meta,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                if (status.taken) {
                                                    Text(
                                                        text = "Taken",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            if (status.totalDoses > 1) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                val doseLabels = MedDoseLabels.labels(status.totalDoses)
                                                FlowRow(
                                                    modifier = Modifier.padding(start = 36.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    doseLabels.forEachIndexed { idx, label ->
                                                        val isTaken = idx in status.takenDoses
                                                        FilterChip(
                                                            selected = isTaken,
                                                            onClick = {
                                                                scope.launch {
                                                                    repository.toggleMedTaken(status.medication.id, today, idx)
                                                                    items = repository.getMedicationStatuses(today)
                                                                }
                                                            },
                                                            label = { Text(label) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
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
}
