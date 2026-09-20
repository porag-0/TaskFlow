package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.notifications.AlarmRingtonePlayer
import com.example.notifications.NotificationHelper
import com.example.ui.components.CategoryDeleteDialog
import com.example.ui.components.CategoryEditDialog
import com.example.ui.components.TaskEditDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksListScreen
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PriorityHigh
import com.example.ui.viewmodel.TaskFilterView
import com.example.ui.viewmodel.TodoViewModel
import com.example.ui.viewmodel.TodoViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PoragTodoApplication
        val extraTaskId = intent?.getLongExtra("EXTRA_TASK_ID", -1L) ?: -1L

        setContent {
            val viewModel: TodoViewModel = viewModel(
                factory = TodoViewModelFactory(app.repository, app.alarmScheduler)
            )
            val uiState by viewModel.uiState.collectAsState()

            val isDarkTheme = when (uiState.settings.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            MyApplicationTheme(darkTheme = isDarkTheme) {
                MainTodoApp(
                    viewModel = viewModel,
                    openedTaskIdFromNotification = if (extraTaskId != -1L) extraTaskId else null
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // If opened from notification or task alert, stop any active alarm ringing
        val extraTaskId = intent?.getLongExtra("EXTRA_TASK_ID", -1L) ?: -1L
        if (extraTaskId != -1L) {
            AlarmRingtonePlayer.stopRinging()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val extraTaskId = intent.getLongExtra("EXTRA_TASK_ID", -1L)
        if (extraTaskId != -1L) {
            AlarmRingtonePlayer.stopRinging()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTodoApp(
    viewModel: TodoViewModel,
    openedTaskIdFromNotification: Long? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Notification Permission Launcher (Android 13+)
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (!isGranted) {
                viewModel.setNotificationBanner("Notification permission not granted. Tasks will not trigger sound or banner alerts.")
            } else {
                viewModel.dismissNotificationBanner()
            }
        }
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionCheck = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Open task dialog if launched from notification
        if (openedTaskIdFromNotification != null) {
            AlarmRingtonePlayer.stopRinging()
            val taskWithDetails = uiState.allTasks.find { it.task.id == openedTaskIdFromNotification }
            if (taskWithDetails != null) {
                viewModel.openEditTaskDialog(taskWithDetails)
            }
        }
    }

    // Badge counts
    val overdueCount = uiState.allTasks.count {
        TodoViewModel.isOverdue(it.task.dueDateMillis, it.task.dueTimeMinutes, it.task.status)
    }
    val todayPendingCount = uiState.allTasks.count {
        TodoViewModel.isToday(it.task.dueDateMillis) && !it.task.isCompleted
    }

    if (!uiState.settings.isLoggedIn) {
        AuthScreen(
            uiState = uiState,
            onLogin = { email, password -> viewModel.login(email, password) },
            onSignup = { name, email, password -> viewModel.signup(name, email, password) },
            onContinueAsGuest = { viewModel.continueAsGuest() },
            onClearErrors = { viewModel.clearAuthMessages() }
        )
        return
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_scaffold"),
        topBar = {
            TopAppBar(
                title = {
                    if (uiState.selectedTab == 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("app_brand_header")
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_taskflow_logo),
                                contentDescription = "TaskFlow Logo",
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Row {
                                Text(
                                    text = "Task",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                                Text(
                                    text = "Flow",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    } else {
                        Text(
                            text = when (uiState.selectedTab) {
                                1 -> "Tasks & Lists"
                                2 -> "Categories"
                                else -> "Preferences"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                },
                actions = {
                    // Quick Dark / Light mode toggle
                    val isCurrentlyDark = when (uiState.settings.themeMode) {
                        "DARK" -> true
                        "LIGHT" -> false
                        else -> isSystemInDarkTheme()
                    }
                    IconButton(
                        onClick = {
                            val newMode = if (isCurrentlyDark) "LIGHT" else "DARK"
                            viewModel.updateSettings(uiState.settings.copy(themeMode = newMode))
                        },
                        modifier = Modifier.testTag("top_bar_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isCurrentlyDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isCurrentlyDark) "Switch to Light Mode" else "Switch to Dark Mode",
                            tint = if (isCurrentlyDark) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (overdueCount > 0 && uiState.selectedTab != 1) {
                        IconButton(
                            onClick = {
                                viewModel.selectTab(1)
                                viewModel.setFilterView(TaskFilterView.OVERDUE)
                            },
                            modifier = Modifier.testTag("top_bar_overdue_action")
                        ) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = PriorityHigh) {
                                        Text("$overdueCount", color = Color.White)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = "Overdue Tasks",
                                    tint = PriorityHigh
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier.testTag("bottom_nav_bar")
            ) {
                // Tab 0: Dashboard
                NavigationBarItem(
                    selected = uiState.selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    icon = {
                        Icon(imageVector = Icons.Default.SpaceDashboard, contentDescription = "Dashboard")
                    },
                    label = { Text("Dashboard", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_item_dashboard")
                )

                // Tab 1: Tasks
                NavigationBarItem(
                    selected = uiState.selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    icon = {
                        if (todayPendingCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = BrandOrange) {
                                        Text("$todayPendingCount", color = Color.White)
                                    }
                                }
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.List, contentDescription = "Tasks")
                            }
                        } else {
                            Icon(imageVector = Icons.AutoMirrored.Filled.List, contentDescription = "Tasks")
                        }
                    },
                    label = { Text("Tasks", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_item_tasks")
                )

                // Tab 2: Categories
                NavigationBarItem(
                    selected = uiState.selectedTab == 2,
                    onClick = { viewModel.selectTab(2) },
                    icon = {
                        Icon(imageVector = Icons.Default.Folder, contentDescription = "Categories")
                    },
                    label = { Text("Categories", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_item_categories")
                )

                // Tab 3: Settings
                NavigationBarItem(
                    selected = uiState.selectedTab == 3,
                    onClick = { viewModel.selectTab(3) },
                    icon = {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings")
                    },
                    label = { Text("Settings", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_item_settings")
                )
            }
        },
        floatingActionButton = {
            if (uiState.selectedTab != 3 && !uiState.isBulkMode) {
                FloatingActionButton(
                    onClick = { viewModel.openCreateTaskDialog() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    modifier = Modifier.testTag("main_fab_add_task")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.selectedTab) {
                0 -> DashboardScreen(
                    uiState = uiState,
                    onNavigateToTasks = { filter, catId ->
                        viewModel.selectTab(1)
                        viewModel.setFilterView(filter)
                        viewModel.selectCategoryFilter(catId)
                    },
                    onQuickAddTask = { viewModel.openCreateTaskDialog() },
                    onToggleTaskComplete = { viewModel.toggleTaskComplete(it) },
                    onTaskClick = { viewModel.openEditTaskDialog(it) },
                    onTaskLongClick = { viewModel.enterBulkMode(it) },
                    onToggleSubtask = { viewModel.toggleSubtask(it) },
                    onDeleteTask = { viewModel.deleteTask(it) },
                    onDismissNotificationBanner = { viewModel.dismissNotificationBanner() },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )

                1 -> TasksListScreen(
                    uiState = uiState,
                    onFilterViewChange = { viewModel.setFilterView(it) },
                    onCategoryFilterChange = { viewModel.selectCategoryFilter(it) },
                    onPriorityFilterChange = { viewModel.selectPriorityFilter(it) },
                    onStatusFilterChange = { viewModel.selectStatusFilter(it) },
                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                    onSortOptionChange = { viewModel.setSortOption(it) },
                    onToggleComplete = { viewModel.toggleTaskComplete(it) },
                    onCardClick = { viewModel.openEditTaskDialog(it) },
                    onLongClick = { viewModel.enterBulkMode(it) },
                    onToggleSubtask = { viewModel.toggleSubtask(it) },
                    onDeleteTask = { viewModel.deleteTask(it) },
                    onQuickAdd = { viewModel.openCreateTaskDialog() },
                    onToggleSelection = { viewModel.toggleTaskSelection(it) },
                    onSelectAll = { viewModel.selectAll(it) },
                    onBulkMarkComplete = { viewModel.bulkMarkComplete() },
                    onBulkDelete = { viewModel.bulkDeleteSelected() },
                    onBulkMove = { viewModel.bulkMoveSelected(it) },
                    onExitBulkMode = { viewModel.exitBulkMode() }
                )

                2 -> CategoriesScreen(
                    categories = uiState.categories,
                    allTasks = uiState.allTasks,
                    onAddCategory = { viewModel.openCreateCategoryDialog() },
                    onEditCategory = { viewModel.openEditCategoryDialog(it) },
                    onDeleteCategory = { viewModel.requestDeleteCategory(it) },
                    onReorder = { viewModel.reorderCategories(it) },
                    onCategoryClick = { catId ->
                        viewModel.selectTab(1)
                        viewModel.setFilterView(TaskFilterView.ALL)
                        viewModel.selectCategoryFilter(catId)
                    }
                )

                3 -> SettingsScreen(
                    settings = uiState.settings,
                    exportJsonText = uiState.exportJsonText,
                    importMessage = uiState.importMessage,
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onExportData = { viewModel.exportData() },
                    onClearExport = { viewModel.clearExportText() },
                    onImportData = { viewModel.importData(it) },
                    onClearImportMessage = { viewModel.clearImportMessage() },
                    onLogout = { viewModel.logout() }
                )
            }
        }
    }

    // Task Create / Edit Dialog
    if (uiState.isTaskDialogOpen) {
        TaskEditDialog(
            initialTask = uiState.editingTaskWithDetails,
            categories = uiState.categories,
            defaultCategoryId = uiState.defaultCategoryIdForNewTask,
            onDismiss = { viewModel.closeTaskDialog() },
            onSave = { task, subtasks, attachments ->
                viewModel.saveTask(task, subtasks, attachments)
            },
            onDelete = { task ->
                viewModel.deleteTask(task)
            }
        )
    }

    // Category Create / Edit Dialog
    if (uiState.isCategoryDialogOpen) {
        CategoryEditDialog(
            initialCategory = uiState.editingCategory,
            onDismiss = { viewModel.closeCategoryDialog() },
            onSave = { name, colorHex, iconName ->
                viewModel.saveCategory(name, colorHex, iconName)
            }
        )
    }

    // Category Delete / Move Tasks Confirmation Dialog
    val catToDelete = uiState.categoryToDeleteOrArchive
    if (catToDelete != null) {
        CategoryDeleteDialog(
            category = catToDelete,
            otherCategories = uiState.categories.filter { it.id != catToDelete.id },
            onDismiss = { viewModel.closeDeleteCategoryDialog() },
            onConfirmDelete = { targetCatId ->
                viewModel.confirmDeleteCategory(targetCatId)
            }
        )
    }
}
