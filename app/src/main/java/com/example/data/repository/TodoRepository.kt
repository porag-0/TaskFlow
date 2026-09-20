package com.example.data.repository

import com.example.data.local.CategoryDao
import com.example.data.local.SubtaskDao
import com.example.data.local.TaskAttachmentDao
import com.example.data.local.TaskDao
import com.example.data.local.UserAccountDao
import com.example.data.local.UserSettingsDao
import com.example.data.model.CategoryEntity
import com.example.data.model.SubtaskEntity
import com.example.data.model.TaskAttachmentEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskWithDetails
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class TodoRepository(
    private val categoryDao: CategoryDao,
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val taskAttachmentDao: TaskAttachmentDao,
    private val userSettingsDao: UserSettingsDao,
    private val userAccountDao: UserAccountDao
) {
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()
    val activeCategories: Flow<List<CategoryEntity>> = categoryDao.getActiveCategories()
    val allTasksWithDetails: Flow<List<TaskWithDetails>> = taskDao.getAllTasksWithDetails()
    val userSettings: Flow<UserSettings?> = userSettingsDao.getUserSettings()

    suspend fun getSettingsSync(): UserSettings {
        return userSettingsDao.getSettingsSync() ?: UserSettings().also {
            userSettingsDao.insertOrUpdate(it)
        }
    }

    suspend fun updateUserSettings(settings: UserSettings) {
        userSettingsDao.insertOrUpdate(settings)
    }

    suspend fun getCategoryById(id: Long): CategoryEntity? = categoryDao.getCategoryById(id)

    suspend fun insertCategory(category: CategoryEntity): Long {
        return categoryDao.insertCategory(category)
    }

    suspend fun updateCategory(category: CategoryEntity) {
        categoryDao.updateCategory(category)
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        categoryDao.deleteCategory(category)
    }

    suspend fun deleteCategoryAndMoveTasks(categoryId: Long, targetCategoryId: Long) {
        taskDao.moveTasksToCategory(categoryId, targetCategoryId)
        categoryDao.deleteCategoryById(categoryId)
    }

    suspend fun reorderCategories(orderedList: List<CategoryEntity>) {
        orderedList.forEachIndexed { index, cat ->
            categoryDao.updateCategory(cat.copy(sortOrder = index))
        }
    }

    suspend fun getTaskById(id: Long): TaskWithDetails? = taskDao.getTaskById(id)

    suspend fun getActiveScheduledTasks(): List<TaskWithDetails> = taskDao.getActiveScheduledTasks()

    suspend fun saveTask(
        task: TaskEntity,
        subtasks: List<SubtaskEntity>,
        attachments: List<TaskAttachmentEntity> = emptyList()
    ): Long {
        val taskId = taskDao.insertTask(task)
        val targetTaskId = if (task.id > 0) task.id else taskId

        // Subtasks
        subtaskDao.deleteSubtasksForTask(targetTaskId)
        val updatedSubtasks = subtasks.mapIndexed { index, subtask ->
            subtask.copy(id = 0, taskId = targetTaskId, sortOrder = index)
        }
        subtaskDao.insertSubtasks(updatedSubtasks)

        // Attachments
        taskAttachmentDao.deleteAttachmentsForTask(targetTaskId)
        val updatedAttachments = attachments.map { att ->
            att.copy(id = 0, taskId = targetTaskId)
        }
        taskAttachmentDao.insertAttachments(updatedAttachments)

        return targetTaskId
    }

    suspend fun toggleTaskComplete(task: TaskEntity): TaskEntity {
        val newStatus = if (task.isCompleted) "NOT_STARTED" else "COMPLETED"
        val completedAt = if (newStatus == "COMPLETED") System.currentTimeMillis() else null
        val updatedTask = task.copy(
            status = newStatus,
            completedAtMillis = completedAt,
            updatedAtMillis = System.currentTimeMillis()
        )
        taskDao.updateTask(updatedTask)

        // Handle Recurrence if completed and recurring
        if (newStatus == "COMPLETED" && task.recurrenceType != "NONE" && task.dueDateMillis != null) {
            scheduleNextRecurringTask(task)
        }

        return updatedTask
    }

    private suspend fun scheduleNextRecurringTask(task: TaskEntity) {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = task.dueDateMillis ?: System.currentTimeMillis()
        }
        when (task.recurrenceType) {
            "DAILY" -> calendar.add(Calendar.DAY_OF_YEAR, 1)
            "WEEKLY" -> calendar.add(Calendar.WEEK_OF_YEAR, 1)
            "MONTHLY" -> calendar.add(Calendar.MONTH, 1)
            "CUSTOM" -> {
                // Advance to next day in cycle
                calendar.add(Calendar.DAY_OF_YEAR, 2)
            }
            else -> return
        }

        val nextDueDate = calendar.timeInMillis
        val nextTask = task.copy(
            id = 0,
            status = "NOT_STARTED",
            dueDateMillis = nextDueDate,
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
            completedAtMillis = null
        )
        taskDao.insertTask(nextTask)
    }

    suspend fun deleteTask(task: TaskEntity) {
        val attachments = taskAttachmentDao.getAttachmentsForTaskSync(task.id)
        attachments.forEach { att ->
            com.example.util.TaskAttachmentHelper.deletePhysicalFile(att.filePath)
        }
        taskDao.deleteTask(task)
    }

    suspend fun addAttachment(attachment: TaskAttachmentEntity): Long {
        return taskAttachmentDao.insertAttachment(attachment)
    }

    suspend fun deleteAttachment(attachment: TaskAttachmentEntity) {
        com.example.util.TaskAttachmentHelper.deletePhysicalFile(attachment.filePath)
        taskAttachmentDao.deleteAttachment(attachment)
    }

    suspend fun updateAttachmentNote(attachmentId: Long, note: String) {
        taskAttachmentDao.updateAttachmentNote(attachmentId, note)
    }

    fun getAttachmentsForTask(taskId: Long): Flow<List<TaskAttachmentEntity>> {
        return taskAttachmentDao.getAttachmentsForTask(taskId)
    }

    suspend fun deleteTasks(taskIds: List<Long>) {
        taskDao.deleteTasksByIds(taskIds)
    }

    suspend fun bulkMoveTasks(taskIds: List<Long>, targetCategoryId: Long) {
        taskDao.updateTasksCategory(taskIds, targetCategoryId)
    }

    suspend fun bulkSetStatus(taskIds: List<Long>, status: String) {
        val completedAt = if (status == "COMPLETED") System.currentTimeMillis() else null
        taskDao.updateTasksStatus(taskIds, status, completedAt)
    }

    suspend fun toggleSubtask(subtask: SubtaskEntity) {
        subtaskDao.updateSubtask(subtask.copy(isDone = !subtask.isDone))
    }

    suspend fun seedDefaultsIfEmpty() {
        val count = categoryDao.getCategoryCount()
        if (count == 0) {
            val defaults = CategoryEntity.defaultCategories()
            categoryDao.insertCategories(defaults)

            // Retrieve inserted categories to get their generated IDs
            // Seed a few helpful starter tasks for university, home, workplace
            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance()

            // Today at 5:00 PM
            cal.set(Calendar.HOUR_OF_DAY, 17)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            val todayDue = cal.timeInMillis

            // Tomorrow at 10:00 AM
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, 10)
            val tomorrowDue = cal.timeInMillis

            // University Category tasks
            val univ = categoryDao.getCategoryById(1) ?: defaults[0].copy(id = 1)
            val home = categoryDao.getCategoryById(2) ?: defaults[1].copy(id = 2)
            val work = categoryDao.getCategoryById(3) ?: defaults[2].copy(id = 3)

            val taskId1 = taskDao.insertTask(
                TaskEntity(
                    categoryId = 1,
                    title = "Submit CS Lecture Assignment 2",
                    description = "Review graph algorithm proofs and export PDF report",
                    dueDateMillis = todayDue,
                    dueTimeMinutes = 17 * 60,
                    priority = "HIGH",
                    status = "IN_PROGRESS",
                    reminderOffsetMinutes = 30,
                    courseName = "CSE 301 - Algorithms",
                    topicName = "Graph Theory & Greedy Proofs",
                    tags = "cs, assignment, urgent"
                )
            )
            subtaskDao.insertSubtasks(
                listOf(
                    SubtaskEntity(taskId = taskId1, title = "Complete proof section 3", isDone = true, sortOrder = 0),
                    SubtaskEntity(taskId = taskId1, title = "Export clean PDF document", isDone = false, sortOrder = 1),
                    SubtaskEntity(taskId = taskId1, title = "Upload to university portal", isDone = false, sortOrder = 2)
                )
            )

            val taskId2 = taskDao.insertTask(
                TaskEntity(
                    categoryId = 2,
                    title = "Weekly Grocery Restock",
                    description = "Fresh produce, almond milk, sourdough, and coffee beans",
                    dueDateMillis = todayDue,
                    dueTimeMinutes = 19 * 60,
                    priority = "MEDIUM",
                    status = "NOT_STARTED",
                    reminderOffsetMinutes = 60,
                    tags = "errands, pantry"
                )
            )
            subtaskDao.insertSubtasks(
                listOf(
                    SubtaskEntity(taskId = taskId2, title = "Organic veggies & apples", isDone = false, sortOrder = 0),
                    SubtaskEntity(taskId = taskId2, title = "Dark roast coffee beans", isDone = false, sortOrder = 1)
                )
            )

            val taskId3 = taskDao.insertTask(
                TaskEntity(
                    categoryId = 3,
                    title = "Quarterly Sprint Retrospective",
                    description = "Prepare slide deck summarizing delivery velocity and roadmap updates",
                    dueDateMillis = tomorrowDue,
                    dueTimeMinutes = 10 * 60,
                    priority = "HIGH",
                    status = "NOT_STARTED",
                    reminderOffsetMinutes = 30,
                    recurrenceType = "WEEKLY",
                    tags = "workplace, sprint, team"
                )
            )
            subtaskDao.insertSubtasks(
                listOf(
                    SubtaskEntity(taskId = taskId3, title = "Pull team metrics report", isDone = false, sortOrder = 0),
                    SubtaskEntity(taskId = taskId3, title = "Draft next sprint key milestones", isDone = false, sortOrder = 1)
                )
            )
        }

        // Ensure no demo accounts remain in the database
        userAccountDao.deleteDemoAccounts()

        if (userSettingsDao.getSettingsSync() == null) {
            userSettingsDao.insertOrUpdate(UserSettings())
        }
    }

    suspend fun getAccountByEmail(email: String): UserAccountEntity? =
        userAccountDao.getAccountByEmail(email.trim().lowercase())

    suspend fun getAccountById(id: Long): UserAccountEntity? =
        userAccountDao.getAccountById(id)

    suspend fun getAllAccounts(): List<UserAccountEntity> =
        userAccountDao.getAllAccounts()

    suspend fun registerAccount(name: String, email: String, password: String): Result<UserAccountEntity> {
        val trimmedEmail = email.trim().lowercase()
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your full name"))
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address"))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }
        val existing = userAccountDao.getAccountByEmail(trimmedEmail)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists"))
        }

        val account = UserAccountEntity(
            name = trimmedName,
            email = trimmedEmail,
            password = password
        )
        val id = userAccountDao.insertAccount(account)
        val created = account.copy(id = id)

        loginAsAccount(created)
        return Result.success(created)
    }

    suspend fun authenticate(email: String, password: String): Result<UserAccountEntity> {
        val trimmedEmail = email.trim().lowercase()
        if (trimmedEmail.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter both email and password"))
        }
        val account = userAccountDao.getAccountByEmail(trimmedEmail)
            ?: return Result.failure(IllegalArgumentException("No account found for $trimmedEmail"))

        if (account.password != password) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }

        loginAsAccount(account)
        return Result.success(account)
    }

    suspend fun loginAsAccount(account: UserAccountEntity) {
        val currentSettings = getSettingsSync()
        userSettingsDao.insertOrUpdate(
            currentSettings.copy(
                isLoggedIn = true,
                loggedInUserId = account.id,
                userName = account.name,
                userEmail = account.email
            )
        )
    }

    suspend fun logout() {
        val currentSettings = getSettingsSync()
        userSettingsDao.insertOrUpdate(
            currentSettings.copy(
                isLoggedIn = false,
                loggedInUserId = 0L,
                userName = "",
                userEmail = ""
            )
        )
    }

    suspend fun exportDataJson(categories: List<CategoryEntity>, tasks: List<TaskWithDetails>): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val categoriesArr = JSONArray()
        categories.forEach { cat ->
            val obj = JSONObject().apply {
                put("id", cat.id)
                put("name", cat.name)
                put("colorHex", cat.colorHex)
                put("iconName", cat.iconName)
                put("sortOrder", cat.sortOrder)
                put("isDefault", cat.isDefault)
                put("isArchived", cat.isArchived)
            }
            categoriesArr.put(obj)
        }
        root.put("categories", categoriesArr)

        val tasksArr = JSONArray()
        tasks.forEach { item ->
            val t = item.task
            val taskObj = JSONObject().apply {
                put("id", t.id)
                put("categoryId", t.categoryId)
                put("title", t.title)
                put("description", t.description)
                put("dueDateMillis", t.dueDateMillis ?: JSONObject.NULL)
                put("dueTimeMinutes", t.dueTimeMinutes ?: JSONObject.NULL)
                put("priority", t.priority)
                put("status", t.status)
                put("reminderOffsetMinutes", t.reminderOffsetMinutes ?: JSONObject.NULL)
                put("recurrenceType", t.recurrenceType)
                put("recurrenceDays", t.recurrenceDays)
                put("tags", t.tags)
                put("courseName", t.courseName)
                put("topicName", t.topicName)
                put("attachmentNote", t.attachmentNote)

                val subArr = JSONArray()
                item.subtasks.forEach { sub ->
                    val sObj = JSONObject().apply {
                        put("title", sub.title)
                        put("isDone", sub.isDone)
                        put("sortOrder", sub.sortOrder)
                    }
                    subArr.put(sObj)
                }
                put("subtasks", subArr)
            }
            tasksArr.put(taskObj)
        }
        root.put("tasks", tasksArr)

        return root.toString(2)
    }

    suspend fun importDataJson(jsonStr: String): Boolean {
        return try {
            val root = JSONObject(jsonStr)
            val categoriesArr = root.optJSONArray("categories") ?: JSONArray()
            val tasksArr = root.optJSONArray("tasks") ?: JSONArray()

            val categoryIdMap = mutableMapOf<Long, Long>()

            for (i in 0 until categoriesArr.length()) {
                val catObj = categoriesArr.getJSONObject(i)
                val oldId = catObj.optLong("id")
                val category = CategoryEntity(
                    name = catObj.optString("name", "Imported List"),
                    colorHex = catObj.optString("colorHex", "#4F46E5"),
                    iconName = catObj.optString("iconName", "folder"),
                    sortOrder = catObj.optInt("sortOrder", i),
                    isDefault = catObj.optBoolean("isDefault", false),
                    isArchived = catObj.optBoolean("isArchived", false)
                )
                val newId = categoryDao.insertCategory(category)
                if (oldId > 0) {
                    categoryIdMap[oldId] = newId
                }
            }

            for (j in 0 until tasksArr.length()) {
                val taskObj = tasksArr.getJSONObject(j)
                val oldCatId = taskObj.optLong("categoryId")
                val newCatId = categoryIdMap[oldCatId] ?: 1L

                val dueDate = if (taskObj.isNull("dueDateMillis")) null else taskObj.optLong("dueDateMillis")
                val dueTime = if (taskObj.isNull("dueTimeMinutes")) null else taskObj.optInt("dueTimeMinutes")
                val reminderOffset = if (taskObj.isNull("reminderOffsetMinutes")) null else taskObj.optInt("reminderOffsetMinutes")

                val task = TaskEntity(
                    categoryId = newCatId,
                    title = taskObj.optString("title", "Untitled Task"),
                    description = taskObj.optString("description", ""),
                    dueDateMillis = dueDate,
                    dueTimeMinutes = dueTime,
                    priority = taskObj.optString("priority", "MEDIUM"),
                    status = taskObj.optString("status", "NOT_STARTED"),
                    reminderOffsetMinutes = reminderOffset,
                    recurrenceType = taskObj.optString("recurrenceType", "NONE"),
                    recurrenceDays = taskObj.optString("recurrenceDays", ""),
                    tags = taskObj.optString("tags", ""),
                    courseName = taskObj.optString("courseName", ""),
                    topicName = taskObj.optString("topicName", ""),
                    attachmentNote = taskObj.optString("attachmentNote", "")
                )
                val newTaskId = taskDao.insertTask(task)

                val subArr = taskObj.optJSONArray("subtasks")
                if (subArr != null) {
                    val subtasks = mutableListOf<SubtaskEntity>()
                    for (k in 0 until subArr.length()) {
                        val subObj = subArr.getJSONObject(k)
                        subtasks.add(
                            SubtaskEntity(
                                taskId = newTaskId,
                                title = subObj.optString("title"),
                                isDone = subObj.optBoolean("isDone", false),
                                sortOrder = subObj.optInt("sortOrder", k)
                            )
                        )
                    }
                    subtaskDao.insertSubtasks(subtasks)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
