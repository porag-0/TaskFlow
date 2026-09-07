package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.PoragTodoApplication
import com.example.data.model.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

object NotificationHelper {
    const val CHANNEL_ID = "porag_todo_reminders"
    const val CHANNEL_NAME = "Task Reminders"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = "Due date and reminder notifications for Porag's To-Do tasks"
                enableVibration(true)
                enableLights(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun showTaskReminder(
        context: Context,
        taskId: Long,
        title: String,
        categoryName: String,
        priority: String,
        notes: String
    ) {
        val app = context.applicationContext as? PoragTodoApplication
        val repository = app?.repository

        // Verify quiet hours and category toggles
        CoroutineScope(Dispatchers.IO).launch {
            val settings = repository?.getSettingsSync() ?: UserSettings()
            if (!settings.notificationsEnabled) return@launch

            // Category check
            when (categoryName.lowercase()) {
                "university" -> if (!settings.universityNotifEnabled) return@launch
                "home" -> if (!settings.homeNotifEnabled) return@launch
                "workplace" -> if (!settings.workplaceNotifEnabled) return@launch
            }

            // Quiet hours check
            if (settings.quietHoursEnabled) {
                val cal = Calendar.getInstance()
                val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                val inQuietHours = if (settings.quietHoursStartMinutes <= settings.quietHoursEndMinutes) {
                    currentMinutes in settings.quietHoursStartMinutes..settings.quietHoursEndMinutes
                } else {
                    currentMinutes >= settings.quietHoursStartMinutes || currentMinutes <= settings.quietHoursEndMinutes
                }
                if (inQuietHours) {
                    // Muted during quiet hours
                    return@launch
                }
            }

            postNotification(context, taskId, title, categoryName, priority, notes, settings)
        }
    }

    private fun postNotification(
        context: Context,
        taskId: Long,
        title: String,
        categoryName: String,
        priority: String,
        notes: String,
        settings: UserSettings
    ) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_TASK_ID", taskId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            taskId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Complete action
        val completeIntent = Intent(context, TaskAlarmReceiver::class.java).apply {
            action = TaskAlarmReceiver.ACTION_COMPLETE_TASK
            putExtra(TaskAlarmReceiver.EXTRA_TASK_ID, taskId)
        }
        val completePendingIntent = PendingIntent.getBroadcast(
            context,
            (taskId * 10 + 1).toInt(),
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Snooze 10m action
        val snooze10Intent = Intent(context, TaskAlarmReceiver::class.java).apply {
            action = TaskAlarmReceiver.ACTION_SNOOZE
            putExtra(TaskAlarmReceiver.EXTRA_TASK_ID, taskId)
            putExtra(TaskAlarmReceiver.EXTRA_TITLE, title)
            putExtra(TaskAlarmReceiver.EXTRA_CATEGORY, categoryName)
            putExtra(TaskAlarmReceiver.EXTRA_SNOOZE_MINUTES, 10)
        }
        val snooze10PendingIntent = PendingIntent.getBroadcast(
            context,
            (taskId * 10 + 2).toInt(),
            snooze10Intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Snooze 1h action
        val snooze60Intent = Intent(context, TaskAlarmReceiver::class.java).apply {
            action = TaskAlarmReceiver.ACTION_SNOOZE
            putExtra(TaskAlarmReceiver.EXTRA_TASK_ID, taskId)
            putExtra(TaskAlarmReceiver.EXTRA_TITLE, title)
            putExtra(TaskAlarmReceiver.EXTRA_CATEGORY, categoryName)
            putExtra(TaskAlarmReceiver.EXTRA_SNOOZE_MINUTES, 60)
        }
        val snooze60PendingIntent = PendingIntent.getBroadcast(
            context,
            (taskId * 10 + 3).toInt(),
            snooze60Intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priorityText = when (priority) {
            "HIGH" -> "🚨 High Priority"
            "LOW" -> "🌱 Low Priority"
            else -> "⚡ Medium Priority"
        }

        val contentText = if (notes.isNotBlank()) "$categoryName • $priorityText\n$notes" else "$categoryName • $priorityText"

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("To-Do: $title")
            .setContentText("$categoryName • $priorityText")
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .addAction(android.R.drawable.checkbox_on_background, "Done", completePendingIntent)
            .addAction(android.R.drawable.ic_popup_sync, "Snooze 10m", snooze10PendingIntent)
            .addAction(android.R.drawable.ic_menu_recent_history, "Snooze 1h", snooze60PendingIntent)

        if (settings.soundEnabled) {
            builder.setDefaults(NotificationCompat.DEFAULT_SOUND)
        }
        if (settings.vibrationEnabled) {
            builder.setVibrate(longArrayOf(0, 250, 150, 250))
        }

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(taskId.toInt(), builder.build())
        } catch (e: SecurityException) {
            // Handled when notification permission is pending
            e.printStackTrace()
        }
    }
}
