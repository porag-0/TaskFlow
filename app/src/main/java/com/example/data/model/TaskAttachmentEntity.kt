package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.text.DecimalFormat
import java.util.Locale

@Entity(
    tableName = "task_attachments",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("taskId")
    ]
)
data class TaskAttachmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val taskId: Long = 0,
    val filePath: String,
    val fileName: String,
    val mimeType: String = "",
    val fileSizeBytes: Long = 0L,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val isImage: Boolean
        get() {
            val lowerMime = mimeType.lowercase(Locale.ROOT)
            val lowerName = fileName.lowercase(Locale.ROOT)
            return lowerMime.startsWith("image/") ||
                    lowerName.endsWith(".jpg") ||
                    lowerName.endsWith(".jpeg") ||
                    lowerName.endsWith(".png") ||
                    lowerName.endsWith(".webp") ||
                    lowerName.endsWith(".gif") ||
                    lowerName.endsWith(".bmp")
        }

    val isPdf: Boolean
        get() = mimeType.contains("pdf") || fileName.endsWith(".pdf", ignoreCase = true)

    val formattedSize: String
        get() {
            if (fileSizeBytes <= 0) return ""
            val kb = fileSizeBytes / 1024.0
            val mb = kb / 1024.0
            return when {
                mb >= 1.0 -> "${DecimalFormat("#.#").format(mb)} MB"
                kb >= 1.0 -> "${DecimalFormat("#.#").format(kb)} KB"
                else -> "$fileSizeBytes B"
            }
        }
}
