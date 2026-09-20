package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.TaskAttachmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskAttachmentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: TaskAttachmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachments(attachments: List<TaskAttachmentEntity>): List<Long>

    @Update
    suspend fun updateAttachment(attachment: TaskAttachmentEntity)

    @Delete
    suspend fun deleteAttachment(attachment: TaskAttachmentEntity)

    @Query("DELETE FROM task_attachments WHERE id = :attachmentId")
    suspend fun deleteAttachmentById(attachmentId: Long)

    @Query("DELETE FROM task_attachments WHERE taskId = :taskId")
    suspend fun deleteAttachmentsForTask(taskId: Long)

    @Query("SELECT * FROM task_attachments WHERE taskId = :taskId ORDER BY createdAtMillis ASC")
    fun getAttachmentsForTask(taskId: Long): Flow<List<TaskAttachmentEntity>>

    @Query("SELECT * FROM task_attachments WHERE taskId = :taskId ORDER BY createdAtMillis ASC")
    suspend fun getAttachmentsForTaskSync(taskId: Long): List<TaskAttachmentEntity>

    @Query("UPDATE task_attachments SET note = :note WHERE id = :attachmentId")
    suspend fun updateAttachmentNote(attachmentId: Long, note: String)
}
