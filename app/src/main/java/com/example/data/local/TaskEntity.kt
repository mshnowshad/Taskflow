package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ReminderLeadTime
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val dueDateUtcMillis: Long?,
    val dueHour: Int? = null,
    val dueMinute: Int? = null,
    val reminderEnabled: Boolean = false,
    val reminderLeadMinutes: Int = 0,
    val lastNotifiedTriggerMillis: Long? = null,
    val priority: String,
    val category: String,
    val isCompleted: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

fun TaskEntity.toDomain(): TaskItem = TaskItem(
    id = id,
    title = title,
    description = description,
    dueDateUtcMillis = dueDateUtcMillis,
    dueHour = dueHour,
    dueMinute = dueMinute,
    reminderEnabled = reminderEnabled,
    reminderLeadTime = ReminderLeadTime.fromMinutes(reminderLeadMinutes),
    lastNotifiedTriggerMillis = lastNotifiedTriggerMillis,
    priority = TaskPriority.fromString(priority),
    category = TaskCategory.fromString(category),
    isCompleted = isCompleted,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun TaskItem.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    description = description,
    dueDateUtcMillis = dueDateUtcMillis,
    dueHour = dueHour,
    dueMinute = dueMinute,
    reminderEnabled = reminderEnabled,
    reminderLeadMinutes = reminderLeadTime.minutesBefore,
    lastNotifiedTriggerMillis = lastNotifiedTriggerMillis,
    priority = priority.name,
    category = category.name,
    isCompleted = isCompleted,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)
