package com.dayflow.app.data.repository

import androidx.room.withTransaction
import com.dayflow.app.data.local.DayflowDatabase
import com.dayflow.app.data.local.dao.CategoryDao
import com.dayflow.app.data.local.dao.FocusSessionDao
import com.dayflow.app.data.local.dao.NoteDao
import com.dayflow.app.data.local.dao.ReminderDao
import com.dayflow.app.data.local.dao.SubtaskDao
import com.dayflow.app.data.local.dao.TaskDao
import com.dayflow.app.data.local.entity.CategoryEntity
import com.dayflow.app.data.local.entity.FocusSessionEntity
import com.dayflow.app.data.local.entity.NoteEntity
import com.dayflow.app.data.local.entity.ReminderEntity
import com.dayflow.app.data.local.entity.SubtaskEntity
import com.dayflow.app.data.local.entity.TaskEntity
import com.dayflow.app.data.preferences.UserPreferences
import com.dayflow.app.data.preferences.UserPreferencesDataStore
import com.dayflow.app.domain.model.FocusStatus
import com.dayflow.app.domain.model.RecurrenceRule
import com.dayflow.app.domain.model.ReminderType
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.notifications.ReminderScheduler
import com.dayflow.app.widget.WidgetUpdater
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupCategoryDto(
    val id: Long,
    val name: String,
    val colorHex: Long,
    val iconName: String,
    val isDefault: Boolean
)

@Serializable
data class BackupTaskDto(
    val id: Long,
    val title: String,
    val description: String,
    val scheduledDate: String,
    val startTime: String? = null,
    val endTime: String? = null,
    val status: TaskStatus,
    val priority: TaskPriority,
    val categoryId: Long,
    val recurrenceRule: RecurrenceRule? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long? = null
)

@Serializable
data class BackupSubtaskDto(
    val id: Long,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean,
    val sortOrder: Int
)

@Serializable
data class BackupReminderDto(
    val id: Long,
    val taskId: Long,
    val reminderDateTime: Long,
    val reminderType: ReminderType,
    val isEnabled: Boolean,
    val notificationId: Int,
    val hasFired: Boolean
)

@Serializable
data class BackupNoteDto(
    val id: Long,
    val title: String,
    val content: String,
    val category: String,
    val tags: String,
    val isPinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val linkedTaskId: Long? = null
)

@Serializable
data class BackupFocusSessionDto(
    val id: Long,
    val taskId: Long? = null,
    val taskTitleSnapshot: String,
    val startTime: Long,
    val endTime: Long? = null,
    val durationSeconds: Long,
    val targetDurationSeconds: Long,
    val status: FocusStatus
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val appName: String = "DAYFLOW",
    val exportedAt: Long = System.currentTimeMillis(),
    val preferences: UserPreferences = UserPreferences(),
    val categories: List<BackupCategoryDto> = emptyList(),
    val tasks: List<BackupTaskDto> = emptyList(),
    val subtasks: List<BackupSubtaskDto> = emptyList(),
    val reminders: List<BackupReminderDto> = emptyList(),
    val notes: List<BackupNoteDto> = emptyList(),
    val focusSessions: List<BackupFocusSessionDto> = emptyList()
)

data class RestoreSummary(
    val tasksImported: Int,
    val notesImported: Int,
    val focusSessionsImported: Int,
    val duplicatesSkipped: Int
)

