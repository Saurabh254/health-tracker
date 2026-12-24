package com.healthtracker.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.healthtracker.MainActivity
import com.healthtracker.R
import com.healthtracker.coach.CoachReminder
import com.healthtracker.coach.ReminderTarget

object NotificationHelper {
    private const val CHANNEL_ID = "health_coach_reminders"
    private const val CHANNEL_NAME = "Daily Coach Reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Smart reminders from your health and task trends"
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showReminder(context: Context, reminder: CoachReminder, notificationId: Int = 4001) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val tabExtra = when (reminder.target) {
            ReminderTarget.FOOD -> MainActivity.TAB_FOOD
            ReminderTarget.MEDS -> MainActivity.TAB_MEDS
            ReminderTarget.ACTIVE -> MainActivity.TAB_SLEEP
            ReminderTarget.TASKS -> MainActivity.TAB_TASKS
            ReminderTarget.HOME -> MainActivity.TAB_SUMMARY
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_TAB, tabExtra)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_widget_summary)
            .setContentTitle(reminder.title)
            .setContentText(reminder.detail)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (reminder.isUrgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
