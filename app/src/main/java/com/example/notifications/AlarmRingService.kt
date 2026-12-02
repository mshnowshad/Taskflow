package com.example.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveAlarmInfo(
    val taskId: Long,
    val title: String,
    val subtitle: String,
    val description: String,
    val isTest: Boolean
)

class AlarmRingService : Service() {

    companion object {
        const val CHANNEL_ALARM_ID = "taskflow_ringing_alarm_v1"
        const val ACTION_START_ALARM = "com.example.taskflow.ACTION_START_ALARM"
        const val ACTION_DISMISS_ALARM = "com.example.taskflow.ACTION_DISMISS_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.taskflow.ACTION_SNOOZE_ALARM"

        const val EXTRA_TASK_ID = "extra_alarm_task_id"
        const val EXTRA_TITLE = "extra_alarm_title"
        const val EXTRA_SUBTITLE = "extra_alarm_subtitle"
        const val EXTRA_DESCRIPTION = "extra_alarm_description"
        const val EXTRA_IS_TEST = "extra_alarm_is_test"

        private const val AUTO_STOP_DELAY_MS = 60_000L
        private const val FOREGROUND_NOTIFICATION_ID = 440_001

        private val _activeAlarm = MutableStateFlow<ActiveAlarmInfo?>(null)
        val activeAlarm: StateFlow<ActiveAlarmInfo?> = _activeAlarm.asStateFlow()

        fun buildStartIntent(
            context: Context,
            taskId: Long,
            title: String,
            subtitle: String,
            description: String,
            isTest: Boolean = false
        ): Intent {
            return Intent(context, AlarmRingService::class.java).apply {
                action = ACTION_START_ALARM
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_DESCRIPTION, description)
                putExtra(EXTRA_IS_TEST, isTest)
            }
        }

        fun buildDismissIntent(context: Context): Intent {
            return Intent(context, AlarmRingService::class.java).apply {
                action = ACTION_DISMISS_ALARM
            }
        }

        fun buildSnoozeIntent(
            context: Context,
            info: ActiveAlarmInfo
        ): Intent {
            return Intent(context, AlarmRingService::class.java).apply {
                action = ACTION_SNOOZE_ALARM
                putExtra(EXTRA_TASK_ID, info.taskId)
                putExtra(EXTRA_TITLE, info.title)
                putExtra(EXTRA_SUBTITLE, info.subtitle)
                putExtra(EXTRA_DESCRIPTION, info.description)
                putExtra(EXTRA_IS_TEST, info.isTest)
            }
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val autoStopRunnable = Runnable {
        stopAlarmSoundAndVibration()
        _activeAlarm.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISMISS_ALARM -> {
                mainHandler.removeCallbacks(autoStopRunnable)
                stopAlarmSoundAndVibration()
                _activeAlarm.value = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_SNOOZE_ALARM -> {
                mainHandler.removeCallbacks(autoStopRunnable)
                stopAlarmSoundAndVibration()
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Task Reminder"
                val subtitle = intent.getStringExtra(EXTRA_SUBTITLE) ?: ""
                val description = intent.getStringExtra(EXTRA_DESCRIPTION) ?: ""
                val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)
                TaskReminderManager(applicationContext).scheduleSnoozeAlarm(
                    taskId = taskId,
                    title = title,
                    subtitle = subtitle,
                    description = description,
                    isTest = isTest
                )
                _activeAlarm.value = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START_ALARM -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Task Reminder"
                val subtitle = intent.getStringExtra(EXTRA_SUBTITLE) ?: "Scheduled alarm"
                val description = intent.getStringExtra(EXTRA_DESCRIPTION) ?: ""
                val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)

                val info = ActiveAlarmInfo(
                    taskId = taskId,
                    title = title,
                    subtitle = subtitle,
                    description = description,
                    isTest = isTest
                )
                _activeAlarm.value = info

                ensureAlarmChannel()
                val notification = buildOngoingAlarmNotification(this, info)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        FOREGROUND_NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(FOREGROUND_NOTIFICATION_ID, notification)
                }

                startAlarmSoundAndVibration()
                mainHandler.removeCallbacks(autoStopRunnable)
                mainHandler.postDelayed(autoStopRunnable, AUTO_STOP_DELAY_MS)
                return START_NOT_STICKY
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(autoStopRunnable)
        stopAlarmSoundAndVibration()
        _activeAlarm.value = null
        super.onDestroy()
    }

    private fun ensureAlarmChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ALARM_ID,
                "Ringing Task Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen ringing task alarms with dismiss and snooze"
                enableVibration(false) // Vibrator handled directly with alarm pattern
                setSound(null, null) // Sound handled by MediaPlayer with USAGE_ALARM
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildOngoingAlarmNotification(
        context: Context,
        info: ActiveAlarmInfo
    ): Notification {
        val fullScreenIntent = AlarmActivity.createIntent(context, info)
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            FOREGROUND_NOTIFICATION_ID,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissPendingIntent = PendingIntent.getService(
            context,
            FOREGROUND_NOTIFICATION_ID + 1,
            buildDismissIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePendingIntent = PendingIntent.getService(
            context,
            FOREGROUND_NOTIFICATION_ID + 2,
            buildSnoozeIntent(context, info),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ALARM_ID)
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle(if (info.isTest) "TaskFlow Alarm Test" else "Alarm: ${info.title}")
            .setContentText(info.subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, "Dismiss", dismissPendingIntent)
            .addAction(0, "Snooze 5 min", snoozePendingIntent)
            .build()
    }

    private fun startAlarmSoundAndVibration() {
        stopAlarmSoundAndVibration()

        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        if (alarmUri != null) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(applicationContext, alarmUri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
            } catch (_: Exception) {
                mediaPlayer = null
            }
        }

        try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0L, 650L, 450L, 650L, 450L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, 0)
            }
        } catch (_: Exception) {
            vibrator = null
        }
    }

    private fun stopAlarmSoundAndVibration() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }

        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        } finally {
            vibrator = null
        }
    }
}