@Singleton
class BackupRepository @Inject constructor(
    private val database: DayflowDatabase,
    private val categoryDao: CategoryDao,
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val reminderDao: ReminderDao,
    private val noteDao: NoteDao,
    private val focusSessionDao: FocusSessionDao,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: WidgetUpdater
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportBackupJson(): String {
        val categories = categoryDao.getAllCategories().map {
            BackupCategoryDto(it.id, it.name, it.colorHex, it.iconName, it.isDefault)
        }
        val tasks = taskDao.getAllTasks().map {
            BackupTaskDto(
                id = it.id,
                title = it.title,
                description = it.description,
                scheduledDate = it.scheduledDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                startTime = it.startTime?.format(DateTimeFormatter.ISO_LOCAL_TIME),
                endTime = it.endTime?.format(DateTimeFormatter.ISO_LOCAL_TIME),
                status = it.status,
                priority = it.priority,
                categoryId = it.categoryId,
                recurrenceRule = it.recurrenceRule,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt,
                completedAt = it.completedAt
            )
        }
        val subtasks = subtaskDao.getAllSubtasks().map {
            BackupSubtaskDto(it.id, it.taskId, it.title, it.isCompleted, it.sortOrder)
        }
        val reminders = reminderDao.getAllReminders().map {
            BackupReminderDto(
                it.id,
                it.taskId,
                it.reminderDateTime,
                it.reminderType,
                it.isEnabled,
                it.notificationId,
                it.hasFired
            )
        }
        val notes = noteDao.getAllNotes().map {
            BackupNoteDto(
                it.id,
                it.title,
                it.content,
                it.category,
                it.tags,
                it.isPinned,
                it.createdAt,
                it.updatedAt,
                it.linkedTaskId
            )
        }
        val focusSessions = focusSessionDao.getAllSessions().map {
            BackupFocusSessionDto(
                it.id,
                it.taskId,
                it.taskTitleSnapshot,
                it.startTime,
                it.endTime,
                it.durationSeconds,
                it.targetDurationSeconds,
                it.status
            )
        }
        val payload = BackupPayload(
            preferences = preferencesDataStore.getPreferences(),
            categories = categories,
            tasks = tasks,
            subtasks = subtasks,
            reminders = reminders,
            notes = notes,
            focusSessions = focusSessions
        )
        return json.encodeToString(payload)
    }

    fun validateBackupJson(rawJson: String): Result<BackupPayload> {
        return runCatching {
            val payload = json.decodeFromString<BackupPayload>(rawJson)
            require(payload.appName == "DAYFLOW") { "Invalid backup file: not a DAYFLOW export." }
            require(payload.schemaVersion in 1..1) { "Unsupported backup schema version: ${payload.schemaVersion}" }
            payload.tasks.forEach { task ->
                require(task.title.isNotBlank()) { "Backup contains an empty task title." }
                LocalDate.parse(task.scheduledDate, DateTimeFormatter.ISO_LOCAL_DATE)
                task.startTime?.let { LocalTime.parse(it, DateTimeFormatter.ISO_LOCAL_TIME) }
                task.endTime?.let { LocalTime.parse(it, DateTimeFormatter.ISO_LOCAL_TIME) }
            }
            payload
        }
    }

    suspend fun restoreFromBackup(payload: BackupPayload, replaceExisting: Boolean): RestoreSummary {
        var tasksImported = 0
        var notesImported = 0
        var focusImported = 0
        var duplicatesSkipped = 0

        if (replaceExisting) {
            taskDao.getAllTasks().forEach { reminderScheduler.cancelRemindersForTask(it.id) }
        }

        database.withTransaction {
            if (replaceExisting) {
                focusSessionDao.deleteAllSessions()
                noteDao.deleteAllNotes()
                taskDao.deleteAllTasks()
            }

            if (categoryDao.getCategoryCount() == 0) {
                categoryDao.insertCategories(DayflowDatabase.defaultCategories)
            }
            val existingCategories = categoryDao.getAllCategories().associateBy { it.name.lowercase() }
            val categoryIdMap = mutableMapOf<Long, Long>()
            payload.categories.forEach { dto ->
                val match = existingCategories[dto.name.lowercase()]
                if (match != null) {
                    categoryIdMap[dto.id] = match.id
                } else {
                    val insertedId = categoryDao.insertCategory(
                        CategoryEntity(
                            name = dto.name,
                            colorHex = dto.colorHex,
                            iconName = dto.iconName,
                            isDefault = dto.isDefault
                        )
                    )
                    categoryIdMap[dto.id] = insertedId
                }
            }

            val existingTasks = taskDao.getAllTasks()
            val existingTaskKeys = existingTasks.map {
                "${it.title.lowercase()}|${it.scheduledDate}|${it.createdAt}"
            }.toMutableSet()

            val taskIdMap = mutableMapOf<Long, Long>()
            payload.tasks.forEach { dto ->
                val parsedDate = LocalDate.parse(dto.scheduledDate, DateTimeFormatter.ISO_LOCAL_DATE)
                val key = "${dto.title.trim().lowercase()}|$parsedDate|${dto.createdAt}"
                if (!replaceExisting && key in existingTaskKeys) {
                    duplicatesSkipped++
                    return@forEach
                }
                existingTaskKeys.add(key)
                val mappedCategoryId = categoryIdMap[dto.categoryId] ?: 7L
                val newTaskId = taskDao.insertTask(
                    TaskEntity(
                        title = dto.title.trim(),
                        description = dto.description,
                        scheduledDate = parsedDate,
                        startTime = dto.startTime?.let { LocalTime.parse(it, DateTimeFormatter.ISO_LOCAL_TIME) },
                        endTime = dto.endTime?.let { LocalTime.parse(it, DateTimeFormatter.ISO_LOCAL_TIME) },
                        status = dto.status,
                        priority = dto.priority,
                        categoryId = mappedCategoryId,
                        recurrenceRule = dto.recurrenceRule,
                        createdAt = dto.createdAt,
                        updatedAt = dto.updatedAt,
                        completedAt = dto.completedAt
                    )
                )
                taskIdMap[dto.id] = newTaskId
                tasksImported++
            }

            val subtasksToInsert = payload.subtasks.mapNotNull { dto ->
                val mappedTaskId = taskIdMap[dto.taskId] ?: return@mapNotNull null
                SubtaskEntity(
                    taskId = mappedTaskId,
                    title = dto.title,
                    isCompleted = dto.isCompleted,
                    sortOrder = dto.sortOrder
                )
            }
            if (subtasksToInsert.isNotEmpty()) {
                subtaskDao.insertSubtasks(subtasksToInsert)
            }

            val existingNotificationIds = reminderDao.getAllReminders().map { it.notificationId }.toMutableSet()
            var notifSeed = (existingNotificationIds.maxOrNull() ?: 1000) + 1
            val remindersToInsert = payload.reminders.mapNotNull { dto ->
                val mappedTaskId = taskIdMap[dto.taskId] ?: return@mapNotNull null
                val notifId = if (dto.notificationId !in existingNotificationIds) {
                    existingNotificationIds.add(dto.notificationId)
                    dto.notificationId
                } else {
                    while (notifSeed in existingNotificationIds) notifSeed++
                    existingNotificationIds.add(notifSeed)
                    notifSeed++
                }
                ReminderEntity(
                    taskId = mappedTaskId,
                    reminderDateTime = dto.reminderDateTime,
                    reminderType = dto.reminderType,
                    isEnabled = dto.isEnabled,
                    notificationId = notifId,
                    hasFired = dto.hasFired
                )
            }
            if (remindersToInsert.isNotEmpty()) {
                reminderDao.insertReminders(remindersToInsert)
            }

            val existingNoteKeys = noteDao.getAllNotes().map {
                "${it.title.lowercase()}|${it.createdAt}"
            }.toMutableSet()
            payload.notes.forEach { dto ->
                val key = "${dto.title.trim().lowercase()}|${dto.createdAt}"
                if (!replaceExisting && key in existingNoteKeys) {
                    duplicatesSkipped++
                    return@forEach
                }
                existingNoteKeys.add(key)
                noteDao.insertNote(
                    NoteEntity(
                        title = dto.title,
                        content = dto.content,
                        category = dto.category,
                        tags = dto.tags,
                        isPinned = dto.isPinned,
                        createdAt = dto.createdAt,
                        updatedAt = dto.updatedAt,
                        linkedTaskId = dto.linkedTaskId?.let { taskIdMap[it] }
                    )
                )
                notesImported++
            }

            val existingSessionKeys = focusSessionDao.getAllSessions().map {
                "${it.startTime}|${it.taskTitleSnapshot}"
            }.toMutableSet()
            payload.focusSessions.forEach { dto ->
                val key = "${dto.startTime}|${dto.taskTitleSnapshot}"
                if (!replaceExisting && key in existingSessionKeys) {
                    duplicatesSkipped++
                    return@forEach
                }
                existingSessionKeys.add(key)
                focusSessionDao.insertSession(
                    FocusSessionEntity(
                        taskId = dto.taskId?.let { taskIdMap[it] },
                        taskTitleSnapshot = dto.taskTitleSnapshot,
                        startTime = dto.startTime,
                        endTime = dto.endTime,
                        durationSeconds = dto.durationSeconds,
                        targetDurationSeconds = dto.targetDurationSeconds,
                        status = dto.status
                    )
                )
                focusImported++
            }
        }

        preferencesDataStore.restorePreferences(payload.preferences)
        reminderScheduler.restoreAllFutureReminders()
        widgetUpdater.refreshAllWidgetsAsync()

        return RestoreSummary(
            tasksImported = tasksImported,
            notesImported = notesImported,
            focusSessionsImported = focusImported,
            duplicatesSkipped = duplicatesSkipped
        )
    }
}
