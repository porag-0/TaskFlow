package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.TaskEntity
import com.example.data.model.TaskWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Transaction
    @Query("SELECT * FROM tasks ORDER BY createdAtMillis DESC")
    fun getAllTasksWithDetails(): Flow<List<TaskWithDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE categoryId = :categoryId ORDER BY createdAtMillis DESC")
    fun getTasksByCategoryId(categoryId: Long): Flow<List<TaskWithDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Long): TaskWithDetails?

    @Transaction
    @Query("SELECT * FROM tasks WHERE dueDateMillis IS NOT NULL AND status != 'COMPLETED'")
    suspend fun getActiveScheduledTasks(): List<TaskWithDetails>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("DELETE FROM tasks WHERE id IN (:taskIds)")
    suspend fun deleteTasksByIds(taskIds: List<Long>)

    @Query("UPDATE tasks SET categoryId = :newCategoryId, updatedAtMillis = :now WHERE id IN (:taskIds)")
    suspend fun updateTasksCategory(taskIds: List<Long>, newCategoryId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET status = :status, completedAtMillis = :completedAt, updatedAtMillis = :now WHERE id IN (:taskIds)")
    suspend fun updateTasksStatus(taskIds: List<Long>, status: String, completedAt: Long?, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET categoryId = :toCategoryId, updatedAtMillis = :now WHERE categoryId = :fromCategoryId")
    suspend fun moveTasksToCategory(fromCategoryId: Long, toCategoryId: Long, now: Long = System.currentTimeMillis())
}
