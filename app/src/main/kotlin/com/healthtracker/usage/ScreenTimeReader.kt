package com.healthtracker.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import com.healthtracker.data.DateKeys
import com.healthtracker.sleep.SleepController

data class AppUsageEntry(
    val packageName: String,
    val label: String,
    val durationMs: Long
)

data class ScreenTimeSummary(
    val totalDurationMs: Long = 0L,
    val topApps: List<AppUsageEntry> = emptyList()
) {
    val totalMinutes: Long get() = totalDurationMs / 60_000L
}

/**
 * Reads daily screen time and per-app usage via UsageStatsManager (the same system data
 * Digital Wellbeing displays — Android does not expose a public Digital Wellbeing ContentProvider).
 */
object ScreenTimeReader {

    fun readForDate(context: Context, dateKey: String = DateKeys.today()): ScreenTimeSummary {
        if (!SleepController.hasUsageStatsPermission(context)) return ScreenTimeSummary()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return ScreenTimeSummary()

        val (startMs, endMs) = DateKeys.dayWindowBounds(dateKey)
        val queryEnd = minOf(endMs, System.currentTimeMillis())
        if (queryEnd <= startMs) return ScreenTimeSummary()

        val events = usm.queryEvents(startMs, queryEnd) ?: return ScreenTimeSummary()
        val event = UsageEvents.Event()
        val rawEvents = mutableListOf<Triple<String, Long, Int>>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val type = event.eventType
            if (type == UsageEvents.Event.ACTIVITY_RESUMED ||
                type == UsageEvents.Event.ACTIVITY_PAUSED ||
                type == UsageEvents.Event.ACTIVITY_STOPPED ||
                type == UsageEvents.Event.SCREEN_NON_INTERACTIVE
            ) {
                rawEvents.add(Triple(event.packageName ?: "", event.timeStamp, type))
            }
        }

        val durations = computePerAppDurations(rawEvents, queryEnd)
        val pm = context.packageManager
        val entries = durations.entries
            .filter { (pkg, ms) -> pkg.isNotBlank() && ms >= 30_000L && pkg != context.packageName }
            .sortedByDescending { it.value }
            .map { (pkg, ms) ->
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrElse { pkg.substringAfterLast('.') }
                AppUsageEntry(packageName = pkg, label = label, durationMs = ms)
            }

        val totalMs = durations.values.sum()
        return ScreenTimeSummary(
            totalDurationMs = totalMs,
            topApps = entries.take(6)
        )
    }

    /**
     * Pure aggregation helper for foreground durations from `(packageName, timestampMs, eventType)` events.
     */
    internal fun computePerAppDurations(
        events: List<Triple<String, Long, Int>>,
        windowEndMs: Long
    ): Map<String, Long> {
        val sorted = events.sortedBy { it.second }
        val result = mutableMapOf<String, Long>()
        var activePkg: String? = null
        var activeStart: Long = 0L

        for ((pkg, ts, type) in sorted) {
            when (type) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (activePkg != null && ts > activeStart) {
                        result[activePkg] = (result[activePkg] ?: 0L) + (ts - activeStart)
                    }
                    activePkg = pkg
                    activeStart = ts
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    if (activePkg == pkg && ts > activeStart) {
                        result[pkg] = (result[pkg] ?: 0L) + (ts - activeStart)
                        activePkg = null
                    }
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    if (activePkg != null && ts > activeStart) {
                        result[activePkg] = (result[activePkg] ?: 0L) + (ts - activeStart)
                        activePkg = null
                    }
                }
            }
        }
        if (activePkg != null && windowEndMs > activeStart) {
            result[activePkg] = (result[activePkg] ?: 0L) + (windowEndMs - activeStart)
        }
        return result
    }

    fun openDigitalWellbeing(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.wellbeing")
            ?: Intent("android.settings.DIGITAL_WELLBEING_SETTINGS")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
