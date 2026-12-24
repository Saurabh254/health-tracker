package com.healthtracker.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdater {
    suspend fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        runCatching { SummaryWidget().updateAll(appContext) }
        runCatching { QuickActionsWidget().updateAll(appContext) }
    }
}
