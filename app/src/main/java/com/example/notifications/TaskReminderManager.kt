package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.TaskItem
import com.example.util.DateUtils

class TaskReminderManager(private val context: Context) : ReminderScheduler {

    companion object {
        const val CHANNEL_ID = "taskflow_reminders"
        const val ACTION_TASK_REMINDER = "com.example.taskflow.ACTION_TASK_REMINDER"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TRIGGER_MILLIS = "extra_trigger_millis"
        const val EXTRA_OPEN_TASK_ID = "extra_open_task_id"
    }

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled task reminders and due alerts"
                enableVibration(true)
                setSound(soundUri, audioAttributes)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override fun canScheduleExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    override fun scheduleReminder(task: TaskItem) {
        cancelReminder(task.id)
        if (task.id <= 0L || task.isCompleted || !task.reminderEnabled) return

        val scheduledMillis = DateUtils.computeScheduledDateTimeLocalMillis(
            dueDateUtcMillis = task.dueDateUtcMillis,
            dueHour = task.dueHour,
            dueMinute = task.dueMinute
        ) ?: return

        val triggerMillis = DateUtils.computeReminderTriggerMillis(
            dueDateUtcMillis = task.dueDateUtcMillis,
            dueHour = task.dueHour,
            dueMinute = task.dueMinute,
            leadTime = task.reminderLeadTime
        ) ?: return

        // Prevent scheduling an already-notified trigger
        if (task.lastNotifiedTriggerMillis == triggerMillis) return

        val now = System.currentTimeMillis()
        // Do not schedule or re-trigger tasks whose actual scheduled time has already passed
        if (scheduledMillis <= now) return

        // If the lead-time reminder window just began (e.g., 15 min before a task due in 5 min),
        // schedule immediately while keeping triggerMillis as the deduplication key.
        val alarmFireAtMillis = if (triggerMillis <= now) now + 500L else triggerMillis

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(task.id, triggerMillis)

        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    alarmFireAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    alarmFireAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                alarmFireAtMillis,
                pendingIntent
            )
        }
    }

    override fun cancelReminder(taskId: Long) {
        if (taskId <= 0L) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = buildBaseAlarmIntent(taskId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    override fun rescheduleAllActiveReminders(tasks: List<TaskItem>) {
        tasks.forEach { task ->
            if (!task.isCompleted && task.reminderEnabled) {
                scheduleReminder(task)
            } else {
                cancelReminder(task.id)
            }
        }
    }

    override fun showReminderNotification(
        task: TaskItem,
        triggerMillis: Long,
        playInAppTone: Boolean
    ) {
        ensureNotificationChannel()
        if (!hasNotificationPermission()) return

        val scheduledText = DateUtils.formatDueDateAndTime(
            task.dueDateUtcMillis,
            task.dueHour,
            task.dueMinute
        )
        val subtitle = buildString {
            append(scheduledText)
            append(" • ")
            append(task.reminderLeadTime.label)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TASK_ID, task.id)
            data = Uri.parse("taskflow://task/${task.id}")
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            task.id.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle("Reminder: ${task.title}")
            .setContentText(subtitle)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    if (task.description.isNotBlank()) {
                        "$subtitle\n${task.description}"
                    } else {
                        subtitle
                    }
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(task.id.toInt(), notification)
        } catch (_: SecurityException) {
            // Permission revoked mid-flight
        }

        if (playInAppTone) {
            try {
                val ringtone = RingtoneManager.getRingtone(context, soundUri)
                ringtone?.play()
            } catch (_: Exception) {
                // Ignore audio playback failures on silent/headless devices
            }
        }
    }

    private fun buildBaseAlarmIntent(taskId: Long): Intent {
        return Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
            data = Uri.parse("taskflow://reminder/$taskId")
        }
    }

    private fun buildAlarmPendingIntent(taskId: Long, triggerMillis: Long): PendingIntent {
        val intent = buildBaseAlarmIntent(taskId).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TRIGGER_MILLIS, triggerMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
