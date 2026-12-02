package com.example.util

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

    fun isOverdue(dueDateUtcMillis: Long?, isCompleted: Boolean): Boolean {
        if (dueDateUtcMillis == null || isCompleted) return false
        return dueDateUtcMillis < todayUtcMidnightMillis()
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
