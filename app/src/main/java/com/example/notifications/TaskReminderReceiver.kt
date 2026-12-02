package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.data.local.TaskDatabase
import com.example.data.local.toDomain
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val appContext = context.applicationContext

        if (action == TaskReminderManager.ACTION_TEST_REMINDER) {
            TaskReminderManager(appContext).showTestNotification()
            return
        }

        if (action == TaskReminderManager.ACTION_SNOOZE_REMINDER) {
            val taskId = intent.getLongExtra(TaskReminderManager.EXTRA_TASK_ID, -1L)
            val title = intent.getStringExtra(TaskReminderManager.EXTRA_SNOOZE_TITLE) ?: "Task Alarm"
            val subtitle = intent.getStringExtra(TaskReminderManager.EXTRA_SNOOZE_SUBTITLE) ?: "Snoozed alarm"
            val description = intent.getStringExtra(TaskReminderManager.EXTRA_SNOOZE_DESCRIPTION) ?: ""
            val isTest = intent.getBooleanExtra(TaskReminderManager.EXTRA_SNOOZE_IS_TEST, false)
            TaskReminderManager(appContext).triggerAlarmExperience(
                taskId = taskId,
                title = title,
                subtitle = "$subtitle (Snoozed)",
                description = description,
                isTest = isTest
            )
            return
        }

        if (action != null && action != TaskReminderManager.ACTION_TASK_REMINDER) return
        val taskId = intent.getLongExtra(TaskReminderManager.EXTRA_TASK_ID, -1L)
        val expectedTriggerMillis = intent.getLongExtra(TaskReminderManager.EXTRA_TRIGGER_MILLIS, -1L)
        if (taskId <= 0L || expectedTriggerMillis <= 0L) return

        val pendingResult = goAsync()
        val wakeLock = acquireShortWakeLock(appContext, "taskflow:reminder_lock", 10_000L)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = TaskDatabase.getInstance(appContext).taskDao()
                val entity = dao.getTaskById(taskId) ?: return@launch
                val task = entity.toDomain()

                if (task.isCompleted || !task.reminderEnabled) return@launch

                val currentTrigger = DateUtils.computeReminderTriggerMillis(
                    dueDateUtcMillis = task.dueDateUtcMillis,
                    dueHour = task.dueHour,
                    dueMinute = task.dueMinute,
                    leadTime = task.reminderLeadTime
                ) ?: return@launch

                // Deduplicate: only fire if trigger matches and hasn't already been notified
                if (currentTrigger != expectedTriggerMillis) return@launch
                if (task.lastNotifiedTriggerMillis == currentTrigger) return@launch

                // Mark notified in Room before triggering so duplicate broadcasts cannot re-fire
                dao.markReminderNotified(taskId = task.id, triggerMillis = currentTrigger)
                val notifiedTask = task.copy(lastNotifiedTriggerMillis = currentTrigger)
                TaskReminderManager(appContext).showReminderNotification(
                    task = notifiedTask,
                    triggerMillis = currentTrigger,
                    playInAppTone = false
                )
                ReminderEventBus.emitTriggered(notifiedTask)
            } finally {
                releaseWakeLockSafely(wakeLock)
                pendingResult.finish()
            }
        }
    }

    private fun acquireShortWakeLock(
        context: Context,
        tag: String,
        timeoutMs: Long
    ): PowerManager.WakeLock? {
        return try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, tag).apply {
                setReferenceCounted(false)
                acquire(timeoutMs)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun releaseWakeLockSafely(wakeLock: PowerManager.WakeLock?) {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock.release()
            }
        } catch (_: Exception) {
        }
    }
}
