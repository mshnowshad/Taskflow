package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.TaskDatabase
import com.example.data.local.toDomain
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != null && intent.action != TaskReminderManager.ACTION_TASK_REMINDER) return
        val taskId = intent.getLongExtra(TaskReminderManager.EXTRA_TASK_ID, -1L)
        val expectedTriggerMillis = intent.getLongExtra(TaskReminderManager.EXTRA_TRIGGER_MILLIS, -1L)
        if (taskId <= 0L || expectedTriggerMillis <= 0L) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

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

                // Mark notified in Room before displaying so duplicate broadcasts cannot re-fire
                dao.markReminderNotified(taskId = task.id, triggerMillis = currentTrigger)
                val notifiedTask = task.copy(lastNotifiedTriggerMillis = currentTrigger)
                TaskReminderManager(appContext).showReminderNotification(
                    task = notifiedTask,
                    triggerMillis = currentTrigger,
                    playInAppTone = false
                )
                ReminderEventBus.emitTriggered(notifiedTask)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
