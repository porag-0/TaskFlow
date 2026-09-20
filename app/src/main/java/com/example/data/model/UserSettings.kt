package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettings(
    @PrimaryKey
    val id: Int = 1,
    val isLoggedIn: Boolean = false,
    val loggedInUserId: Long = 0L,
    val userName: String = "",
    val userEmail: String = "",
    val timezone: String = "UTC-7",
    val themeMode: String = "SYSTEM", // "LIGHT", "DARK", "SYSTEM"
    val notificationsEnabled: Boolean = true,
    val universityNotifEnabled: Boolean = true,
    val homeNotifEnabled: Boolean = true,
    val workplaceNotifEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartMinutes: Int = 22 * 60, // 10:00 PM
    val quietHoursEndMinutes: Int = 7 * 60,   // 7:00 AM
    val dailyDigestEnabled: Boolean = true,
    val ringLikeAlarm: Boolean = true,
    val alarmDurationSeconds: Int = 10
)
