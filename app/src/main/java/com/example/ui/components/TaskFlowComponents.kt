package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppDestination
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.TaskSortOrder
import com.example.data.model.TaskStats
import com.example.data.model.TaskStatusFilter
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandAmberContainer
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldContainer
import com.example.ui.theme.BrandOnAmberContainer
import com.example.ui.theme.BrandOnEmeraldContainer
import com.example.ui.theme.BrandOnRoseContainer
import com.example.ui.theme.BrandRose
import com.example.ui.theme.BrandRoseContainer
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BrandTealContainer
import com.example.util.DateUtils

@Composable
fun TaskFlowTopHeader(
    destination: AppDestination,
    userName: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onProfileClick: () -> Unit,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = remember { DateUtils.getTimeGreeting() }
    val currentDate = remember { DateUtils.formatCurrentHeaderDate() }
    val firstName = userName.trim().substringBefore(" ").ifBlank { userName }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (showMenuButton) {
                    IconButton(
                        onClick = onMenuClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open navigation menu"
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Column {
                    Text(
                        text = if (destination == AppDestination.DASHBOARD) {
                            "$greeting"
                        } else {
                            destination.label
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (destination == AppDestination.DASHBOARD) {
                            "$currentDate • Welcome back, $firstName"
                        } else {
                            currentDate
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Profile chip
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onProfileClick)
                    .minimumInteractiveComponentSize()
                    .testTag("profile_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_profile_avatar),
                        contentDescription = "User profile avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = firstName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (destination != AppDestination.SETTINGS) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search tasks",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input")
            )
        }
    }
}

@Composable
fun StatsOverviewSection(
    stats: TaskStats,
    activeStatusFilter: TaskStatusFilter,
    onlyOverdue: Boolean,
    isWideLayout: Boolean,
    onSelectStat: (TaskStatusFilter, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = stats.completionProgress,
        animationSpec = spring(stiffness = 300f),
        label = "completionProgress"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isWideLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = stringResource(R.string.stat_total),
                    count = stats.total,
                    icon = Icons.Outlined.Assignment,
                    accentColor = MaterialTheme.colorScheme.primary,
                    containerTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    isSelected = activeStatusFilter == TaskStatusFilter.ALL && !onlyOverdue,
                    onClick = { onSelectStat(TaskStatusFilter.ALL, false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_card_total")
                )
                StatCard(
                    title = stringResource(R.string.stat_completed),
                    count = stats.completed,
                    icon = Icons.Default.CheckCircle,
                    accentColor = BrandEmerald,
                    containerTint = BrandEmeraldContainer.copy(alpha = 0.5f),
                    isSelected = activeStatusFilter == TaskStatusFilter.COMPLETED && !onlyOverdue,
                    onClick = { onSelectStat(TaskStatusFilter.COMPLETED, false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_card_completed")
                )
                StatCard(
                    title = stringResource(R.string.stat_pending),
                    count = stats.pending,
                    icon = Icons.Default.Schedule,
                    accentColor = BrandAmber,
                    containerTint = BrandAmberContainer.copy(alpha = 0.55f),
                    isSelected = activeStatusFilter == TaskStatusFilter.PENDING && !onlyOverdue,
                    onClick = { onSelectStat(TaskStatusFilter.PENDING, false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_card_pending")
                )
                StatCard(
                    title = stringResource(R.string.stat_overdue),
                    count = stats.overdue,
                    icon = Icons.Default.WarningAmber,
                    accentColor = BrandRose,
                    containerTint = BrandRoseContainer.copy(alpha = 0.55f),
                    isSelected = onlyOverdue,
                    onClick = { onSelectStat(TaskStatusFilter.PENDING, true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_card_overdue")
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = stringResource(R.string.stat_total),
                    count = stats.total,
                    icon = Icons.Outlined.Assignment,
                    accentColor = MaterialTheme.colorScheme.primary,
                    containerTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    isSelected = activeStatusFilter == TaskStatusFilter.ALL && !onlyOverdue,
                    onClick = { onSelectStat(TaskStatusFilter.ALL, false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_card_total")
                )
                StatCard(
                    title = stringResource(R.string.stat_completed),
                    count = stats.completed,
                    icon = Icons.Default.CheckCircle,
                    accentColor = BrandEmerald,
                    containerTint = BrandEmeraldContainer.copy(alpha = 0.5f),
                    isSelected = activeStatusFilter == TaskStatusFilter.COMPLETED && !onlyOverdue,
                    onClick = { onSelectStat(TaskStatusFilter.COMPLETED, false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_card_completed")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = stringResource(R.string.stat_pending),
                    count = stats.pending,
                    icon = Icons.Default.Schedule,
                    accentColor = BrandAmber,
                    containerTint = BrandAmberContainer.copy(alpha = 0.55f),
                    isSelected = activeStatusFilter == TaskStatusFilter.PENDING && !onlyOverdue,
                    onClick = { onSelectStat(TaskStatusFilter.PENDING, false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_card_pending")
                )
                StatCard(
                    title = stringResource(R.string.stat_overdue),
                    count = stats.overdue,
                    icon = Icons.Default.WarningAmber,
                    accentColor = BrandRose,
                    containerTint = BrandRoseContainer.copy(alpha = 0.55f),
                    isSelected = onlyOverdue,
                    onClick = { onSelectStat(TaskStatusFilter.PENDING, true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_card_overdue")
                )
            }
        }

        // Daily completion progress banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Overall Completion",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(animatedProgress * 100).toInt()}% (${stats.completed}/${stats.total})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = BrandTeal,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    count: Int,
    icon: ImageVector,
    accentColor: Color,
    containerTint: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accentColor else MaterialTheme.colorScheme.outline,
        label = "statBorder"
    )
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 0.dp),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            containerTint.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun TaskControlsBar(
    destination: AppDestination,
    statusFilter: TaskStatusFilter,
    priorityFilter: TaskPriority?,
    categoryFilter: TaskCategory?,
    sortOrder: TaskSortOrder,
    onlyOverdue: Boolean,
    onStatusFilterChange: (TaskStatusFilter) -> Unit,
    onPriorityFilterChange: (TaskPriority?) -> Unit,
    onCategoryFilterChange: (TaskCategory?) -> Unit,
    onSortOrderChange: (TaskSortOrder) -> Unit,
    onAddTaskClick: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    var priorityMenuExpanded by remember { mutableStateOf(false) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        onlyOverdue -> "Overdue Tasks"
                        destination == AppDestination.TODAY -> "Today's Focus"
                        destination == AppDestination.COMPLETED -> "Completed Archive"
                        else -> "Your Tasks"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (onlyOverdue || priorityFilter != null || categoryFilter != null) {
                    Text(
                        text = "Filtered view active",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Button(
                onClick = onAddTaskClick,
                shape = RoundedCornerShape(14.dp),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_task_header_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.action_add_task))
            }
        }

        // Status Chips + Dropdown filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (destination != AppDestination.COMPLETED) {
                TaskStatusFilter.entries.forEach { status ->
                    val selected = statusFilter == status && !onlyOverdue
                    FilterChip(
                        selected = selected,
                        onClick = { onStatusFilterChange(status) },
                        label = { Text(status.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("filter_status_${status.name.lowercase()}")
                    )
                }
            }

            // Priority Filter Dropdown
            Box {
                FilterChip(
                    selected = priorityFilter != null,
                    onClick = { priorityMenuExpanded = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(priorityFilter?.let { "Priority: ${it.label}" } ?: "Priority: All")
                    },
                    modifier = Modifier.testTag("filter_priority_button")
                )
                DropdownMenu(
                    expanded = priorityMenuExpanded,
                    onDismissRequest = { priorityMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("All Priorities") },
                        onClick = {
                            onPriorityFilterChange(null)
                            priorityMenuExpanded = false
                        }
                    )
                    TaskPriority.entries.forEach { priority ->
                        DropdownMenuItem(
                            text = { Text(priority.label) },
                            onClick = {
                                onPriorityFilterChange(priority)
                                priorityMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // Category Filter Dropdown
            Box {
                FilterChip(
                    selected = categoryFilter != null,
                    onClick = { categoryMenuExpanded = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(categoryFilter?.label ?: "Category: All")
                    },
                    modifier = Modifier.testTag("filter_category_button")
                )
                DropdownMenu(
                    expanded = categoryMenuExpanded,
                    onDismissRequest = { categoryMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("All Categories") },
                        onClick = {
                            onCategoryFilterChange(null)
                            categoryMenuExpanded = false
                        }
                    )
                    TaskCategory.entries.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.label) },
                            onClick = {
                                onCategoryFilterChange(category)
                                categoryMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // Sort Dropdown
            Box {
                FilterChip(
                    selected = false,
                    onClick = { sortMenuExpanded = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(sortOrder.label) },
                    modifier = Modifier.testTag("sort_order_button")
                )
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    TaskSortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(order.label, modifier = Modifier.weight(1f))
                                    if (order == sortOrder) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSortOrderChange(order)
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }

            if (onlyOverdue || priorityFilter != null || categoryFilter != null || statusFilter != TaskStatusFilter.ALL) {
                OutlinedButton(
                    onClick = onClearFilters,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("clear_filters_button")
                ) {
                    Text("Reset")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskCard(
    task: TaskItem,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOverdue = DateUtils.isOverdue(
        dueDateUtcMillis = task.dueDateUtcMillis,
        isCompleted = task.isCompleted,
        dueHour = task.dueHour,
        dueMinute = task.dueMinute
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (task.isCompleted) 0.78f else 1f,
        label = "taskAlpha"
    )
    val borderColor = when {
        isOverdue -> BrandRose.copy(alpha = 0.45f)
        task.isCompleted -> MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outline
    }

    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (task.isCompleted) 0.dp else 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .testTag("task_card_${task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Custom 48dp touch-target checkbox
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleComplete)
                    .testTag("task_toggle_${task.id}"),
                contentAlignment = Alignment.Center
            ) {
                val checkBg by animateColorAsState(
                    targetValue = if (task.isCompleted) BrandTeal else Color.Transparent,
                    label = "checkBg"
                )
                val checkBorder by animateColorAsState(
                    targetValue = when {
                        task.isCompleted -> BrandTeal
                        isOverdue -> BrandRose
                        else -> MaterialTheme.colorScheme.primary
                    },
                    label = "checkBorder"
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(checkBg)
                        .border(2.dp, checkBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Mark task pending",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Priority Badge
                    val (prioBg, prioFg) = when (task.priority) {
                        TaskPriority.HIGH -> BrandRoseContainer to BrandOnRoseContainer
                        TaskPriority.MEDIUM -> BrandAmberContainer to BrandOnAmberContainer
                        TaskPriority.LOW -> BrandEmeraldContainer to BrandOnEmeraldContainer
                    }
                    BadgePill(
                        text = "${task.priority.label} Priority",
                        containerColor = prioBg,
                        contentColor = prioFg
                    )

                    // Category Badge
                    BadgePill(
                        text = task.category.label,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    // Due Date & Time Badge
                    val dueText = DateUtils.formatDueDateAndTime(
                        dueDateUtcMillis = task.dueDateUtcMillis,
                        dueHour = task.dueHour,
                        dueMinute = task.dueMinute
                    )
                    val dueBg = when {
                        isOverdue -> BrandRoseContainer
                        DateUtils.isDueToday(task.dueDateUtcMillis) && !task.isCompleted ->
                            MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val dueFg = when {
                        isOverdue -> BrandOnRoseContainer
                        DateUtils.isDueToday(task.dueDateUtcMillis) && !task.isCompleted ->
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    BadgePill(
                        text = if (isOverdue) "Overdue • $dueText" else dueText,
                        icon = Icons.Default.CalendarToday,
                        containerColor = dueBg,
                        contentColor = dueFg
                    )

                    // Reminder Badge (when enabled)
                    if (task.reminderEnabled && !task.isCompleted) {
                        val triggerMillis = DateUtils.computeReminderTriggerMillis(
                            task.dueDateUtcMillis,
                            task.dueHour,
                            task.dueMinute,
                            task.reminderLeadTime
                        )
                        val alreadyNotified = triggerMillis != null &&
                            task.lastNotifiedTriggerMillis == triggerMillis
                        BadgePill(
                            text = if (alreadyNotified) "Reminded" else task.reminderLeadTime.label,
                            icon = Icons.Default.NotificationsActive,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    // Status Pill
                    val statusLabel = when {
                        task.isCompleted -> "Completed"
                        isOverdue -> "Overdue"
                        else -> "Pending"
                    }
                    val statusBg = when {
                        task.isCompleted -> BrandTealContainer
                        isOverdue -> BrandRoseContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val statusFg = when {
                        task.isCompleted -> Color(0xFF064E47)
                        isOverdue -> BrandOnRoseContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    BadgePill(
                        text = statusLabel,
                        containerColor = statusBg,
                        contentColor = statusFg
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("task_edit_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit task",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("task_delete_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete task",
                        tint = BrandRose,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyTasksState(
    hasActiveFilters: Boolean,
    onAddTaskClick: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_tasks),
                contentDescription = "No tasks illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .widthIn(max = 240.dp)
                    .height(160.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(
                text = if (hasActiveFilters) "No matching tasks" else stringResource(R.string.empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (hasActiveFilters) {
                    "Try clearing your search or filters to see your other tasks."
                } else {
                    stringResource(R.string.empty_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (hasActiveFilters) {
                FilledTonalButton(
                    onClick = onClearFilters,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("empty_clear_filters_button")
                ) {
                    Text("Clear Filters")
                }
            } else {
                Button(
                    onClick = onAddTaskClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("empty_add_task_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_add_task))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpcomingTasksSection(
    upcomingTasks: List<TaskItem>,
    onTaskClick: (TaskItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("upcoming_tasks_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.EventAvailable,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Upcoming Tasks",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${upcomingTasks.size} scheduled",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (upcomingTasks.isEmpty()) {
                Text(
                    text = "No upcoming scheduled tasks yet. Set a due date and time when adding a task to see it here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    upcomingTasks.forEach { task ->
                        val dateText = DateUtils.formatDueDate(task.dueDateUtcMillis)
                        val timeText = DateUtils.formatTime(task.dueHour, task.dueMinute) ?: "All day"
                        val triggerMillis = DateUtils.computeReminderTriggerMillis(
                            task.dueDateUtcMillis,
                            task.dueHour,
                            task.dueMinute,
                            task.reminderLeadTime
                        )
                        val reminderStatus = when {
                            !task.reminderEnabled -> "Off"
                            triggerMillis != null && task.lastNotifiedTriggerMillis == triggerMillis ->
                                "Notified"
                            else -> task.reminderLeadTime.label
                        }

                        Surface(
                            onClick = { onTaskClick(task) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upcoming_task_item_${task.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarToday,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = dateText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.AccessTime,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = timeText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                BadgePill(
                                    text = reminderStatus,
                                    icon = if (task.reminderEnabled) {
                                        Icons.Default.NotificationsActive
                                    } else {
                                        Icons.Default.NotificationsOff
                                    },
                                    containerColor = if (task.reminderEnabled) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = if (task.reminderEnabled) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

