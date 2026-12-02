package com.example.data.repository

import com.example.data.local.SettingsStorage
import com.example.data.local.TaskDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.TaskSortOrder
import com.example.data.model.ThemePreference
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TaskRepository(
    private val taskDao: TaskDao,
    private val settingsDataStore: SettingsStorage
) {
    val tasks: Flow<List<TaskItem>> = taskDao.observeAllTasks().map { list ->
        list.map { it.toDomain() }
    }

    val userSettings: Flow<UserSettings> = settingsDataStore.userSettings

    suspend fun createTask(
        title: String,
        description: String,
        dueDateUtcMillis: Long?,
        priority: TaskPriority,
        category: TaskCategory
    ) {
        val now = System.currentTimeMillis()
        val task = TaskItem(
            title = title.trim(),
            description = description.trim(),
            dueDateUtcMillis = dueDateUtcMillis,
            priority = priority,
            category = category,
            isCompleted = false,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        taskDao.insertTask(task.toEntity())
    }

    suspend fun updateTask(task: TaskItem) {
        taskDao.updateTask(
            task.copy(
                title = task.title.trim(),
                description = task.description.trim(),
                updatedAtMillis = System.currentTimeMillis()
            ).toEntity()
        )
    }

    suspend fun toggleCompleted(task: TaskItem) {
        taskDao.setTaskCompleted(
            taskId = task.id,
            completed = !task.isCompleted,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteTask(taskId: Long) {
        taskDao.deleteTaskById(taskId)
    }

    suspend fun restoreTask(task: TaskItem) {
        taskDao.insertTask(task.toEntity())
    }

    suspend fun clearCompletedTasks() {
        taskDao.deleteAllCompleted()
    }

    suspend fun updateUserName(name: String) = settingsDataStore.updateUserName(name)

    suspend fun updateThemePreference(theme: ThemePreference) =
        settingsDataStore.updateThemePreference(theme)

    suspend fun updateDefaultSortOrder(sortOrder: TaskSortOrder) =
        settingsDataStore.updateDefaultSortOrder(sortOrder)
}
