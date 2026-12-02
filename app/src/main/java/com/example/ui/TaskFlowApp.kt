package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Badge
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AppDestination
import com.example.data.model.TaskStats
import com.example.data.model.TaskStatusFilter
import com.example.ui.components.AlarmReliabilityCard
import com.example.ui.components.EmptyTasksState
import com.example.ui.components.StatsOverviewSection
import com.example.ui.components.TaskCard
import com.example.ui.components.TaskControlsBar
import com.example.ui.components.TaskEditorDialog
import com.example.ui.components.TaskFlowTopHeader
import com.example.ui.components.UpcomingTasksSection
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TaskFlowTheme
import kotlinx.coroutines.launch

@Composable
fun TaskFlowApp(viewModel: TaskFlowViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is TaskFlowEvent.TaskDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Deleted \"${event.task.title}\"",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreTask(event.task)
                    }
                }
                is TaskFlowEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short
                    )
                }
                is TaskFlowEvent.ReminderTriggered -> {
                    snackbarHostState.showSnackbar(
                        message = "Reminder: ${event.task.title}",
                        duration = SnackbarDuration.Long
                    )
                }
            }
        }
    }

    // Back gesture from secondary destinations returns to Dashboard
    BackHandler(enabled = uiState.destination != AppDestination.DASHBOARD) {
        viewModel.selectDestination(AppDestination.DASHBOARD)
    }

    TaskFlowTheme(themePreference = uiState.userSettings.themePreference) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val isExpanded = maxWidth >= 840.dp
            val isMedium = maxWidth in 600.dp..<840.dp
            val isCompact = maxWidth < 600.dp

            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

            if (isExpanded) {
                PermanentNavigationDrawer(
                    drawerContent = {
                        PermanentDrawerSheet(
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.width(256.dp)
                        ) {
                            SidebarDrawerContent(
                                currentDestination = uiState.destination,
                                stats = uiState.stats,
                                onSelectDestination = { viewModel.selectDestination(it) }
                            )
                        }
                    }
                ) {
                    TaskFlowScaffoldContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        isWideLayout = true,
                        showMenuButton = false,
                        showBottomNav = false,
                        onMenuClick = {}
                    )
                }
            } else if (isMedium) {
                Row(modifier = Modifier.fillMaxSize()) {
                    TaskFlowNavigationRail(
                        currentDestination = uiState.destination,
                        stats = uiState.stats,
                        onSelectDestination = { viewModel.selectDestination(it) }
                    )
                    TaskFlowScaffoldContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        isWideLayout = true,
                        showMenuButton = false,
                        showBottomNav = false,
                        onMenuClick = {}
                    )
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.width(280.dp)
                        ) {
                            SidebarDrawerContent(
                                currentDestination = uiState.destination,
                                stats = uiState.stats,
                                onSelectDestination = { dest ->
                                    viewModel.selectDestination(dest)
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }
                    }
                ) {
                    TaskFlowScaffoldContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        isWideLayout = false,
                        showMenuButton = isCompact,
                        showBottomNav = isCompact,
                        onMenuClick = { scope.launch { drawerState.open() } }
                    )
                }
            }

            TaskEditorDialog(
                editorState = uiState.editorState,
                onTitleChange = viewModel::onEditorTitleChange,
                onDescriptionChange = viewModel::onEditorDescriptionChange,
                onDueDateChange = viewModel::onEditorDueDateChange,
                onDueTimeChange = viewModel::onEditorDueTimeChange,
                onReminderToggle = viewModel::onEditorReminderToggle,
                onReminderLeadTimeChange = viewModel::onEditorReminderLeadTimeChange,
                onPriorityChange = viewModel::onEditorPriorityChange,
                onCategoryChange = viewModel::onEditorCategoryChange,
                onSave = viewModel::saveTaskFromEditor,
                onDismiss = viewModel::closeTaskModal
            )
        }
    }
}

