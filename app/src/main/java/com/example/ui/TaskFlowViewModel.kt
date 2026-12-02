package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppDestination
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.TaskSortOrder
import com.example.data.model.TaskStats
import com.example.data.model.TaskStatusFilter
import com.example.data.model.ThemePreference
import com.example.data.model.UserSettings
import com.example.data.repository.TaskRepository
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskFilterState(
    val destination: AppDestination = AppDestination.DASHBOARD,
    val searchQuery: String = "",
    val statusFilter: TaskStatusFilter = TaskStatusFilter.ALL,
    val priorityFilter: TaskPriority? = null,
    val categoryFilter: TaskCategory? = null,
    val onlyOverdue: Boolean = false,
    val sortOrderOverride: TaskSortOrder? = null
)

data class TaskEditorState(
    val isVisible: Boolean = false,
    val editingTask: TaskItem? = null,
    val title: String = "",
    val description: String = "",
    val dueDateUtcMillis: Long? = DateUtils.todayUtcMidnightMillis(),
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val category: TaskCategory = TaskCategory.WORK,
    val titleError: String? = null
)

data class TaskFlowUiState(
    val destination: AppDestination = AppDestination.DASHBOARD,
    val searchQuery: String = "",
    val statusFilter: TaskStatusFilter = TaskStatusFilter.ALL,
    val priorityFilter: TaskPriority? = null,
    val categoryFilter: TaskCategory? = null,
    val onlyOverdue: Boolean = false,
    val activeSortOrder: TaskSortOrder = TaskSortOrder.DUE_DATE_ASC,
    val visibleTasks: List<TaskItem> = emptyList(),
    val stats: TaskStats = TaskStats(),
    val userSettings: UserSettings = UserSettings(),
    val editorState: TaskEditorState = TaskEditorState(),
    val isLoading: Boolean = true
)

sealed interface TaskFlowEvent {
    data class TaskDeleted(val task: TaskItem) : TaskFlowEvent
    data class ShowMessage(val message: String) : TaskFlowEvent
}

class TaskFlowViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(TaskFilterState())
    private val editorState = MutableStateFlow(TaskEditorState())

    private val _events = MutableSharedFlow<TaskFlowEvent>()
    val events: SharedFlow<TaskFlowEvent> = _events.asSharedFlow()

    val uiState: StateFlow<TaskFlowUiState> = combine(
        repository.tasks,
        repository.userSettings,
        filterState,
        editorState
    ) { allTasks, settings, filter, editor ->
        val stats = computeStats(allTasks)
        val sortOrder = filter.sortOrderOverride ?: settings.defaultSortOrder
        val filteredTasks = applyFiltersAndSort(
            tasks = allTasks,
            filter = filter,
            sortOrder = sortOrder
        )

        TaskFlowUiState(
            destination = filter.destination,
            searchQuery = filter.searchQuery,
            statusFilter = filter.statusFilter,
            priorityFilter = filter.priorityFilter,
            categoryFilter = filter.categoryFilter,
            onlyOverdue = filter.onlyOverdue,
            activeSortOrder = sortOrder,
            visibleTasks = filteredTasks,
            stats = stats,
            userSettings = settings,
            editorState = editor,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskFlowUiState()
    )

    private fun computeStats(tasks: List<TaskItem>): TaskStats {
        val total = tasks.size
        val completed = tasks.count { it.isCompleted }
        val pending = total - completed
        val overdue = tasks.count { DateUtils.isOverdue(it.dueDateUtcMillis, it.isCompleted) }
        val dueToday = tasks.count { !it.isCompleted && DateUtils.isDueToday(it.dueDateUtcMillis) }
        return TaskStats(
            total = total,
            completed = completed,
            pending = pending,
            overdue = overdue,
            dueToday = dueToday
        )
    }

    private fun applyFiltersAndSort(
        tasks: List<TaskItem>,
        filter: TaskFilterState,
        sortOrder: TaskSortOrder
    ): List<TaskItem> {
        val query = filter.searchQuery.trim().lowercase()
        val filtered = tasks.filter { task ->
            val matchesDestination = when (filter.destination) {
                AppDestination.DASHBOARD -> true
                AppDestination.MY_TASKS -> true
                AppDestination.TODAY -> {
                    DateUtils.isDueToday(task.dueDateUtcMillis) ||
                        DateUtils.isOverdue(task.dueDateUtcMillis, task.isCompleted)
                }
                AppDestination.COMPLETED -> task.isCompleted
                AppDestination.SETTINGS -> true
            }

            val matchesStatus = when (filter.destination) {
                AppDestination.COMPLETED -> task.isCompleted
                else -> when (filter.statusFilter) {
                    TaskStatusFilter.ALL -> true
                    TaskStatusFilter.PENDING -> !task.isCompleted
                    TaskStatusFilter.COMPLETED -> task.isCompleted
                }
            }

            val matchesOverdue = if (filter.onlyOverdue) {
                DateUtils.isOverdue(task.dueDateUtcMillis, task.isCompleted)
            } else {
                true
            }

            val matchesPriority = filter.priorityFilter == null || task.priority == filter.priorityFilter
            val matchesCategory = filter.categoryFilter == null || task.category == filter.categoryFilter

            val matchesQuery = query.isEmpty() ||
                task.title.lowercase().contains(query) ||
                task.description.lowercase().contains(query)

            matchesDestination && matchesStatus && matchesOverdue &&
                matchesPriority && matchesCategory && matchesQuery
        }

        val comparator = when (sortOrder) {
            TaskSortOrder.DUE_DATE_ASC -> compareBy<TaskItem>(
                { it.isCompleted },
                { it.dueDateUtcMillis ?: Long.MAX_VALUE },
                { -it.priority.weight }
            )
            TaskSortOrder.DUE_DATE_DESC -> compareBy<TaskItem>(
                { it.isCompleted },
                { -(it.dueDateUtcMillis ?: Long.MIN_VALUE) },
                { -it.priority.weight }
            )
            TaskSortOrder.PRIORITY_DESC -> compareBy<TaskItem>(
                { it.isCompleted },
                { -it.priority.weight },
                { it.dueDateUtcMillis ?: Long.MAX_VALUE }
            )
            TaskSortOrder.CREATED_DESC -> compareBy<TaskItem>(
                { it.isCompleted },
                { -it.createdAtMillis }
            )
        }

        return filtered.sortedWith(comparator)
    }

    fun selectDestination(destination: AppDestination) {
        filterState.update { current ->
            current.copy(
                destination = destination,
                onlyOverdue = false,
                statusFilter = when (destination) {
                    AppDestination.COMPLETED -> TaskStatusFilter.COMPLETED
                    AppDestination.DASHBOARD, AppDestination.MY_TASKS ->
                        if (current.destination == AppDestination.COMPLETED) TaskStatusFilter.ALL else current.statusFilter
                    else -> current.statusFilter
                }
            )
        }
    }

    fun applyQuickStatFilter(
        statusFilter: TaskStatusFilter,
        onlyOverdue: Boolean = false
    ) {
        filterState.update {
            it.copy(
                destination = if (it.destination == AppDestination.SETTINGS) AppDestination.DASHBOARD else it.destination,
                statusFilter = statusFilter,
                onlyOverdue = onlyOverdue
            )
        }
    }

    fun updateSearchQuery(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun setStatusFilter(status: TaskStatusFilter) {
        filterState.update { it.copy(statusFilter = status, onlyOverdue = false) }
    }

    fun setPriorityFilter(priority: TaskPriority?) {
        filterState.update { it.copy(priorityFilter = priority) }
    }

    fun setCategoryFilter(category: TaskCategory?) {
        filterState.update { it.copy(categoryFilter = category) }
    }

    fun setSortOrder(sortOrder: TaskSortOrder) {
        filterState.update { it.copy(sortOrderOverride = sortOrder) }
    }

    fun clearAllFilters() {
        filterState.update {
            it.copy(
                searchQuery = "",
                statusFilter = TaskStatusFilter.ALL,
                priorityFilter = null,
                categoryFilter = null,
                onlyOverdue = false
            )
        }
    }

    fun openAddTaskModal() {
        editorState.value = TaskEditorState(
            isVisible = true,
            editingTask = null,
            title = "",
            description = "",
            dueDateUtcMillis = DateUtils.todayUtcMidnightMillis(),
            priority = TaskPriority.MEDIUM,
            category = TaskCategory.WORK,
            titleError = null
        )
    }

    fun openEditTaskModal(task: TaskItem) {
        editorState.value = TaskEditorState(
            isVisible = true,
            editingTask = task,
            title = task.title,
            description = task.description,
            dueDateUtcMillis = task.dueDateUtcMillis,
            priority = task.priority,
            category = task.category,
            titleError = null
        )
    }

    fun closeTaskModal() {
        editorState.update { it.copy(isVisible = false, titleError = null) }
    }

    fun onEditorTitleChange(title: String) {
        editorState.update {
            it.copy(
                title = title,
                titleError = if (title.isNotBlank()) null else it.titleError
            )
        }
    }

    fun onEditorDescriptionChange(description: String) {
        editorState.update { it.copy(description = description) }
    }

    fun onEditorDueDateChange(dueDateUtcMillis: Long?) {
        editorState.update { it.copy(dueDateUtcMillis = dueDateUtcMillis) }
    }

    fun onEditorPriorityChange(priority: TaskPriority) {
        editorState.update { it.copy(priority = priority) }
    }

    fun onEditorCategoryChange(category: TaskCategory) {
        editorState.update { it.copy(category = category) }
    }

    fun saveTaskFromEditor() {
        val current = editorState.value
        val trimmedTitle = current.title.trim()
        if (trimmedTitle.isEmpty()) {
            editorState.update { it.copy(titleError = "Please enter a task title") }
            return
        }

        viewModelScope.launch {
            val existing = current.editingTask
            if (existing == null) {
                repository.createTask(
                    title = trimmedTitle,
                    description = current.description,
                    dueDateUtcMillis = current.dueDateUtcMillis,
                    priority = current.priority,
                    category = current.category
                )
                _events.emit(TaskFlowEvent.ShowMessage("Task added"))
            } else {
                repository.updateTask(
                    existing.copy(
                        title = trimmedTitle,
                        description = current.description,
                        dueDateUtcMillis = current.dueDateUtcMillis,
                        priority = current.priority,
                        category = current.category
                    )
                )
                _events.emit(TaskFlowEvent.ShowMessage("Task updated"))
            }
            editorState.update { it.copy(isVisible = false, titleError = null) }
        }
    }

    fun toggleTaskCompleted(task: TaskItem) {
        viewModelScope.launch {
            repository.toggleCompleted(task)
        }
    }

    fun deleteTask(task: TaskItem) {
        viewModelScope.launch {
            repository.deleteTask(task.id)
            _events.emit(TaskFlowEvent.TaskDeleted(task))
        }
    }

    fun restoreTask(task: TaskItem) {
        viewModelScope.launch {
            repository.restoreTask(task)
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.clearCompletedTasks()
            _events.emit(TaskFlowEvent.ShowMessage("Cleared completed tasks"))
        }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch {
            repository.updateUserName(name)
            _events.emit(TaskFlowEvent.ShowMessage("Profile name updated"))
        }
    }

    fun updateThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            repository.updateThemePreference(theme)
        }
    }

    fun updateDefaultSortOrder(sortOrder: TaskSortOrder) {
        viewModelScope.launch {
            repository.updateDefaultSortOrder(sortOrder)
            filterState.update { it.copy(sortOrderOverride = null) }
        }
    }

    class Factory(private val repository: TaskRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskFlowViewModel::class.java)) {
                return TaskFlowViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
