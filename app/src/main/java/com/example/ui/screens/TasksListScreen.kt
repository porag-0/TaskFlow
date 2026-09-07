package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryEntity
import com.example.data.model.SubtaskEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskWithDetails
import com.example.ui.components.BulkActionsBar
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.TaskItemCard
import com.example.ui.theme.PriorityHigh
import com.example.ui.viewmodel.TaskFilterView
import com.example.ui.viewmodel.TaskSortOption
import com.example.ui.viewmodel.TodoUiState
import com.example.ui.viewmodel.TodoViewModel
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksListScreen(
    uiState: TodoUiState,
    onFilterViewChange: (TaskFilterView) -> Unit,
    onCategoryFilterChange: (Long?) -> Unit,
    onPriorityFilterChange: (String?) -> Unit,
    onStatusFilterChange: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionChange: (TaskSortOption) -> Unit,
    onToggleComplete: (TaskEntity) -> Unit,
    onCardClick: (TaskWithDetails) -> Unit,
    onLongClick: (Long) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onQuickAdd: () -> Unit,
    // Bulk actions
    onToggleSelection: (Long) -> Unit,
    onSelectAll: (List<Long>) -> Unit,
    onBulkMarkComplete: () -> Unit,
    onBulkDelete: () -> Unit,
    onBulkMove: (Long) -> Unit,
    onExitBulkMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isSortMenuExpanded by remember { mutableStateOf(false) }
    var areFiltersExpanded by remember { mutableStateOf(false) }

    // Filter tasks
    val filteredTasks = remember(
        uiState.allTasks,
        uiState.currentFilterView,
        uiState.selectedCategoryId,
        uiState.selectedPriority,
        uiState.selectedStatus,
        uiState.searchQuery,
        uiState.sortOption,
        uiState.sortAscending
    ) {
        var list = uiState.allTasks

        // 1. View filter
        list = when (uiState.currentFilterView) {
            TaskFilterView.ALL -> list
            TaskFilterView.TODAY -> list.filter { TodoViewModel.isToday(it.task.dueDateMillis) }
            TaskFilterView.UPCOMING -> list.filter { TodoViewModel.isUpcoming(it.task.dueDateMillis, 30) && !it.task.isCompleted }
            TaskFilterView.OVERDUE -> list.filter { TodoViewModel.isOverdue(it.task.dueDateMillis, it.task.dueTimeMinutes, it.task.status) }
            TaskFilterView.COMPLETED -> list.filter { it.task.isCompleted }
        }

        // 2. Category filter
        if (uiState.selectedCategoryId != null) {
            list = list.filter { it.task.categoryId == uiState.selectedCategoryId }
        }

        // 3. Priority filter
        if (uiState.selectedPriority != null) {
            list = list.filter { it.task.priority == uiState.selectedPriority }
        }

        // 4. Status filter
        if (uiState.selectedStatus != null) {
            list = list.filter { it.task.status == uiState.selectedStatus }
        }

        // 5. Search query (title, description, tags, course, topic)
        if (uiState.searchQuery.isNotBlank()) {
            val q = uiState.searchQuery.trim().lowercase()
            list = list.filter { item ->
                item.task.title.lowercase().contains(q) ||
                        item.task.description.lowercase().contains(q) ||
                        item.task.tags.lowercase().contains(q) ||
                        item.task.courseName.lowercase().contains(q) ||
                        item.task.topicName.lowercase().contains(q)
            }
        }

        // 6. Sorting
        val comparator = when (uiState.sortOption) {
            TaskSortOption.DUE_DATE -> compareBy<TaskWithDetails> { it.task.dueDateMillis ?: Long.MAX_VALUE }
            TaskSortOption.PRIORITY -> compareBy<TaskWithDetails> {
                when (it.task.priority) {
                    "HIGH" -> 1
                    "MEDIUM" -> 2
                    "LOW" -> 3
                    else -> 4
                }
            }
            TaskSortOption.TITLE -> compareBy { it.task.title.lowercase() }
            TaskSortOption.DATE_CREATED -> compareBy { it.task.createdAtMillis }
        }

        if (uiState.sortAscending) list.sortedWith(comparator) else list.sortedWith(comparator).reversed()
    }

    // Overdue tasks for top pinned warning section (only if not already on Overdue tab or Completed tab)
    val overdueTasks = if (uiState.currentFilterView != TaskFilterView.OVERDUE && uiState.currentFilterView != TaskFilterView.COMPLETED) {
        uiState.allTasks.filter { TodoViewModel.isOverdue(it.task.dueDateMillis, it.task.dueTimeMinutes, it.task.status) }
    } else emptyList()

    Box(modifier = modifier.fillMaxSize().testTag("tasks_list_screen")) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Search Bar & Sort/Filter buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search title, notes, tags...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_tasks_input")
                )

                // Sort Dropdown Button
                Box {
                    IconButton(
                        onClick = { isSortMenuExpanded = true },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .testTag("sort_menu_btn")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort Tasks")
                    }

                    DropdownMenu(
                        expanded = isSortMenuExpanded,
                        onDismissRequest = { isSortMenuExpanded = false }
                    ) {
                        Text(
                            text = "Sort By",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        TaskSortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(opt.displayName)
                                        if (uiState.sortOption == opt) {
                                            Icon(
                                                imageVector = if (uiState.sortAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    onSortOptionChange(opt)
                                    isSortMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Filter Toggle Button
                IconButton(
                    onClick = { areFiltersExpanded = !areFiltersExpanded },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .testTag("filter_toggle_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Filters",
                        tint = if (uiState.selectedCategoryId != null || uiState.selectedPriority != null || uiState.selectedStatus != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            // Scrollable View Tabs: All Tasks, Today, Upcoming, Overdue, Completed
            ScrollableTabRow(
                selectedTabIndex = uiState.currentFilterView.ordinal,
                edgePadding = 16.dp,
                divider = {},
                containerColor = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                TaskFilterView.entries.forEach { view ->
                    val isSelected = uiState.currentFilterView == view
                    val badgeCount = when (view) {
                        TaskFilterView.TODAY -> uiState.allTasks.count { TodoViewModel.isToday(it.task.dueDateMillis) && !it.task.isCompleted }
                        TaskFilterView.OVERDUE -> uiState.allTasks.count { TodoViewModel.isOverdue(it.task.dueDateMillis, it.task.dueTimeMinutes, it.task.status) }
                        TaskFilterView.COMPLETED -> uiState.allTasks.count { it.task.isCompleted }
                        else -> null
                    }

                    Tab(
                        selected = isSelected,
                        onClick = { onFilterViewChange(view) },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = view.title,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                                if (badgeCount != null && badgeCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (view == TaskFilterView.OVERDUE) PriorityHigh else MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "$badgeCount",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("view_tab_${view.name}")
                    )
                }
            }

            // Expandable Filter Bar (Categories, Priorities, Status)
            AnimatedVisibility(visible = areFiltersExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Category list chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = uiState.selectedCategoryId == null,
                                onClick = { onCategoryFilterChange(null) },
                                label = { Text("All Lists") },
                                modifier = Modifier.testTag("cat_filter_all")
                            )
                        }
                        items(uiState.categories) { cat ->
                            val isSel = uiState.selectedCategoryId == cat.id
                            val color = CategoryIconHelper.parseColor(cat.colorHex)
                            FilterChip(
                                selected = isSel,
                                onClick = { onCategoryFilterChange(if (isSel) null else cat.id) },
                                label = { Text(cat.name) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryIconHelper.getIcon(cat.iconName),
                                        contentDescription = null,
                                        tint = if (isSel) color else color.copy(alpha = 0.7f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                modifier = Modifier.testTag("cat_filter_${cat.id}")
                            )
                        }
                    }

                    // Priority chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Priority:",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        listOf("HIGH" to "High", "MEDIUM" to "Med", "LOW" to "Low").forEach { (p, label) ->
                            val isSel = uiState.selectedPriority == p
                            FilterChip(
                                selected = isSel,
                                onClick = { onPriorityFilterChange(if (isSel) null else p) },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Status:",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        listOf("NOT_STARTED" to "Pending", "IN_PROGRESS" to "In Prog", "COMPLETED" to "Done").forEach { (s, label) ->
                            val isSel = uiState.selectedStatus == s
                            FilterChip(
                                selected = isSel,
                                onClick = { onStatusFilterChange(if (isSel) null else s) },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }

            // Tasks List
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Overdue Pinned Section Banner
                if (overdueTasks.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onFilterViewChange(TaskFilterView.OVERDUE) }
                                .testTag("overdue_pinned_banner"),
                            colors = CardDefaults.cardColors(containerColor = PriorityHigh.copy(alpha = 0.12f)),
                            border = BorderStroke(1.dp, PriorityHigh.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = PriorityHigh,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "${overdueTasks.size} Overdue Task${if (overdueTasks.size > 1) "s" else ""}",
                                            fontWeight = FontWeight.Bold,
                                            color = PriorityHigh,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "Tap to review tasks requiring attention",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "View",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = PriorityHigh
                                )
                            }
                        }
                    }
                }

                // Empty State
                if (filteredTasks.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Column(
                                modifier = Modifier.padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No tasks found",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = when {
                                        uiState.searchQuery.isNotBlank() -> "No tasks matching \"${uiState.searchQuery}\""
                                        uiState.currentFilterView == TaskFilterView.TODAY -> "No tasks scheduled for today. Take a break!"
                                        uiState.currentFilterView == TaskFilterView.OVERDUE -> "Great job! Zero overdue tasks."
                                        uiState.currentFilterView == TaskFilterView.COMPLETED -> "No finished tasks in history yet."
                                        else -> "Start by adding your first to-do item!"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onQuickAdd,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("empty_add_task_btn")
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add a Task")
                                }
                            }
                        }
                    }
                } else {
                    items(filteredTasks, key = { it.task.id }) { taskWithDetails ->
                        TaskItemCard(
                            taskWithDetails = taskWithDetails,
                            isBulkMode = uiState.isBulkMode,
                            isSelected = uiState.selectedTaskIds.contains(taskWithDetails.task.id),
                            onToggleComplete = { onToggleComplete(taskWithDetails.task) },
                            onToggleSelection = { onToggleSelection(taskWithDetails.task.id) },
                            onCardClick = { onCardClick(taskWithDetails) },
                            onLongClick = { onLongClick(taskWithDetails.task.id) },
                            onToggleSubtask = onToggleSubtask,
                            onDeleteTask = { onDeleteTask(taskWithDetails.task) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }

        // Floating Bulk Actions Bar
        if (uiState.isBulkMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                BulkActionsBar(
                    selectedCount = uiState.selectedTaskIds.size,
                    categories = uiState.categories,
                    onSelectAll = { onSelectAll(filteredTasks.map { it.task.id }) },
                    onMarkComplete = onBulkMarkComplete,
                    onMoveCategory = onBulkMove,
                    onDeleteSelected = onBulkDelete,
                    onClose = onExitBulkMode
                )
            }
        }
    }
}
