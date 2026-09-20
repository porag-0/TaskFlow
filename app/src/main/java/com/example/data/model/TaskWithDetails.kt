package com.example.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class TaskWithDetails(
    @Embedded
    val task: TaskEntity,

    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity?,

    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val subtasks: List<SubtaskEntity> = emptyList(),

    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val attachments: List<TaskAttachmentEntity> = emptyList()
) {
    val completedSubtasksCount: Int
        get() = subtasks.count { it.isDone }

    val totalSubtasksCount: Int
        get() = subtasks.size

    val images: List<TaskAttachmentEntity>
        get() = attachments.filter { it.isImage }

    val otherFiles: List<TaskAttachmentEntity>
        get() = attachments.filter { !it.isImage }

    val hasAttachments: Boolean
        get() = attachments.isNotEmpty() || task.attachmentNote.isNotBlank()
}
