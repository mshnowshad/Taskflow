package com.example.notifications

import com.example.data.model.TaskItem
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

interface ReminderScheduler {
    fun hasNotificationPermission(): Boolean
    fun canScheduleExactAlarms(): Boolean
    fun isIgnoringBatteryOptimizations(): Boolean
    fun scheduleReminder(task: TaskItem)
    fun cancelReminder(taskId: Long)
    fun rescheduleAllActiveReminders(tasks: List<TaskItem>)
    fun showReminderNotification(task: TaskItem, triggerMillis: Long, playInAppTone: Boolean)
    fun scheduleTestAlarm(delayMillis: Long = 10_000L): Long
}

object ReminderEventBus {
    private val _triggeredTasks = MutableSharedFlow<TaskItem>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val triggeredTasks: SharedFlow<TaskItem> = _triggeredTasks.asSharedFlow()

    fun emitTriggered(task: TaskItem) {
        _triggeredTasks.tryEmit(task)
    }
}
