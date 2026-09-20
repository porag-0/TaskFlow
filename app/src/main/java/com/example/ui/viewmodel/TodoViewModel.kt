package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.CategoryEntity
import com.example.data.model.SubtaskEntity
import com.example.data.model.TaskAttachmentEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskWithDetails
import com.example.data.model.UserSettings
import com.example.data.repository.TodoRepository
import com.example.notifications.TaskAlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class TodoViewModel(
    private val repository: TodoRepository,
    private val alarmScheduler: TaskAlarmScheduler
) : ViewModel() {

    private val _uiFilterState = MutableStateFlow(TodoUiState())

    val uiState: StateFlow<TodoUiState> = combine(
        _uiFilterState,
        repository.allTasksWithDetails,
        repository.activeCategories,
        repository.userSettings
    ) { filterState, tasks, categories, settings ->
        filterState.copy(
            allTasks = tasks,
            categories = categories,
            settings = settings ?: UserSettings()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodoUiState()
    )

    fun selectTab(index: Int) {
        _uiFilterState.value = _uiFilterState.value.copy(selectedTab = index)
    }

    fun setFilterView(view: TaskFilterView) {
        _uiFilterState.value = _uiFilterState.value.copy(
            currentFilterView = view,
            selectedCategoryId = null // Reset category filter on view change
        )
    }

    fun selectCategoryFilter(categoryId: Long?) {
        _uiFilterState.value = _uiFilterState.value.copy(selectedCategoryId = categoryId)
    }

    fun selectPriorityFilter(priority: String?) {
        _uiFilterState.value = _uiFilterState.value.copy(selectedPriority = priority)
    }

    fun selectStatusFilter(status: String?) {
        _uiFilterState.value = _uiFilterState.value.copy(selectedStatus = status)
    }

    fun selectTagFilter(tag: String?) {
        _uiFilterState.value = _uiFilterState.value.copy(selectedTag = tag)
    }

    fun setSearchQuery(query: String) {
        _uiFilterState.value = _uiFilterState.value.copy(searchQuery = query)
    }

    fun setSortOption(option: TaskSortOption) {
        val currentAsc = _uiFilterState.value.sortAscending
        val newAsc = if (_uiFilterState.value.sortOption == option) !currentAsc else true
        _uiFilterState.value = _uiFilterState.value.copy(
            sortOption = option,
            sortAscending = newAsc
        )
    }

    fun openCreateTaskDialog(presetCategoryId: Long? = null) {
        _uiFilterState.value = _uiFilterState.value.copy(
            isTaskDialogOpen = true,
            editingTaskWithDetails = null,
            defaultCategoryIdForNewTask = presetCategoryId ?: _uiFilterState.value.selectedCategoryId
        )
    }

    fun openEditTaskDialog(taskWithDetails: TaskWithDetails) {
        _uiFilterState.value = _uiFilterState.value.copy(
            isTaskDialogOpen = true,
            editingTaskWithDetails = taskWithDetails
        )
    }

    fun closeTaskDialog() {
        _uiFilterState.value = _uiFilterState.value.copy(
            isTaskDialogOpen = false,
            editingTaskWithDetails = null,
            defaultCategoryIdForNewTask = null
        )
    }

    fun saveTask(
        task: TaskEntity,
        subtasks: List<SubtaskEntity>,
        attachments: List<TaskAttachmentEntity> = emptyList()
    ) {
        viewModelScope.launch {
            val savedTaskId = repository.saveTask(task, subtasks, attachments)
            val fullTask = task.copy(id = savedTaskId)
            val category = repository.getCategoryById(fullTask.categoryId)

            // Schedule or update alarm
            if (!fullTask.isCompleted && (fullTask.dueDateMillis != null || fullTask.customReminderTimeMillis != null)) {
                alarmScheduler.schedule(fullTask, category?.name ?: "General")
            } else {
                alarmScheduler.cancel(savedTaskId)
            }
            closeTaskDialog()
        }
    }

    fun addAttachment(attachment: TaskAttachmentEntity) {
        viewModelScope.launch {
            repository.addAttachment(attachment)
        }
    }

    fun deleteAttachment(attachment: TaskAttachmentEntity) {
        viewModelScope.launch {
            repository.deleteAttachment(attachment)
        }
    }

    fun updateAttachmentNote(attachmentId: Long, note: String) {
        viewModelScope.launch {
            repository.updateAttachmentNote(attachmentId, note)
        }
    }

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            val updated = repository.toggleTaskComplete(task)
            if (updated.isCompleted) {
                alarmScheduler.cancel(task.id)
            } else {
                val category = repository.getCategoryById(task.categoryId)
                alarmScheduler.schedule(updated, category?.name ?: "General")
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            alarmScheduler.cancel(task.id)
            repository.deleteTask(task)
        }
    }

    fun toggleSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch {
            repository.toggleSubtask(subtask)
        }
    }

    // Bulk selection actions
    fun enterBulkMode(initialTaskId: Long? = null) {
        val selected = if (initialTaskId != null) setOf(initialTaskId) else emptySet()
        _uiFilterState.value = _uiFilterState.value.copy(
            isBulkMode = true,
            selectedTaskIds = selected
        )
    }

    fun exitBulkMode() {
        _uiFilterState.value = _uiFilterState.value.copy(
            isBulkMode = false,
            selectedTaskIds = emptySet()
        )
    }

    fun toggleTaskSelection(taskId: Long) {
        val current = _uiFilterState.value.selectedTaskIds.toMutableSet()
        if (current.contains(taskId)) {
            current.remove(taskId)
        } else {
            current.add(taskId)
        }
        _uiFilterState.value = _uiFilterState.value.copy(selectedTaskIds = current)
    }

    fun selectAll(taskIds: List<Long>) {
        _uiFilterState.value = _uiFilterState.value.copy(selectedTaskIds = taskIds.toSet())
    }

    fun bulkMarkComplete() {
        val ids = _uiFilterState.value.selectedTaskIds.toList()
        viewModelScope.launch {
            repository.bulkSetStatus(ids, "COMPLETED")
            ids.forEach { alarmScheduler.cancel(it) }
            exitBulkMode()
        }
    }

    fun bulkDeleteSelected() {
        val ids = _uiFilterState.value.selectedTaskIds.toList()
        viewModelScope.launch {
            ids.forEach { alarmScheduler.cancel(it) }
            repository.deleteTasks(ids)
            exitBulkMode()
        }
    }

    fun bulkMoveSelected(targetCategoryId: Long) {
        val ids = _uiFilterState.value.selectedTaskIds.toList()
        viewModelScope.launch {
            repository.bulkMoveTasks(ids, targetCategoryId)
            exitBulkMode()
        }
    }

    // Category actions
    fun openCreateCategoryDialog() {
        _uiFilterState.value = _uiFilterState.value.copy(
            isCategoryDialogOpen = true,
            editingCategory = null
        )
    }

    fun openEditCategoryDialog(category: CategoryEntity) {
        _uiFilterState.value = _uiFilterState.value.copy(
            isCategoryDialogOpen = true,
            editingCategory = category
        )
    }

    fun closeCategoryDialog() {
        _uiFilterState.value = _uiFilterState.value.copy(
            isCategoryDialogOpen = false,
            editingCategory = null
        )
    }

    fun saveCategory(name: String, colorHex: String, iconName: String) {
        viewModelScope.launch {
            val current = _uiFilterState.value.editingCategory
            if (current != null) {
                repository.updateCategory(
                    current.copy(
                        name = name,
                        colorHex = colorHex,
                        iconName = iconName
                    )
                )
            } else {
                val nextOrder = _uiFilterState.value.categories.size
                repository.insertCategory(
                    CategoryEntity(
                        name = name,
                        colorHex = colorHex,
                        iconName = iconName,
                        sortOrder = nextOrder,
                        isDefault = false
                    )
                )
            }
            closeCategoryDialog()
        }
    }

    fun requestDeleteCategory(category: CategoryEntity) {
        _uiFilterState.value = _uiFilterState.value.copy(categoryToDeleteOrArchive = category)
    }

    fun closeDeleteCategoryDialog() {
        _uiFilterState.value = _uiFilterState.value.copy(categoryToDeleteOrArchive = null)
    }

    fun confirmDeleteCategory(targetCategoryId: Long?) {
        val cat = _uiFilterState.value.categoryToDeleteOrArchive ?: return
        viewModelScope.launch {
            if (targetCategoryId != null) {
                repository.deleteCategoryAndMoveTasks(cat.id, targetCategoryId)
            } else {
                repository.deleteCategory(cat)
            }
            closeDeleteCategoryDialog()
        }
    }

    fun reorderCategories(ordered: List<CategoryEntity>) {
        viewModelScope.launch {
            repository.reorderCategories(ordered)
        }
    }

    // Settings actions
    fun updateSettings(settings: UserSettings) {
        viewModelScope.launch {
            repository.updateUserSettings(settings)
        }
    }

    fun setNotificationBanner(message: String) {
        _uiFilterState.value = _uiFilterState.value.copy(
            notificationBannerVisible = true,
            notificationBannerText = message
        )
    }

    fun dismissNotificationBanner() {
        _uiFilterState.value = _uiFilterState.value.copy(
            notificationBannerVisible = false,
            notificationBannerText = ""
        )
    }

    fun exportData() {
        viewModelScope.launch {
            val json = repository.exportDataJson(
                _uiFilterState.value.categories,
                _uiFilterState.value.allTasks
            )
            _uiFilterState.value = _uiFilterState.value.copy(exportJsonText = json)
        }
    }

    fun clearExportText() {
        _uiFilterState.value = _uiFilterState.value.copy(exportJsonText = null)
    }

    fun importData(json: String) {
        viewModelScope.launch {
            val success = repository.importDataJson(json)
            val msg = if (success) "Data successfully imported!" else "Error importing data. Invalid JSON."
            _uiFilterState.value = _uiFilterState.value.copy(importMessage = msg)
        }
    }

    fun clearImportMessage() {
        _uiFilterState.value = _uiFilterState.value.copy(importMessage = null)
    }

    // Auth actions
    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiFilterState.value = _uiFilterState.value.copy(isAuthLoading = true, authError = null, authSuccess = null)
            val res = repository.authenticate(email, password)
            if (res.isSuccess) {
                _uiFilterState.value = _uiFilterState.value.copy(
                    isAuthLoading = false,
                    authError = null,
                    authSuccess = "Welcome back, ${res.getOrNull()?.name}!"
                )
            } else {
                _uiFilterState.value = _uiFilterState.value.copy(
                    isAuthLoading = false,
                    authError = res.exceptionOrNull()?.message ?: "Login failed"
                )
            }
        }
    }

    fun signup(name: String, email: String, password: String) {
        viewModelScope.launch {
            _uiFilterState.value = _uiFilterState.value.copy(isAuthLoading = true, authError = null, authSuccess = null)
            val res = repository.registerAccount(name, email, password)
            if (res.isSuccess) {
                _uiFilterState.value = _uiFilterState.value.copy(
                    isAuthLoading = false,
                    authError = null,
                    authSuccess = "Account created successfully! Welcome, ${res.getOrNull()?.name}."
                )
            } else {
                _uiFilterState.value = _uiFilterState.value.copy(
                    isAuthLoading = false,
                    authError = res.exceptionOrNull()?.message ?: "Signup failed"
                )
            }
        }
    }

    fun continueAsGuest() {
        viewModelScope.launch {
            val currentSettings = repository.getSettingsSync()
            repository.updateUserSettings(
                currentSettings.copy(
                    isLoggedIn = true,
                    userName = "Guest User",
                    userEmail = "guest@taskflow.app"
                )
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiFilterState.value = _uiFilterState.value.copy(
                authError = null,
                authSuccess = null,
                selectedTab = 0
            )
        }
    }

    fun clearAuthMessages() {
        _uiFilterState.value = _uiFilterState.value.copy(authError = null, authSuccess = null)
    }

    // Convenience calculation helpers
    companion object {
        fun isToday(millis: Long?): Boolean {
            if (millis == null) return false
            val now = Calendar.getInstance()
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
                    now.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)
        }

        fun isOverdue(dueDateMillis: Long?, dueTimeMinutes: Int?, status: String): Boolean {
            if (status == "COMPLETED" || dueDateMillis == null) return false
            val cal = Calendar.getInstance().apply {
                timeInMillis = dueDateMillis
                val hours = (dueTimeMinutes ?: (23 * 60 + 59)) / 60
                val mins = (dueTimeMinutes ?: (23 * 60 + 59)) % 60
                set(Calendar.HOUR_OF_DAY, hours)
                set(Calendar.MINUTE, mins)
                set(Calendar.SECOND, 59)
            }
            return cal.timeInMillis < System.currentTimeMillis()
        }

        fun isUpcoming(millis: Long?, daysAhead: Int = 30): Boolean {
            if (millis == null) return false
            val now = Calendar.getInstance()
            val limit = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysAhead) }
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return cal.after(now) && cal.before(limit)
        }
    }
}

class TodoViewModelFactory(
    private val repository: TodoRepository,
    private val alarmScheduler: TaskAlarmScheduler
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TodoViewModel::class.java)) {
            return TodoViewModel(repository, alarmScheduler) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
