package com.healthtracker.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateKeys {
    private val dateFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    private val timeFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("HH:mm", Locale.getDefault())
    }

    private val shortDateFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    }

    fun today(): String = formatDateKey(System.currentTimeMillis())

    fun formatDateKey(epochMs: Long): String = dateFormat.get()!!.format(Date(epochMs))

    fun shiftDays(dateKey: String, deltaDays: Int): String {
        val parsed = dateFormat.get()!!.parse(dateKey) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = parsed
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return dateFormat.get()!!.format(cal.time)
    }

    fun dayWindowBounds(dateKey: String): Pair<Long, Long> {
        val parsed = dateFormat.get()!!.parse(dateKey) ?: Date()
        val start = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = (start.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return start.timeInMillis to end.timeInMillis
    }

    fun formatDisplayDate(dateKey: String): String {
        val todayKey = today()
        return when (dateKey) {
            todayKey -> "Today"
            shiftDays(todayKey, -1) -> "Yesterday"
            shiftDays(todayKey, 1) -> "Tomorrow"
            else -> {
                val parsed = dateFormat.get()!!.parse(dateKey) ?: return dateKey
                shortDateFormat.get()!!.format(parsed)
            }
        }
    }

    fun formatTime(epochMs: Long): String = timeFormat.get()!!.format(Date(epochMs))

    fun formatDurationMinutes(totalMinutes: Long): String {
        val clamped = totalMinutes.coerceAtLeast(0L)
        val hours = clamped / 60
        val minutes = clamped % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatDurationMs(durationMs: Long): String {
        return formatDurationMinutes(durationMs / 60_000L)
    }
}
