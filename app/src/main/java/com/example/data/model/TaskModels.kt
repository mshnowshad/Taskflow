package com.example.data.model

enum class TaskPriority(val label: String, val weight: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3);

    companion object {
        fun fromString(value: String): TaskPriority =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}

enum class TaskCategory(val label: String) {
    WORK("Work"),
    PERSONAL("Personal"),
    HEALTH("Health"),
    FINANCE("Finance"),
    LEARNING("Learning"),
    ERRANDS("Errands");

    companion object {
        fun fromString(value: String): TaskCategory =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: PERSONAL
    }
}

enum class TaskStatusFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    COMPLETED("Completed")
}

enum class TaskSortOrder(val label: String) {
    DUE_DATE_ASC("Due Date (Earliest)"),
    DUE_DATE_DESC("Due Date (Latest)"),
    PRIORITY_DESC("Priority (High to Low)"),
    CREATED_DESC("Recently Added")
}

enum class ThemePreference(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

enum class AppDestination(val label: String) {
    DASHBOARD("Dashboard"),
    MY_TASKS("My Tasks"),
    TODAY("Today"),
    COMPLETED("Completed"),
    SETTINGS("Settings")
}

enum class ReminderLeadTime(val minutesBefore: Int, val label: String) {
    AT_TIME(0, "At task time"),
    FIVE_MINUTES(5, "5 minutes before"),
    TEN_MINUTES(10, "10 minutes before"),
    FIFTEEN_MINUTES(15, "15 minutes before"),
    THIRTY_MINUTES(30, "30 minutes before");

    companion object {
        fun fromMinutes(minutes: Int): ReminderLeadTime =
            entries.find { it.minutesBefore == minutes } ?: AT_TIME
    }
}

data class TaskItem(
    val id: Long = 0L,
    val title: String,
    val description: String,
    val dueDateUtcMillis: Long?,
    val dueHour: Int? = null,
    val dueMinute: Int? = null,
    val reminderEnabled: Boolean = false,
    val reminderLeadTime: ReminderLeadTime = ReminderLeadTime.AT_TIME,
    val lastNotifiedTriggerMillis: Long? = null,
    val priority: TaskPriority,
    val category: TaskCategory,
    val isCompleted: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class TaskStats(
    val total: Int = 0,
    val completed: Int = 0,
    val pending: Int = 0,
    val overdue: Int = 0,
    val dueToday: Int = 0
) {
    val completionProgress: Float
        get() = if (total == 0) 0f else completed.toFloat() / total.toFloat()
}

data class UserSettings(
    val userName: String = "Alex Morgan",
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val defaultSortOrder: TaskSortOrder = TaskSortOrder.DUE_DATE_ASC
)
