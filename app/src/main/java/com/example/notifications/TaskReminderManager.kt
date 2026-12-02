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
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.TaskItem
import com.example.util.DateUtils

class TaskReminderManager(private val context: Context) : ReminderScheduler {

    companion object {
        const val CHANNEL_ID = "taskflow_alarm_reminders_v2"
        private const val LEGACY_CHANNEL_ID = "taskflow_reminders"
        const val ACTION_TASK_REMINDER = "com.example.taskflow.ACTION_TASK_REMINDER"
        const val ACTION_TEST_REMINDER = "com.example.taskflow.ACTION_TEST_REMINDER"
        const val ACTION_SNOOZE_REMINDER = "com.example.taskflow.ACTION_SNOOZE_REMINDER"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TRIGGER_MILLIS = "extra_trigger_millis"
        const val EXTRA_OPEN_TASK_ID = "extra_open_task_id"
        const val EXTRA_SNOOZE_TITLE = "extra_snooze_title"
        const val EXTRA_SNOOZE_SUBTITLE = "extra_snooze_subtitle"
        const val EXTRA_SNOOZE_DESCRIPTION = "extra_snooze_description"
        const val EXTRA_SNOOZE_IS_TEST = "extra_snooze_is_test"
        private const val TEST_NOTIFICATION_ID = 999_001
        private const val SNOOZE_REQUEST_CODE_BASE = 777_000
        private const val SNOOZE_DURATION_MS = 5 * 60_000L
    }

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(LEGACY_CHANNEL_ID) != null) {
                manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
            }
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Task Alarms & Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled background task alarms and due alerts"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                setSound(soundUri, audioAttributes)
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun hasNotificationPermission(): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    override fun canScheduleExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    override fun isIgnoringBatteryOptimizations(): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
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

        if (task.lastNotifiedTriggerMillis == triggerMillis) return

        val now = System.currentTimeMillis()
        if (scheduledMillis <= now) return

        val alarmFireAtMillis = if (triggerMillis <= now) now + 500L else triggerMillis
        val pendingIntent = buildAlarmPendingIntent(task.id, triggerMillis)
        val showAppIntent = buildOpenTaskPendingIntent(task.id)
        scheduleSystemAlarm(alarmFireAtMillis, pendingIntent, showAppIntent)
    }

    override fun scheduleTestAlarm(delayMillis: Long): Long {
        val triggerAt = System.currentTimeMillis() + delayMillis.coerceAtLeast(3_000L)
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_TEST_REMINDER
            data = Uri.parse("taskflow://reminder/test")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TEST_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showAppIntent = buildOpenTaskPendingIntent(-1L)
        scheduleSystemAlarm(triggerAt, pendingIntent, showAppIntent)
        return triggerAt
    }

    fun scheduleSnoozeAlarm(
        taskId: Long,
        title: String,
        subtitle: String,
        description: String,
        isTest: Boolean
    ) {
        val triggerAt = System.currentTimeMillis() + SNOOZE_DURATION_MS
        val requestCode = SNOOZE_REQUEST_CODE_BASE + (if (taskId > 0L) taskId.toInt() else 0)
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE_REMINDER
            data = Uri.parse("taskflow://snooze/$taskId")
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_SNOOZE_TITLE, title)
            putExtra(EXTRA_SNOOZE_SUBTITLE, subtitle)
            putExtra(EXTRA_SNOOZE_DESCRIPTION, description)
            putExtra(EXTRA_SNOOZE_IS_TEST, isTest)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSystemAlarm(triggerAt, pendingIntent, buildOpenTaskPendingIntent(taskId))
    }

    private fun scheduleSystemAlarm(
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        showAppIntent: PendingIntent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (canScheduleExactAlarms()) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showAppIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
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
        val scheduledText = DateUtils.formatDueDateAndTime(
            task.dueDateUtcMillis,
            task.dueHour,
            task.dueMinute
        )
        val subtitle = "$scheduledText • ${task.reminderLeadTime.label}"
        triggerAlarmExperience(
            taskId = task.id,
            title = task.title,
            subtitle = subtitle,
            description = task.description,
            isTest = false
        )
    }

    fun showTestNotification() {
        triggerAlarmExperience(
            taskId = -1L,
            title = "TaskFlow Background Alarm Works!",
            subtitle = "Fired reliably from AlarmManager in the background",
            description = "Tap Dismiss to stop ringing or Snooze to test a 5-minute repeat.",
            isTest = true
        )
    }

    fun triggerAlarmExperience(
        taskId: Long,
        title: String,
        subtitle: String,
        description: String,
        isTest: Boolean
    ) {
        val startIntent = AlarmRingService.buildStartIntent(
            context = context,
            taskId = taskId,
            title = title,
            subtitle = subtitle,
            description = description,
            isTest = isTest
        )
        val startedService = try {
            ContextCompat.startForegroundService(context, startIntent)
            true
        } catch (_: Exception) {
            false
        }

        if (!startedService) {
            showFallbackAlarmNotification(
                taskId = taskId,
                title = title,
                subtitle = subtitle,
                description = description,
                isTest = isTest
            )
        }
    }

    private fun showFallbackAlarmNotification(
        taskId: Long,
        title: String,
        subtitle: String,
        description: String,
        isTest: Boolean
    ) {
        ensureNotificationChannel()
        if (!hasNotificationPermission()) return

        val info = ActiveAlarmInfo(
            taskId = taskId,
            title = title,
            subtitle = subtitle,
            description = description,
            isTest = isTest
        )
        val fullScreenIntent = AlarmActivity.createIntent(context, info)
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            if (taskId > 0L) taskId.toInt() else TEST_NOTIFICATION_ID,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle(if (isTest) title else "Alarm: $title")
            .setContentText(subtitle)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    if (description.isNotBlank()) "$subtitle\n$description" else subtitle
                )
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()

        val notificationId = if (taskId > 0L) taskId.toInt() else TEST_NOTIFICATION_ID
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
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

    private fun buildOpenTaskPendingIntent(taskId: Long): PendingIntent {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (taskId > 0L) {
                putExtra(EXTRA_OPEN_TASK_ID, taskId)
                data = Uri.parse("taskflow://task/$taskId")
            } else {
                data = Uri.parse("taskflow://home")
            }
        }
        val requestCode = if (taskId > 0L) taskId.toInt() else TEST_NOTIFICATION_ID
        return PendingIntent.getActivity(
            context,
            requestCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
