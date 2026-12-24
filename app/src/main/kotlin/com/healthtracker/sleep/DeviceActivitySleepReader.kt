package com.healthtracker.sleep

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.healthtracker.data.DateKeys
import java.util.Calendar

data class DetectedSleep(
    val dateKey: String,
    val startEpochMs: Long,
    val endEpochMs: Long
) {
    val durationMs: Long get() = (endEpochMs - startEpochMs).coerceAtLeast(0L)
}

/**
 * Infers overnight sleep from screen-off / screen-on device activity events via UsageStatsManager.
 * Pure gap calculation is extracted to [findLongestOvernightGap] for unit testing.
 */
object DeviceActivitySleepReader {

    private const val MIN_SLEEP_DURATION_MS = 2 * 60 * 60 * 1000L // 2 hours

    fun readSleepForDate(context: Context, dateKey: String = DateKeys.today()): DetectedSleep? {
        if (!SleepController.hasUsageStatsPermission(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return null

        val (dayStart, dayEnd) = DateKeys.dayWindowBounds(dateKey)
        val windowStart = Calendar.getInstance().apply {
            timeInMillis = dayStart
            add(Calendar.HOUR_OF_DAY, -5) // 19:00 previous evening
        }.timeInMillis
        val windowEnd = minOf(
            System.currentTimeMillis(),
            Calendar.getInstance().apply {
                timeInMillis = dayStart
                add(Calendar.HOUR_OF_DAY, 14) // 14:00 today
            }.timeInMillis
        )
        if (windowEnd <= windowStart || windowStart >= dayEnd) return null

        val events = usm.queryEvents(windowStart, windowEnd) ?: return null
        val event = UsageEvents.Event()
        val transitions = mutableListOf<Pair<Long, Boolean>>() // (timestamp, isScreenOff)

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    transitions.add(event.timeStamp to true)
                }
                UsageEvents.Event.SCREEN_INTERACTIVE,
                UsageEvents.Event.KEYGUARD_HIDDEN -> {
                    transitions.add(event.timeStamp to false)
                }
            }
        }

        val gap = findLongestOvernightGap(transitions, MIN_SLEEP_DURATION_MS) ?: return null
        return DetectedSleep(
            dateKey = dateKey,
            startEpochMs = gap.first,
            endEpochMs = gap.second
        )
    }

    /**
     * Finds the exact first unlock / screen-on timestamp after [sleepStartMs] + [minAfterMs]
     * using UsageStatsManager (works without any AccessibilityService).
     */
    fun findFirstUnlockAfter(
        context: Context,
        sleepStartMs: Long,
        minAfterMs: Long = 15_000L
    ): Long? {
        if (!SleepController.hasUsageStatsPermission(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return null
        val now = System.currentTimeMillis()
        val start = sleepStartMs + minAfterMs
        if (now <= start) return null
        val events = usm.queryEvents(start, now) ?: return null
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN) {
                return event.timeStamp
            }
        }
        return null
    }

    /**
     * Given chronological `(timestampMs, isScreenOff)` transitions, returns the longest
     * contiguous screen-off interval whose duration is at least [minDurationMs].
     */
    internal fun findLongestOvernightGap(
        transitions: List<Pair<Long, Boolean>>,
        minDurationMs: Long = MIN_SLEEP_DURATION_MS
    ): Pair<Long, Long>? {
        val sorted = transitions.sortedBy { it.first }
        var offStart: Long? = null
        var bestGap: Pair<Long, Long>? = null
        var bestDuration = 0L

        for ((ts, isOff) in sorted) {
            if (isOff) {
                if (offStart == null) offStart = ts
            } else {
                if (offStart != null) {
                    val dur = ts - offStart
                    if (dur >= minDurationMs && dur > bestDuration) {
                        bestDuration = dur
                        bestGap = offStart to ts
                    }
                    offStart = null
                }
            }
        }
        return bestGap
    }
}
