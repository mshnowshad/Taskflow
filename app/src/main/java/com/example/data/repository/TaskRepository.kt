package com.example.data.repository

import com.example.data.local.SettingsStorage
import com.example.data.local.TaskDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.ReminderLeadTime
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.TaskSortOrder
import com.example.data.model.ThemePreference
import com.example.data.model.UserSettings
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TaskRepository(
    private val taskDao: TaskDao,
    private val settingsDataStore: SettingsStorage,
    private val reminderScheduler: ReminderScheduler? = null
) {
    val tasks: Flow<List<TaskItem>> = taskDao.observeAllTasks().map { list ->
        list.map { it.toDomain() }
    }

    val userSettings: Flow<UserSettings> = settingsDataStore.userSettings

    suspend fun getTaskById(taskId: Long): TaskItem? =
        taskDao.getTaskById(taskId)?.toDomain()

    suspend fun createTask(
        title: String,
        description: String,
        dueDateUtcMillis: Long?,
        dueHour: Int? = null,
        dueMinute: Int? = null,
        reminderEnabled: Boolean = false,
        reminderLeadTime: ReminderLeadTime = ReminderLeadTime.AT_TIME,
        priority: TaskPriority,
        category: TaskCategory
    ) {
        val now = System.currentTimeMillis()
        val task = TaskItem(
            title = title.trim(),
            description = description.trim(),
            dueDateUtcMillis = dueDateUtcMillis,
            dueHour = dueHour,
            dueMinute = dueMinute,
            reminderEnabled = reminderEnabled,
            reminderLeadTime = reminderLeadTime,
            lastNotifiedTriggerMillis = null,
            priority = priority,
            category = category,
            isCompleted = false,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val newId = taskDao.insertTask(task.toEntity())
        val savedTask = task.copy(id = newId)
        if (savedTask.reminderEnabled && !savedTask.isCompleted) {
            reminderScheduler?.scheduleReminder(savedTask)
        }
    }

    suspend fun updateTask(task: TaskItem) {
        val sanitized = task.copy(
            title = task.title.trim(),
            description = task.description.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
        taskDao.updateTask(sanitized.toEntity())
        if (sanitized.reminderEnabled && !sanitized.isCompleted) {
            reminderScheduler?.scheduleReminder(sanitized)
        } else {
            reminderScheduler?.cancelReminder(sanitized.id)
        }
    }

    suspend fun toggleCompleted(task: TaskItem) {
        val nextCompleted = !task.isCompleted
        taskDao.setTaskCompleted(
            taskId = task.id,
            completed = nextCompleted,
            updatedAt = System.currentTimeMillis()
        )
        if (nextCompleted) {
            reminderScheduler?.cancelReminder(task.id)
        } else {
            val reopened = task.copy(isCompleted = false)
            if (reopened.reminderEnabled) {
                reminderScheduler?.scheduleReminder(reopened)
            }
        }
    }

    suspend fun markReminderNotified(taskId: Long, triggerMillis: Long) {
        taskDao.markReminderNotified(taskId = taskId, triggerMillis = triggerMillis)
    }

    suspend fun deleteTask(taskId: Long) {
        reminderScheduler?.cancelReminder(taskId)
        taskDao.deleteTaskById(taskId)
    }

    suspend fun restoreTask(task: TaskItem) {
        val restoredId = taskDao.insertTask(task.toEntity())
        val restored = task.copy(id = restoredId)
        if (restored.reminderEnabled && !restored.isCompleted) {
            reminderScheduler?.scheduleReminder(restored)
        }
    }

    suspend fun clearCompletedTasks() {
        taskDao.deleteAllCompleted()
    }

    suspend fun rescheduleAllActiveReminders() {
        val activeTasks = taskDao.getActiveReminderTasks().map { it.toDomain() }
        reminderScheduler?.rescheduleAllActiveReminders(activeTasks)
    }

    fun hasNotificationPermission(): Boolean =
        reminderScheduler?.hasNotificationPermission() ?: false

    fun canScheduleExactAlarms(): Boolean =
        reminderScheduler?.canScheduleExactAlarms() ?: true

    fun isIgnoringBatteryOptimizations(): Boolean =
        reminderScheduler?.isIgnoringBatteryOptimizations() ?: true

    fun scheduleTestAlarm(delayMillis: Long = 10_000L): Long =
        reminderScheduler?.scheduleTestAlarm(delayMillis)
            ?: (System.currentTimeMillis() + delayMillis)

    suspend fun updateUserName(name: String) = settingsDataStore.updateUserName(name)

    suspend fun updateThemePreference(theme: ThemePreference) =
        settingsDataStore.updateThemePreference(theme)

    suspend fun updateDefaultSortOrder(sortOrder: TaskSortOrder) =
        settingsDataStore.updateDefaultSortOrder(sortOrder)
}
