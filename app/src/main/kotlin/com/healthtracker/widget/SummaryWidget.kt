package com.healthtracker.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import com.healthtracker.HealthTrackerApplication
import com.healthtracker.MainActivity
import com.healthtracker.R
import com.healthtracker.data.DateKeys
import com.healthtracker.data.repository.DailySnapshot

class SummaryWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as HealthTrackerApplication
        val snapshot = app.repository.getDailySnapshot(DateKeys.today())

        provideContent {
            GlanceTheme {
                SummaryWidgetContent(context, snapshot)
            }
        }
    }
}

@Composable
private fun SummaryWidgetContent(context: Context, snapshot: DailySnapshot) {
    val openSummaryIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_SUMMARY)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }

    val waterProgress = if (snapshot.waterGoalMl > 0) {
        (snapshot.waterMl.toFloat() / snapshot.waterGoalMl).coerceIn(0f, 1f)
    } else 0f

    val calorieProgress = if (snapshot.calorieGoal > 0) {
        (snapshot.calories.toFloat() / snapshot.calorieGoal).coerceIn(0f, 1f)
    } else 0f

    // Soft dark slate palette
    val sleepBg = ColorProvider(day = Color(0xFF262B45), night = Color(0xFF262B45))
    val sleepFg = ColorProvider(day = Color(0xFFA5B4FC), night = Color(0xFFA5B4FC))
    val waterBg = ColorProvider(day = Color(0xFF1B3144), night = Color(0xFF1B3144))
    val waterFg = ColorProvider(day = Color(0xFF7DD3FC), night = Color(0xFF7DD3FC))
    val medsBg = if (snapshot.lowStockMedCount > 0) {
        ColorProvider(day = Color(0xFF3F2026), night = Color(0xFF3F2026))
    } else {
        ColorProvider(day = Color(0xFF183635), night = Color(0xFF183635))
    }
    val medsFg = if (snapshot.lowStockMedCount > 0) {
        ColorProvider(day = Color(0xFFFDA4AF), night = Color(0xFFFDA4AF))
    } else {
        ColorProvider(day = Color(0xFF5EEAD4), night = Color(0xFF5EEAD4))
    }
    val tasksBg = ColorProvider(day = Color(0xFF2F2442), night = Color(0xFF2F2442))
    val tasksFg = ColorProvider(day = Color(0xFFD8B4FE), night = Color(0xFFD8B4FE))

    val foodBg = if (snapshot.hasAnyOverLimit) {
        ColorProvider(day = Color(0xFF3F2026), night = Color(0xFF3F2026))
    } else {
        ColorProvider(day = Color(0xFF382D1E), night = Color(0xFF382D1E))
    }
    val foodFg = if (snapshot.hasAnyOverLimit) {
        ColorProvider(day = Color(0xFFFDA4AF), night = Color(0xFFFDA4AF))
    } else {
        ColorProvider(day = Color(0xFFFCD34D), night = Color(0xFFFCD34D))
    }
    val widgetSurface = ColorProvider(day = Color(0xFF1C222D), night = Color(0xFF1C222D))
    val textPrimary = ColorProvider(day = Color(0xFFF1F5F9), night = Color(0xFFF1F5F9))
    val textMuted = ColorProvider(day = Color(0xFF94A3B8), night = Color(0xFF94A3B8))
    val trackColor = ColorProvider(day = Color(0xFF334155), night = Color(0xFF334155))
    val tipBg = ColorProvider(day = Color(0xFF252D3B), night = Color(0xFF252D3B))

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(widgetSurface)
            .cornerRadius(24.dp)
            .clickable(actionStartActivity(openSummaryIntent))
            .padding(12.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Header: TODAY · Steps · Vitals · Status
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TODAY",
                    style = TextStyle(
                        color = ColorProvider(day = Color(0xFF5EEAD4), night = Color(0xFF5EEAD4)),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (snapshot.steps > 0L) {
                    Spacer(modifier = GlanceModifier.width(7.dp))
                    Text(
                        text = "${snapshot.steps} steps",
                        style = TextStyle(
                            color = ColorProvider(day = Color(0xFF6EE7B7), night = Color(0xFF6EE7B7)),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                if (snapshot.latestSystolic != null && snapshot.latestDiastolic != null) {
                    Spacer(modifier = GlanceModifier.width(7.dp))
                    val pulsePart = snapshot.latestPulseBpm?.let { " · ${it}bpm" } ?: ""
                    Text(
                        text = "Vitals ${snapshot.latestSystolic}/${snapshot.latestDiastolic}$pulsePart",
                        style = TextStyle(
                            color = ColorProvider(day = Color(0xFFFDA4AF), night = Color(0xFFFDA4AF)),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                if (snapshot.hasAnyOverLimit) {
                    Text(
                        text = "LIMIT",
                        style = TextStyle(
                            color = ColorProvider(day = Color(0xFFFCA5A5), night = Color(0xFFFCA5A5)),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                } else if (snapshot.isSleepActive) {
                    Text(
                        text = "SLEEP",
                        style = TextStyle(
                            color = sleepFg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(7.dp))

            // 4-tile compact row: Sleep · Water · Meds · Tasks
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                MetricTile(
                    iconRes = R.drawable.ic_widget_sleep,
                    label = "Sleep",
                    value = if (snapshot.sleepDurationMs > 0L) {
                        DateKeys.formatDurationMs(snapshot.sleepDurationMs)
                    } else "—",
                    bg = sleepBg,
                    fg = sleepFg,
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(5.dp))
                MetricTile(
                    iconRes = R.drawable.ic_widget_water,
                    label = "Water",
                    value = "${snapshot.waterMl}ml",
                    bg = waterBg,
                    fg = waterFg,
                    modifier = GlanceModifier.defaultWeight(),
                    progress = waterProgress
                )
                Spacer(modifier = GlanceModifier.width(5.dp))
                MetricTile(
                    iconRes = R.drawable.ic_widget_meds,
                    label = if (snapshot.lowStockMedCount > 0) "Low" else "Meds",
                    value = "${snapshot.medsTaken}/${snapshot.medsTotal}",
                    bg = medsBg,
                    fg = medsFg,
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(5.dp))
                MetricTile(
                    iconRes = R.drawable.ic_widget_summary,
                    label = "Tasks",
                    value = "${snapshot.tasksDone}/${snapshot.tasksTotal}",
                    bg = tasksBg,
                    fg = tasksFg,
                    modifier = GlanceModifier.defaultWeight()
                )
            }

            Spacer(modifier = GlanceModifier.height(7.dp))

            // Food intake + Fat + Sodium bar
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(foodBg)
                    .cornerRadius(14.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${snapshot.calories}",
                        style = TextStyle(color = foodFg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "/${snapshot.calorieGoal} kcal",
                        style = TextStyle(color = textMuted, fontSize = 10.sp)
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Text(
                        text = "F ${snapshot.fatG.toInt()}g · Na ${snapshot.sodiumMg}mg",
                        style = TextStyle(color = foodFg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
                LinearProgressIndicator(
                    progress = calorieProgress,
                    modifier = GlanceModifier.fillMaxWidth().height(4.dp),
                    color = foodFg,
                    backgroundColor = trackColor
                )
            }

            // Live Top Coach Remediation
            if (snapshot.topReminderTitle != null) {
                Spacer(modifier = GlanceModifier.height(6.dp))
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(tipBg)
                        .cornerRadius(12.dp)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "✦ ${snapshot.topReminderTitle}",
                        style = TextStyle(
                            color = textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    if (!snapshot.topReminderDetail.isNullOrBlank()) {
                        Text(
                            text = snapshot.topReminderDetail,
                            style = TextStyle(
                                color = textMuted,
                                fontSize = 9.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            // Yesterday mini-recap line
            if (!snapshot.yesterdaySummaryLine.isNullOrBlank()) {
                Spacer(modifier = GlanceModifier.height(5.dp))
                Text(
                    text = "Yesterday: ${snapshot.yesterdaySummaryLine}",
                    style = TextStyle(
                        color = textMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    iconRes: Int,
    label: String,
    value: String,
    bg: GlanceColorProvider,
    fg: GlanceColorProvider,
    modifier: GlanceModifier = GlanceModifier,
    progress: Float? = null
) {
    Column(
        modifier = modifier
            .background(bg)
            .cornerRadius(14.dp)
            .padding(horizontal = 7.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = label,
                modifier = GlanceModifier.size(11.dp),
                colorFilter = ColorFilter.tint(fg)
            )
            Spacer(modifier = GlanceModifier.width(3.dp))
            Text(
                text = label,
                style = TextStyle(color = fg, fontSize = 9.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = value,
            style = TextStyle(color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        if (progress != null) {
            Spacer(modifier = GlanceModifier.height(3.dp))
            LinearProgressIndicator(
                progress = progress,
                modifier = GlanceModifier.fillMaxWidth().height(3.dp),
                color = fg,
                backgroundColor = ColorProvider(day = Color(0xFF334155), night = Color(0xFF334155))
            )
        }
    }
}

class SummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SummaryWidget()
}
