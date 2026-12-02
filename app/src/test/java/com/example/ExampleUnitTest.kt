package com.example

import com.example.data.local.SettingsStorage
import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.data.model.AppDestination
import com.example.data.model.ReminderLeadTime
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.TaskSortOrder
import com.example.data.model.TaskStatusFilter
import com.example.data.model.ThemePreference
import com.example.data.model.UserSettings
import com.example.data.repository.TaskRepository
import com.example.notifications.ReminderEventBus
import com.example.notifications.ReminderScheduler
import com.example.ui.TaskFlowEvent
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExampleUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeTaskDao : TaskDao {
        private val items = MutableStateFlow<List<TaskEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAllTasks(): Flow<List<TaskEntity>> = items.asStateFlow()

        override suspend fun getActiveReminderTasks(): List<TaskEntity> =
            items.value.filter { !it.isCompleted && it.reminderEnabled }

        override suspend fun getTaskById(taskId: Long): TaskEntity? =
            items.value.firstOrNull { it.id == taskId }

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

        override suspend fun markReminderNotified(taskId: Long, triggerMillis: Long) {
            items.value = items.value.map {
                if (it.id == taskId) it.copy(lastNotifiedTriggerMillis = triggerMillis) else it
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

    private class FakeReminderScheduler : ReminderScheduler {
        val scheduledTasks = mutableListOf<TaskItem>()
        val cancelledTaskIds = mutableListOf<Long>()
        val rescheduledBatches = mutableListOf<List<Long>>()
        val shownNotifications = mutableListOf<Pair<Long, Long>>()

        var testAlarmCount = 0

        override fun hasNotificationPermission(): Boolean = true

        override fun canScheduleExactAlarms(): Boolean = true

        override fun isIgnoringBatteryOptimizations(): Boolean = true

        override fun scheduleReminder(task: TaskItem) {
            scheduledTasks.add(task)
        }

        override fun cancelReminder(taskId: Long) {
            cancelledTaskIds.add(taskId)
        }

        override fun rescheduleAllActiveReminders(tasks: List<TaskItem>) {
            rescheduledBatches.add(tasks.map { it.id })
        }

        override fun showReminderNotification(task: TaskItem, triggerMillis: Long, playInAppTone: Boolean) {
            shownNotifications.add(task.id to triggerMillis)
        }

        override fun scheduleTestAlarm(delayMillis: Long): Long {
            testAlarmCount++
            return System.currentTimeMillis() + delayMillis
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
        val repository = TaskRepository(FakeTaskDao(), FakeSettingsStorage(), FakeReminderScheduler())
        val viewModel = TaskFlowViewModel(repository, rescheduleOnInit = false)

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

        // 2. Add 3 tasks (overdue high, today medium with missing time, future low)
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

        // 3. Verify initial stats & legacy task without time formatting
        var state = viewModel.uiState.value
        assertEquals(3, state.stats.total)
        assertEquals(0, state.stats.completed)
        assertEquals(3, state.stats.pending)
        assertEquals(1, state.stats.overdue)
        assertEquals(1, state.stats.dueToday)
        assertEquals("Today", DateUtils.formatDueDateAndTime(today, null, null))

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

        // 6. Destination switching (Completed)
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

    @Test
    fun backgroundAlarmSchedulingReschedulingCancellationAndEventsWork() = runTest(testDispatcher) {
        val fakeDao = FakeTaskDao()
        val fakeScheduler = FakeReminderScheduler()
        val repository = TaskRepository(fakeDao, FakeSettingsStorage(), fakeScheduler)
        val viewModel = TaskFlowViewModel(repository, rescheduleOnInit = false)

        val observedEvents = mutableListOf<TaskFlowEvent>()
        val uiJob = backgroundScope.launch { viewModel.uiState.collect() }
        val eventJob = backgroundScope.launch {
            viewModel.events.collect { observedEvents.add(it) }
        }
        advanceUntilIdle()

        // 1. Create scheduled task at 10:00 AM with 5 minutes before reminder
        val tomorrow = DateUtils.addDaysUtcMidnightMillis(1)
        viewModel.openAddTaskModal()
        viewModel.onEditorTitleChange("Study Mathematics")
        viewModel.onEditorDueDateChange(tomorrow)
        viewModel.onEditorDueTimeChange(10, 0)
        viewModel.onEditorReminderToggle(true)
        viewModel.onEditorReminderLeadTimeChange(ReminderLeadTime.FIVE_MINUTES)
        viewModel.saveTaskFromEditor()
        advanceUntilIdle()

        val savedTask = viewModel.uiState.value.visibleTasks.first()
        assertEquals(10, savedTask.dueHour)
        assertEquals(0, savedTask.dueMinute)
        assertTrue(savedTask.reminderEnabled)
        assertEquals(ReminderLeadTime.FIVE_MINUTES, savedTask.reminderLeadTime)
        assertEquals(1, fakeScheduler.scheduledTasks.size)
        assertEquals(savedTask.id, fakeScheduler.scheduledTasks.first().id)

        // Verify trigger calculation (10:00 AM - 5 min = 9:55 AM)
        val scheduledMillis = DateUtils.computeScheduledDateTimeLocalMillis(tomorrow, 10, 0)!!
        val triggerMillis = DateUtils.computeReminderTriggerMillis(
            tomorrow,
            10,
            0,
            ReminderLeadTime.FIVE_MINUTES
        )!!
        assertEquals(5 * 60_000L, scheduledMillis - triggerMillis)

        // 2. Simulate receiver marking notified and emitting event
        repository.markReminderNotified(savedTask.id, triggerMillis)
        ReminderEventBus.emitTriggered(savedTask.copy(lastNotifiedTriggerMillis = triggerMillis))
        testScheduler.runCurrent()
        assertTrue(
            "Expected ReminderTriggered for ${savedTask.id}, got $observedEvents",
            observedEvents.any { it is TaskFlowEvent.ReminderTriggered && it.task.id == savedTask.id }
        )
        assertEquals(triggerMillis, viewModel.uiState.value.visibleTasks.first().lastNotifiedTriggerMillis)

        // 3. Edit time to 2:30 PM -> resets lastNotifiedTriggerMillis and schedules updated time
        viewModel.openEditTaskModal(viewModel.uiState.value.visibleTasks.first())
        viewModel.onEditorDueTimeChange(14, 30)
        viewModel.saveTaskFromEditor()
        advanceUntilIdle()
        val updated = viewModel.uiState.value.visibleTasks.first()
        assertEquals(14, updated.dueHour)
        assertEquals(30, updated.dueMinute)
        assertNull(updated.lastNotifiedTriggerMillis)
        assertEquals(2, fakeScheduler.scheduledTasks.size)

        // 4. Reboot / Reschedule checks only active (uncompleted + reminderEnabled) tasks
        repository.createTask(
            title = "No Reminder Task",
            description = "",
            dueDateUtcMillis = tomorrow,
            dueHour = 16,
            dueMinute = 0,
            reminderEnabled = false,
            priority = TaskPriority.LOW,
            category = TaskCategory.PERSONAL
        )
        advanceUntilIdle()
        repository.rescheduleAllActiveReminders()
        advanceUntilIdle()
        assertEquals(listOf(savedTask.id), fakeScheduler.rescheduledBatches.last())

        // 5. Completing task cancels its reminder
        viewModel.toggleTaskCompleted(updated)
        advanceUntilIdle()
        assertTrue(fakeScheduler.cancelledTaskIds.contains(updated.id))

        // Uncompleting task reschedules its reminder
        viewModel.toggleTaskCompleted(viewModel.uiState.value.visibleTasks.first { it.id == updated.id })
        advanceUntilIdle()
        assertEquals(3, fakeScheduler.scheduledTasks.size)

        // 6. Disabling reminder cancels its alarm
        viewModel.openEditTaskModal(viewModel.uiState.value.visibleTasks.first { it.id == updated.id })
        viewModel.onEditorReminderToggle(false)
        viewModel.saveTaskFromEditor()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.visibleTasks.first { it.id == updated.id }.reminderEnabled)
        assertTrue(fakeScheduler.cancelledTaskIds.count { it == updated.id } >= 2)

        // 7. Deleting task cancels its alarm
        viewModel.deleteTask(viewModel.uiState.value.visibleTasks.first { it.id == updated.id })
        advanceUntilIdle()
        assertTrue(fakeScheduler.cancelledTaskIds.count { it == updated.id } >= 3)

        // 8. Test alarm scheduling triggers scheduler and emits feedback message
        viewModel.scheduleTestAlarm()
        advanceUntilIdle()
        assertEquals(1, fakeScheduler.testAlarmCount)

        uiJob.cancel()
        eventJob.cancel()
    }
}
