package com.example.ui.viewmodel

import com.example.data.model.CategoryEntity
import com.example.data.model.SubtaskEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskWithDetails
import com.example.data.model.UserSettings

enum class TaskFilterView(val title: String) {
    ALL("All Tasks"),
    TODAY("Today"),
    UPCOMING("Upcoming (7-30d)"),
    OVERDUE("Overdue"),
    COMPLETED("Completed")
}

enum class TaskSortOption(val displayName: String) {
    DUE_DATE("Due Date"),
    PRIORITY("Priority"),
    TITLE("Alphabetical"),
    DATE_CREATED("Date Created")
}

data class CategoryStats(
    val total: Int = 0,
    val pending: Int = 0,
    val overdue: Int = 0,
    val completed: Int = 0
)

data class TodoUiState(
    val allTasks: List<TaskWithDetails> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val selectedTab: Int = 0, // 0 = Dashboard, 1 = Tasks, 2 = Categories, 3 = Settings

    // Tasks list filters
    val currentFilterView: TaskFilterView = TaskFilterView.ALL,
    val selectedCategoryId: Long? = null,
    val selectedPriority: String? = null,
    val selectedStatus: String? = null,
    val selectedTag: String? = null,
    val searchQuery: String = "",
    val sortOption: TaskSortOption = TaskSortOption.DUE_DATE,
    val sortAscending: Boolean = true,

    // Bulk actions
    val isBulkMode: Boolean = false,
    val selectedTaskIds: Set<Long> = emptySet(),

    // Dialog & Sheet States
    val isTaskDialogOpen: Boolean = false,
    val editingTaskWithDetails: TaskWithDetails? = null,
    val defaultCategoryIdForNewTask: Long? = null,

    val isCategoryDialogOpen: Boolean = false,
    val editingCategory: CategoryEntity? = null,

    val categoryToDeleteOrArchive: CategoryEntity? = null,

    val notificationBannerVisible: Boolean = false,
    val notificationBannerText: String = "",

    val exportJsonText: String? = null,
    val importMessage: String? = null,

    // Auth state
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val authSuccess: String? = null
)
