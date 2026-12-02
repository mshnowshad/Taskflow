package com.example.util

import com.example.data.model.ReminderLeadTime
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")

    fun todayUtcMidnightMillis(): Long {
        val local = Calendar.getInstance()
        return toUtcMidnightMillis(
            year = local.get(Calendar.YEAR),
            month = local.get(Calendar.MONTH),
            dayOfMonth = local.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun addDaysUtcMidnightMillis(daysFromToday: Int): Long {
        val local = Calendar.getInstance()
        local.add(Calendar.DAY_OF_YEAR, daysFromToday)
        return toUtcMidnightMillis(
            year = local.get(Calendar.YEAR),
            month = local.get(Calendar.MONTH),
            dayOfMonth = local.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun toUtcMidnightMillis(year: Int, month: Int, dayOfMonth: Int): Long {
        return Calendar.getInstance(utcTimeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun computeScheduledDateTimeLocalMillis(
        dueDateUtcMillis: Long?,
        dueHour: Int?,
        dueMinute: Int?
    ): Long? {
        if (dueDateUtcMillis == null || dueHour == null || dueMinute == null) return null
        val utcCal = Calendar.getInstance(utcTimeZone).apply {
            timeInMillis = dueDateUtcMillis
        }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, dueHour)
            set(Calendar.MINUTE, dueMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun computeReminderTriggerMillis(
        dueDateUtcMillis: Long?,
        dueHour: Int?,
        dueMinute: Int?,
        leadTime: ReminderLeadTime
    ): Long? {
        val scheduledMillis = computeScheduledDateTimeLocalMillis(dueDateUtcMillis, dueHour, dueMinute)
            ?: return null
        return scheduledMillis - (leadTime.minutesBefore * 60_000L)
    }

    /**
     * Returns (dueDateUtcMillis, hourOfDay, minute) ~15 minutes ahead of current local time
     * so newly enabled reminders don't silently default to an already-past hour.
     */
    fun defaultNextReminderDateTime(nowMillis: Long = System.currentTimeMillis()): Triple<Long, Int, Int> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis + 15 * 60_000L
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dateUtc = toUtcMidnightMillis(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH),
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        )
        return Triple(dateUtc, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    fun isOverdue(
        dueDateUtcMillis: Long?,
        isCompleted: Boolean,
        dueHour: Int? = null,
        dueMinute: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (dueDateUtcMillis == null || isCompleted) return false
        val scheduledMillis = computeScheduledDateTimeLocalMillis(dueDateUtcMillis, dueHour, dueMinute)
        return if (scheduledMillis != null) {
            scheduledMillis < nowMillis
        } else {
            dueDateUtcMillis < todayUtcMidnightMillis()
        }
    }

    fun isDueToday(dueDateUtcMillis: Long?): Boolean {
        if (dueDateUtcMillis == null) return false
        return dueDateUtcMillis == todayUtcMidnightMillis()
    }

    fun formatDueDate(dueDateUtcMillis: Long?): String {
        if (dueDateUtcMillis == null) return "No due date"
        val today = todayUtcMidnightMillis()
        val tomorrow = addDaysUtcMidnightMillis(1)
        val yesterday = addDaysUtcMidnightMillis(-1)
        return when (dueDateUtcMillis) {
            today -> "Today"
            tomorrow -> "Tomorrow"
            yesterday -> "Yesterday"
            else -> {
                val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).apply {
                    timeZone = utcTimeZone
                }
                formatter.format(Date(dueDateUtcMillis))
            }
        }
    }

    fun formatTime(hour: Int?, minute: Int?): String? {
        if (hour == null || minute == null) return null
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }
        val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
        return formatter.format(cal.time)
    }

    fun formatDueDateAndTime(dueDateUtcMillis: Long?, dueHour: Int?, dueMinute: Int?): String {
        val dateText = formatDueDate(dueDateUtcMillis)
        val timeText = formatTime(dueHour, dueMinute)
        return if (dueDateUtcMillis != null && timeText != null) {
            "$dateText • $timeText"
        } else {
            dateText
        }
    }

    fun formatCurrentHeaderDate(): String {
        val formatter = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
        return formatter.format(Date())
    }

    fun getTimeGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good Morning!"
            hour < 17 -> "Good Afternoon!"
            else -> "Good Evening!"
        }
    }
}
