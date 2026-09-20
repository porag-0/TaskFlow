package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.PoragTodoApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? PoragTodoApplication
        val repository = app?.repository
        val scheduler = app?.alarmScheduler ?: TaskAlarmScheduler(context)

        when (intent.action) {
            ACTION_REMINDER -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Task Reminder"
                val category = intent.getStringExtra(EXTRA_CATEGORY) ?: "General"
                val priority = intent.getStringExtra(EXTRA_PRIORITY) ?: "MEDIUM"
                val description = intent.getStringExtra(EXTRA_DESCRIPTION) ?: ""

                if (taskId != -1L) {
                    NotificationHelper.showTaskReminder(
                        context = context,
                        taskId = taskId,
                        title = title,
                        categoryName = category,
                        priority = priority,
                        notes = description
                    )
                }
            }

            ACTION_DISMISS_ALARM -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                AlarmRingtonePlayer.stopRinging()
                if (taskId != -1L) {
                    NotificationManagerCompat.from(context).cancel(taskId.toInt())
                }
            }

            ACTION_SNOOZE -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Task Reminder"
                val category = intent.getStringExtra(EXTRA_CATEGORY) ?: "General"
                val snoozeMinutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 10)

                AlarmRingtonePlayer.stopRinging()
                // Dismiss notification
                if (taskId != -1L) {
                    NotificationManagerCompat.from(context).cancel(taskId.toInt())
                    scheduler.scheduleSnooze(taskId, title, category, snoozeMinutes)
                }
            }

            ACTION_COMPLETE_TASK -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                AlarmRingtonePlayer.stopRinging()
                if (taskId != -1L) {
                    NotificationManagerCompat.from(context).cancel(taskId.toInt())
                    CoroutineScope(Dispatchers.IO).launch {
                        val taskWithDetails = repository?.getTaskById(taskId)
                        if (taskWithDetails != null) {
                            repository.toggleTaskComplete(taskWithDetails.task)
                        }
                    }
                }
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                // Reschedule all future tasks
                CoroutineScope(Dispatchers.IO).launch {
                    val activeTasks = repository?.getActiveScheduledTasks() ?: emptyList()
                    activeTasks.forEach { taskDetails ->
                        scheduler.schedule(taskDetails.task, taskDetails.category?.name ?: "General")
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_REMINDER = "com.aistudio.poragstodo.ACTION_REMINDER"
        const val ACTION_DISMISS_ALARM = "com.aistudio.poragstodo.ACTION_DISMISS_ALARM"
        const val ACTION_SNOOZE = "com.aistudio.poragstodo.ACTION_SNOOZE"
        const val ACTION_COMPLETE_TASK = "com.aistudio.poragstodo.ACTION_COMPLETE_TASK"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_PRIORITY = "extra_priority"
        const val EXTRA_DESCRIPTION = "extra_description"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    }
}
