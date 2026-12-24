package com.healthtracker.widget

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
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
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.healthtracker.HealthTrackerApplication
import com.healthtracker.MainActivity
import com.healthtracker.R
import com.healthtracker.data.DateKeys
import com.healthtracker.sleep.SleepController

class QuickActionsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as HealthTrackerApplication
        val snapshot = app.repository.getDailySnapshot(DateKeys.today())

        provideContent {
            GlanceTheme {
                QuickActionsContent(
                    context = context,
                    isSleepActive = snapshot.isSleepActive,
                    waterMl = snapshot.waterMl
                )
            }
        }
    }
}

@Composable
private fun QuickActionsContent(
    context: Context,
    isSleepActive: Boolean,
    waterMl: Int
) {
    val medsIntent = Intent(context, MedsDialogActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
    val dockIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_OPEN_DOCK, true)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }

    // Soft dark slate palette
    val sleepBg = if (isSleepActive) {
        ColorProvider(day = Color(0xFF4F46E5), night = Color(0xFF4F46E5))
    } else {
        ColorProvider(day = Color(0xFF262B45), night = Color(0xFF262B45))
    }
    val sleepFg = if (isSleepActive) {
        ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFFFFFFFF))
    } else {
        ColorProvider(day = Color(0xFFA5B4FC), night = Color(0xFFA5B4FC))
    }

    val waterBg = ColorProvider(day = Color(0xFF1B3144), night = Color(0xFF1B3144))
    val waterFg = ColorProvider(day = Color(0xFF7DD3FC), night = Color(0xFF7DD3FC))

    val medsBg = ColorProvider(day = Color(0xFF183635), night = Color(0xFF183635))
    val medsFg = ColorProvider(day = Color(0xFF5EEAD4), night = Color(0xFF5EEAD4))

    val summaryBg = ColorProvider(day = Color(0xFF3A212B), night = Color(0xFF3A212B))
    val summaryFg = ColorProvider(day = Color(0xFFFDA4AF), night = Color(0xFFFDA4AF))

    // Note: Using fillMaxHeight() + defaultWeight() (NOT fillMaxSize()) so all 4 buttons
    // share the Row width evenly instead of button 1 pushing buttons 2-4 off-screen.
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(day = Color(0xFF1C222D), night = Color(0xFF1C222D)))
            .cornerRadius(24.dp)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WidgetActionButton(
            iconRes = R.drawable.ic_widget_sleep,
            label = if (isSleepActive) "Active" else "Sleep",
            bg = sleepBg,
            fg = sleepFg,
            onClick = actionRunCallback<StartSleepAction>(),
            modifier = GlanceModifier.defaultWeight().fillMaxHeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        WidgetActionButton(
            iconRes = R.drawable.ic_widget_water,
            label = "+100ml",
            subLabel = "$waterMl",
            bg = waterBg,
            fg = waterFg,
            onClick = actionRunCallback<AddWaterAction>(),
            modifier = GlanceModifier.defaultWeight().fillMaxHeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        WidgetActionButton(
            iconRes = R.drawable.ic_widget_meds,
            label = "Meds",
            bg = medsBg,
            fg = medsFg,
            onClick = actionStartActivity(medsIntent),
            modifier = GlanceModifier.defaultWeight().fillMaxHeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        WidgetActionButton(
            iconRes = R.drawable.ic_widget_dock,
            label = "Dock",
            bg = summaryBg,
            fg = summaryFg,
            onClick = actionStartActivity(dockIntent),
            modifier = GlanceModifier.defaultWeight().fillMaxHeight()
        )
    }
}

@Composable
private fun WidgetActionButton(
    iconRes: Int,
    label: String,
    bg: GlanceColorProvider,
    fg: GlanceColorProvider,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier,
    subLabel: String? = null
) {
    Column(
        modifier = modifier
            .background(bg)
            .cornerRadius(16.dp)
            .clickable(onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = label,
            modifier = GlanceModifier.size(20.dp),
            colorFilter = ColorFilter.tint(fg)
        )
        Spacer(modifier = GlanceModifier.height(3.dp))
        Text(
            text = label,
            style = TextStyle(
                color = fg,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        if (subLabel != null) {
            Text(
                text = subLabel,
                style = TextStyle(
                    color = fg,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

class StartSleepAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as HealthTrackerApplication
        SleepController.startSleepMode(app.repository)
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(
                context,
                "Sleep mode started — lock screen when ready",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}

class AddWaterAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as HealthTrackerApplication
        app.repository.addWater(100)
        val total = app.repository.getDailySnapshot().waterMl
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, "+100 ml ($total ml)", Toast.LENGTH_SHORT).show()
        }
    }
}

class QuickActionsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickActionsWidget()
}
