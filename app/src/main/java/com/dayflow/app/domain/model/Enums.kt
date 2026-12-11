package com.dayflow.app.domain.model

import kotlinx.serialization.Serializable

enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    ONGOING("Ongoing"),
    COMPLETED("Completed"),
    OVERDUE("Overdue"),
    CANCELLED("Cancelled")
}

enum class TaskPriority(val label: String, val weight: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    URGENT("Urgent", 4)
}

enum class RecurrenceType(val label: String) {
    NONE("Does not repeat"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    CUSTOM_DAYS("Custom days")
}

@Serializable
data class RecurrenceRule(
    val type: RecurrenceType = RecurrenceType.NONE,
    val interval: Int = 1,
    val daysOfWeek: List<Int> = emptyList(), // ISO-8601: 1=Monday .. 7=Sunday
    val endDateEpochDay: Long? = null
)

enum class ReminderType(val label: String, val offsetMinutes: Long) {
    AT_START_TIME("At start time", 0),
    TEN_MIN_BEFORE("10 min before", 10),
    THIRTY_MIN_BEFORE("30 min before", 30),
    ONE_HOUR_BEFORE("1 hour before", 60),
    CUSTOM("Custom time", -1),
    SNOOZED("Snoozed", -1)
}

enum class FocusStatus {
    RUNNING,
    PAUSED,
    COMPLETED,
    CANCELLED
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class TaskSortOption(val label: String) {
    TIME("Time"),
    PRIORITY("Priority"),
    CREATED_DATE("Created Date")
}