@Composable
private fun TaskFlowScaffoldContent(
    uiState: TaskFlowUiState,
    viewModel: TaskFlowViewModel,
    snackbarHostState: SnackbarHostState,
    isWideLayout: Boolean,
    showMenuButton: Boolean,
    showBottomNav: Boolean,
    onMenuClick: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (uiState.destination != AppDestination.SETTINGS) {
                if (isWideLayout) {
                    ExtendedFloatingActionButton(
                        onClick = viewModel::openAddTaskModal,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null
                            )
                        },
                        text = { Text(stringResource(R.string.action_add_task)) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_task")
                    )
                } else {
                    FloatingActionButton(
                        onClick = viewModel::openAddTaskModal,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_task")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.action_add_task)
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (showBottomNav) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    AppDestination.entries.forEach { dest ->
                        val selected = uiState.destination == dest
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectDestination(dest) },
                            icon = {
                                Icon(
                                    imageVector = destinationIcon(dest, selected),
                                    contentDescription = dest.label
                                )
                            },
                            label = {
                                Text(
                                    text = dest.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("bottom_nav_${dest.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1040.dp),
                contentPadding = PaddingValues(
                    start = if (isWideLayout) 28.dp else 16.dp,
                    end = if (isWideLayout) 28.dp else 16.dp,
                    top = 16.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "header") {
                    TaskFlowTopHeader(
                        destination = uiState.destination,
                        userName = uiState.userSettings.userName,
                        searchQuery = uiState.searchQuery,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onProfileClick = { viewModel.selectDestination(AppDestination.SETTINGS) },
                        showMenuButton = showMenuButton,
                        onMenuClick = onMenuClick
                    )
                }

                if (uiState.destination == AppDestination.SETTINGS) {
                    item(key = "settings") {
                        SettingsScreen(
                            userSettings = uiState.userSettings,
                            stats = uiState.stats,
                            onSaveUserName = viewModel::updateUserName,
                            onSelectTheme = viewModel::updateThemePreference,
                            onSelectDefaultSort = viewModel::updateDefaultSortOrder,
                            onClearCompleted = viewModel::clearCompletedTasks,
                            onScheduleTestAlarm = viewModel::scheduleTestAlarm
                        )
                    }
                } else {
                    if (uiState.destination == AppDestination.DASHBOARD) {
                        item(key = "alarm_setup") {
                            AlarmReliabilityCard(
                                onScheduleTestAlarm = viewModel::scheduleTestAlarm,
                                compactWhenReady = true
                            )
                        }
                        item(key = "stats") {
                            StatsOverviewSection(
                                stats = uiState.stats,
                                activeStatusFilter = uiState.statusFilter,
                                onlyOverdue = uiState.onlyOverdue,
                                isWideLayout = isWideLayout,
                                onSelectStat = { status, overdue ->
                                    viewModel.applyQuickStatFilter(status, overdue)
                                }
                            )
                        }
                        item(key = "upcoming") {
                            UpcomingTasksSection(
                                upcomingTasks = uiState.upcomingTasks,
                                onTaskClick = viewModel::openEditTaskModal
                            )
                        }
                    }

                    item(key = "controls") {
                        TaskControlsBar(
                            destination = uiState.destination,
                            statusFilter = uiState.statusFilter,
                            priorityFilter = uiState.priorityFilter,
                            categoryFilter = uiState.categoryFilter,
                            sortOrder = uiState.activeSortOrder,
                            onlyOverdue = uiState.onlyOverdue,
                            onStatusFilterChange = viewModel::setStatusFilter,
                            onPriorityFilterChange = viewModel::setPriorityFilter,
                            onCategoryFilterChange = viewModel::setCategoryFilter,
                            onSortOrderChange = viewModel::setSortOrder,
                            onAddTaskClick = viewModel::openAddTaskModal,
                            onClearFilters = viewModel::clearAllFilters
                        )
                    }

                    if (uiState.visibleTasks.isEmpty() && !uiState.isLoading) {
                        item(key = "empty") {
                            val hasActiveFilters = uiState.searchQuery.isNotBlank() ||
                                uiState.priorityFilter != null ||
                                uiState.categoryFilter != null ||
                                uiState.onlyOverdue ||
                                (uiState.destination != AppDestination.COMPLETED &&
                                    uiState.statusFilter != TaskStatusFilter.ALL)

                            AnimatedVisibility(visible = true) {
                                EmptyTasksState(
                                    hasActiveFilters = hasActiveFilters,
                                    onAddTaskClick = viewModel::openAddTaskModal,
                                    onClearFilters = viewModel::clearAllFilters
                                )
                            }
                        }
                    } else {
                        items(
                            items = uiState.visibleTasks,
                            key = { it.id }
                        ) { task ->
                            TaskCard(
                                task = task,
                                onToggleComplete = { viewModel.toggleTaskCompleted(task) },
                                onEdit = { viewModel.openEditTaskModal(task) },
                                onDelete = { viewModel.deleteTask(task) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarDrawerContent(
    currentDestination: AppDestination,
    stats: TaskStats,
    onSelectDestination: (AppDestination) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // App Logo: TaskFlow
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_fg),
                contentDescription = "TaskFlow logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Personal Workspace",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        )

        AppDestination.entries.forEach { dest ->
            val selected = currentDestination == dest
            val badgeCount = when (dest) {
                AppDestination.MY_TASKS -> stats.pending
                AppDestination.TODAY -> stats.dueToday
                AppDestination.COMPLETED -> stats.completed
                else -> 0
            }
            NavigationDrawerItem(
                label = {
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                selected = selected,
                onClick = { onSelectDestination(dest) },
                icon = {
                    Icon(
                        imageVector = destinationIcon(dest, selected),
                        contentDescription = null
                    )
                },
                badge = if (badgeCount > 0) {
                    {
                        Badge(
                            containerColor = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        ) {
                            Text(badgeCount.toString())
                        }
                    }
                } else null,
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("sidebar_nav_${dest.name.lowercase()}")
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Task Summary",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${stats.pending} pending • ${stats.overdue} overdue",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TaskFlowNavigationRail(
    currentDestination: AppDestination,
    stats: TaskStats,
    onSelectDestination: (AppDestination) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        header = {
            Spacer(modifier = Modifier.height(8.dp))
            Image(
                painter = painterResource(id = R.drawable.img_launcher_fg),
                contentDescription = "TaskFlow logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    ) {
        AppDestination.entries.forEach { dest ->
            val selected = currentDestination == dest
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectDestination(dest) },
                icon = {
                    Icon(
                        imageVector = destinationIcon(dest, selected),
                        contentDescription = dest.label
                    )
                },
                label = { Text(dest.label, maxLines = 1) },
                modifier = Modifier.testTag("rail_nav_${dest.name.lowercase()}")
            )
        }
    }
}

private fun destinationIcon(destination: AppDestination, selected: Boolean): ImageVector {
    return when (destination) {
        AppDestination.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
        AppDestination.MY_TASKS -> Icons.Outlined.Assignment
        AppDestination.TODAY -> if (selected) Icons.Filled.Today else Icons.Outlined.Today
        AppDestination.COMPLETED -> if (selected) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle
        AppDestination.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    }
}
