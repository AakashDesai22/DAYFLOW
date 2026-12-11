package com.dayflow.app.data.local

import androidx.room.TypeConverter
import com.dayflow.app.domain.model.FocusStatus
import com.dayflow.app.domain.model.RecurrenceRule
import com.dayflow.app.domain.model.ReminderType
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? = date?.format(DateTimeFormatter.ISO_LOCAL_DATE)

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }

    @TypeConverter
    fun fromLocalTime(time: LocalTime?): String? = time?.format(DateTimeFormatter.ISO_LOCAL_TIME)

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? = value?.let { LocalTime.parse(it, DateTimeFormatter.ISO_LOCAL_TIME) }

    @TypeConverter
    fun fromTaskStatus(status: TaskStatus): String = status.name

    @TypeConverter
    fun toTaskStatus(value: String): TaskStatus = runCatching { TaskStatus.valueOf(value) }.getOrDefault(TaskStatus.PENDING)

    @TypeConverter
    fun fromTaskPriority(priority: TaskPriority): String = priority.name

    @TypeConverter
    fun toTaskPriority(value: String): TaskPriority = runCatching { TaskPriority.valueOf(value) }.getOrDefault(TaskPriority.MEDIUM)

    @TypeConverter
    fun fromReminderType(type: ReminderType): String = type.name

    @TypeConverter
    fun toReminderType(value: String): ReminderType = runCatching { ReminderType.valueOf(value) }.getOrDefault(ReminderType.AT_START_TIME)

    @TypeConverter
    fun fromFocusStatus(status: FocusStatus): String = status.name

    @TypeConverter
    fun toFocusStatus(value: String): FocusStatus = runCatching { FocusStatus.valueOf(value) }.getOrDefault(FocusStatus.COMPLETED)

    @TypeConverter
    fun fromRecurrenceRule(rule: RecurrenceRule?): String? = rule?.let { json.encodeToString(it) }

    @TypeConverter
    fun toRecurrenceRule(value: String?): RecurrenceRule? = value?.let {
        runCatching { json.decodeFromString<RecurrenceRule>(it) }.getOrNull()
    }
}
