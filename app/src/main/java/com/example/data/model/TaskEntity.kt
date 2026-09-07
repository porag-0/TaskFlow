package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("categoryId"),
        Index("dueDateMillis"),
        Index("status")
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val categoryId: Long,
    val title: String,
    val description: String = "",
    val dueDateMillis: Long? = null,
    val dueTimeMinutes: Int? = null, // minutes from midnight (0..1439)
    val priority: String = "MEDIUM", // "LOW", "MEDIUM", "HIGH"
    val status: String = "NOT_STARTED", // "NOT_STARTED", "IN_PROGRESS", "COMPLETED"
    val reminderOffsetMinutes: Int? = null, // e.g. 0, 10, 30, 60, 1440, or custom
    val customReminderTimeMillis: Long? = null,
    val recurrenceType: String = "NONE", // "NONE", "DAILY", "WEEKLY", "MONTHLY", "CUSTOM"
    val recurrenceDays: String = "", // e.g. "MON,WED,FRI"
    val tags: String = "", // comma-separated
    val courseName: String = "", // e.g. "CSE 301 - Algorithms" (for University tasks)
    val topicName: String = "",  // e.g. "Dynamic Programming" (for University tasks)
    val attachmentNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null
) {
    val isCompleted: Boolean
        get() = status == "COMPLETED"

    val tagList: List<String>
        get() = if (tags.isBlank()) emptyList() else tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
