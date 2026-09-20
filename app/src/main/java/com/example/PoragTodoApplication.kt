package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.TodoRepository
import com.example.notifications.NotificationHelper
import com.example.notifications.TaskAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PoragTodoApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy {
        TodoRepository(
            categoryDao = database.categoryDao(),
            taskDao = database.taskDao(),
            subtaskDao = database.subtaskDao(),
            taskAttachmentDao = database.taskAttachmentDao(),
            userSettingsDao = database.userSettingsDao(),
            userAccountDao = database.userAccountDao()
        )
    }
    val alarmScheduler by lazy { TaskAlarmScheduler(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)

        applicationScope.launch {
            repository.seedDefaultsIfEmpty()
        }
    }
}
