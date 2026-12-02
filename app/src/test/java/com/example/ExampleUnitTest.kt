package com.example

import com.example.data.local.SettingsStorage
import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.data.model.AppDestination
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.data.model.TaskSortOrder
import com.example.data.model.TaskStatusFilter
import com.example.data.model.ThemePreference
import com.example.data.model.UserSettings
import com.example.data.repository.TaskRepository
import com.example.ui.TaskFlowViewModel
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExampleUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeTaskDao : TaskDao {
        private val items = MutableStateFlow<List<TaskEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAllTasks(): Flow<List<TaskEntity>> = items.asStateFlow()

        override suspend fun insertTask(task: TaskEntity): Long {
            val id = if (task.id == 0L) nextId++ else task.id
            val stored = task.copy(id = id)
            items.value = items.value.filterNot { it.id == id } + stored
            return id
        }

        override suspend fun updateTask(task: TaskEntity) {
            items.value = items.value.map { if (it.id == task.id) task else it }
        }

        override suspend fun setTaskCompleted(taskId: Long, completed: Boolean, updatedAt: Long) {
            items.value = items.value.map {
                if (it.id == taskId) it.copy(isCompleted = completed, updatedAtMillis = updatedAt) else it
            }
        }

        override suspend fun deleteTaskById(taskId: Long) {
            items.value = items.value.filterNot { it.id == taskId }
        }

        override suspend fun deleteAllCompleted() {
            items.value = items.value.filterNot { it.isCompleted }
        }
    }

    private class FakeSettingsStorage : SettingsStorage {
        private val state = MutableStateFlow(UserSettings())
        override val userSettings: Flow<UserSettings> = state.asStateFlow()

        override suspend fun updateUserName(name: String) {
            state.value = state.value.copy(userName = name)
        }

        override suspend fun updateThemePreference(theme: ThemePreference) {
            state.value = state.value.copy(themePreference = theme)
        }

        override suspend fun updateDefaultSortOrder(sortOrder: TaskSortOrder) {
            state.value = state.value.copy(defaultSortOrder = sortOrder)
        }
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun fullTaskCrudFilteringSortingAndStatsTest() = runTest(testDispatcher) {
        val repository = TaskRepository(FakeTaskDao(), FakeSettingsStorage())
        val viewModel = TaskFlowViewModel(repository)

        val collectorJob = backgroundScope.launch {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        // 1. Form validation: blank title rejected
        viewModel.openAddTaskModal()
        viewModel.onEditorTitleChange("   ")
        viewModel.saveTaskFromEditor()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.editorState.titleError)

        // 2. Add 3 tasks (overdue high, today medium, future low)
        val today = DateUtils.todayUtcMidnightMillis()
        val overdueDate = DateUtils.addDaysUtcMidnightMillis(-2)
        val nextWeek = DateUtils.addDaysUtcMidnightMillis(7)

        viewModel.onEditorTitleChange("Submit quarterly taxes")
        viewModel.onEditorDescriptionChange("Send PDF to accountant")
        viewModel.onEditorDueDateChange(overdueDate)
        viewModel.onEditorPriorityChange(TaskPriority.HIGH)
        viewModel.onEditorCategoryChange(TaskCategory.FINANCE)
        viewModel.saveTaskFromEditor()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.editorState.titleError)

        repository.createTask(
            title = "Team standup notes",
            description = "Sync with engineering",
            dueDateUtcMillis = today,
            priority = TaskPriority.MEDIUM,
            category = TaskCategory.WORK
        )
        repository.createTask(
            title = "Book dentist checkup",
            description = "Routine cleaning",
            dueDateUtcMillis = nextWeek,
            priority = TaskPriority.LOW,
            category = TaskCategory.HEALTH
        )
        advanceUntilIdle()

        // 3. Verify initial stats
        var state = viewModel.uiState.value
        assertEquals(3, state.stats.total)
        assertEquals(0, state.stats.completed)
        assertEquals(3, state.stats.pending)
        assertEquals(1, state.stats.overdue)
        assertEquals(1, state.stats.dueToday)

        // 4. Toggle completion and verify stats update dynamically
        val standup = state.visibleTasks.first { it.title == "Team standup notes" }
        viewModel.toggleTaskCompleted(standup)
        advanceUntilIdle()
        state = viewModel.uiState.value
        assertEquals(1, state.stats.completed)
        assertEquals(2, state.stats.pending)

        // 5. Filter by status & priority & search
        viewModel.setStatusFilter(TaskStatusFilter.PENDING)
        viewModel.setPriorityFilter(TaskPriority.HIGH)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.visibleTasks.size)
        assertEquals("Submit quarterly taxes", viewModel.uiState.value.visibleTasks.first().title)

        viewModel.clearAllFilters()
        viewModel.updateSearchQuery("dentist")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.visibleTasks.size)

        // 6. Destination switching (Today & Completed)
        viewModel.updateSearchQuery("")
        viewModel.selectDestination(AppDestination.COMPLETED)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.visibleTasks.size)
        assertEquals("Team standup notes", viewModel.uiState.value.visibleTasks.first().title)

        // 7. Edit & Delete task
        viewModel.selectDestination(AppDestination.DASHBOARD)
        advanceUntilIdle()
        val dentist = viewModel.uiState.value.visibleTasks.first { it.title == "Book dentist checkup" }
        viewModel.openEditTaskModal(dentist)
        viewModel.onEditorTitleChange("Book annual dentist checkup")
        viewModel.saveTaskFromEditor()
        advanceUntilIdle()
        assertEquals(
            1,
            viewModel.uiState.value.visibleTasks.count { it.title == "Book annual dentist checkup" }
        )

        val editedDentist = viewModel.uiState.value.visibleTasks.first { it.title == "Book annual dentist checkup" }
        viewModel.deleteTask(editedDentist)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.stats.total)

        collectorJob.cancel()
    }
}
