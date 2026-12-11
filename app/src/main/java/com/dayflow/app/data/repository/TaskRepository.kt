package com.dayflow.app.data.repository

import androidx.room.withTransaction
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.data.local.DayflowDatabase
import com.dayflow.app.data.local.dao.ReminderDao
import com.dayflow.app.data.local.dao.SubtaskDao
import com.dayflow.app.data.local.dao.TaskDao
import com.dayflow.app.data.local.entity.ReminderEntity
import com.dayflow.app.data.local.entity.SubtaskEntity
import com.dayflow.app.data.local.entity.TaskEntity
import com.dayflow.app.domain.model.ReminderType
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import com.dayflow.app.notifications.ReminderScheduler
import com.dayflow.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

data class ReminderDraft(
    val type: ReminderType,
    val customDateTimeMillis: Long? = null,
    val isEnabled: Boolean = true
)

@Singleton
class TaskRepository @Inject constructor(
    private val database: DayflowDatabase,
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val reminderDao: ReminderDao,
    private val categoryRepository: CategoryRepository,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: WidgetUpdater
) {
    fun observeAllTasks(): Flow<List<TaskWithDetails>> = taskDao.observeAllTasksWithDetails()

    fun observeTasksForDate(date: LocalDate): Flow<List<TaskWithDetails>> = taskDao.observeTasksForDate(date)

    fun observeTasksInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<TaskWithDetails>> =
        taskDao.observeTasksInRange(startDate, endDate)

    fun observeTaskById(taskId: Long): Flow<TaskWithDetails?> = taskDao.observeTaskById(taskId)

    suspend fun getTaskWithDetails(taskId: Long): TaskWithDetails? = taskDao.getTaskWithDetailsById(taskId)

    suspend fun saveTask(
        task: TaskEntity,
        subtasks: List<String>,
        existingSubtasks: List<SubtaskEntity> = emptyList(),
        reminderDrafts: List<ReminderDraft>
    ): Long {
        categoryRepository.ensureDefaultCategories()
        val now = System.currentTimeMillis()
        val effectiveStatus = computeStatusForDate(task.status, task.scheduledDate)
        val normalizedTask = task.copy(
            title = task.title.trim(),
            description = task.description.trim(),
            status = effectiveStatus,
            updatedAt = now,
            completedAt = if (effectiveStatus == TaskStatus.COMPLETED) task.completedAt ?: now else null
        )

        if (task.id != 0L) {
            reminderScheduler.cancelRemindersForTask(task.id)
        }

        val savedId = database.withTransaction {
            val taskId = if (normalizedTask.id == 0L) {
                taskDao.insertTask(normalizedTask)
            } else {
                taskDao.updateTask(normalizedTask)
                normalizedTask.id
            }

            // Preserve completion state of matching subtask titles when editing
            val existingByTitle = existingSubtasks.associateBy { it.title }
            subtaskDao.deleteSubtasksForTask(taskId)
            val subtaskEntities = subtasks
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapIndexed { index, title ->
                    SubtaskEntity(
                        taskId = taskId,
                        title = title,
                        isCompleted = existingByTitle[title]?.isCompleted ?: false,
                        sortOrder = index
                    )
                }
            if (subtaskEntities.isNotEmpty()) {
                subtaskDao.insertSubtasks(subtaskEntities)
            }

            reminderDao.deleteRemindersForTask(taskId)
            val reminders = buildReminderEntities(
                taskId = taskId,
                scheduledDate = normalizedTask.scheduledDate,
                startTime = normalizedTask.startTime,
                drafts = reminderDrafts
            )
            if (reminders.isNotEmpty()) {
                reminderDao.insertReminders(reminders)
            }
            taskId
        }

        if (effectiveStatus != TaskStatus.COMPLETED && effectiveStatus != TaskStatus.CANCELLED) {
            reminderScheduler.scheduleRemindersForTask(savedId)
        }
        widgetUpdater.refreshAllWidgetsAsync()
        return savedId
    }

    suspend fun quickCreateTask(
        title: String,
        scheduledDate: LocalDate = LocalDate.now(),
        startTime: LocalTime? = null,
        categoryId: Long = 1L
    ): Long {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
        val task = TaskEntity(
            title = cleanTitle,
            scheduledDate = scheduledDate,
            startTime = startTime,
            categoryId = categoryId
        )
        val drafts = if (startTime != null) listOf(ReminderDraft(ReminderType.AT_START_TIME)) else emptyList()
        return saveTask(task = task, subtasks = emptyList(), reminderDrafts = drafts)
    }

    suspend fun setTaskStatus(taskId: Long, newStatus: TaskStatus) {
        val existing = taskDao.getTaskWithDetailsById(taskId) ?: return
        val now = System.currentTimeMillis()
        val updated = existing.task.copy(
            status = newStatus,
            updatedAt = now,
            completedAt = if (newStatus == TaskStatus.COMPLETED) now else null
        )

        var spawnedNextTaskId: Long? = null
        database.withTransaction {
            taskDao.updateTask(updated)
            if (newStatus == TaskStatus.COMPLETED && existing.task.status != TaskStatus.COMPLETED) {
                val nextDate = DateTimeUtils.computeNextOccurrence(
                    existing.task.scheduledDate,
                    existing.task.recurrenceRule
                )
                if (nextDate != null) {
                    val nextTask = existing.task.copy(
                        id = 0L,
                        scheduledDate = nextDate,
                        status = TaskStatus.PENDING,
                        createdAt = now,
                        updatedAt = now,
                        completedAt = null
                    )
                    val newId = taskDao.insertTask(nextTask)
                    if (existing.subtasks.isNotEmpty()) {
                        subtaskDao.insertSubtasks(
                            existing.subtasks.map {
                                it.copy(id = 0L, taskId = newId, isCompleted = false)
                            }
                        )
                    }
                    val nextDrafts = existing.reminders
                        .filter { it.reminderType != ReminderType.SNOOZED && it.reminderType != ReminderType.CUSTOM }
                        .map { ReminderDraft(it.reminderType, isEnabled = it.isEnabled) }
                    val nextReminders = buildReminderEntities(
                        taskId = newId,
                        scheduledDate = nextDate,
                        startTime = nextTask.startTime,
                        drafts = nextDrafts
                    )
                    if (nextReminders.isNotEmpty()) {
                        reminderDao.insertReminders(nextReminders)
                    }
                    spawnedNextTaskId = newId
                }
            }
        }

        if (newStatus == TaskStatus.COMPLETED || newStatus == TaskStatus.CANCELLED) {
            reminderScheduler.cancelRemindersForTask(taskId)
        } else {
            reminderScheduler.scheduleRemindersForTask(taskId)
        }
        spawnedNextTaskId?.let { reminderScheduler.scheduleRemindersForTask(it) }
        widgetUpdater.refreshAllWidgetsAsync()
    }

    suspend fun toggleTaskCompletion(taskId: Long) {
        val task = taskDao.getTaskById(taskId) ?: return
        val nextStatus = if (task.status == TaskStatus.COMPLETED) {
            if (task.scheduledDate.isBefore(LocalDate.now())) TaskStatus.OVERDUE else TaskStatus.PENDING
        } else {
            TaskStatus.COMPLETED
        }
        setTaskStatus(taskId, nextStatus)
    }

    suspend fun rescheduleTask(
        taskId: Long,
        newDate: LocalDate,
        newStartTime: LocalTime?,
        newEndTime: LocalTime?
    ) {
        val details = taskDao.getTaskWithDetailsById(taskId) ?: return
        val oldTask = details.task
        val now = System.currentTimeMillis()

        // Preserve completed/cancelled status history; update overdue/pending appropriately
        val newStatus = when (oldTask.status) {
            TaskStatus.COMPLETED, TaskStatus.CANCELLED -> oldTask.status
            else -> if (newDate.isBefore(LocalDate.now())) TaskStatus.OVERDUE else TaskStatus.PENDING
        }

        reminderScheduler.cancelRemindersForTask(taskId)

        val oldAnchorMillis = DateTimeUtils.toEpochMillis(
            oldTask.scheduledDate,
            oldTask.startTime ?: LocalTime.of(9, 0)
        )
        val newAnchorMillis = DateTimeUtils.toEpochMillis(
            newDate,
            newStartTime ?: LocalTime.of(9, 0)
        )
        val deltaMillis = newAnchorMillis - oldAnchorMillis

        database.withTransaction {
            taskDao.updateTask(
                oldTask.copy(
                    scheduledDate = newDate,
                    startTime = newStartTime,
                    endTime = newEndTime,
                    status = newStatus,
                    updatedAt = now
                )
            )

            if (details.reminders.isNotEmpty()) {
                reminderDao.deleteRemindersForTask(taskId)
                val updatedReminders = details.reminders.mapIndexed { index, oldReminder ->
                    val recalculatedMillis = when (oldReminder.reminderType) {
                        ReminderType.CUSTOM, ReminderType.SNOOZED -> oldReminder.reminderDateTime + deltaMillis
                        else -> newAnchorMillis - Duration.ofMinutes(oldReminder.reminderType.offsetMinutes).toMillis()
                    }
                    ReminderEntity(
                        taskId = taskId,
                        reminderDateTime = recalculatedMillis,
                        reminderType = oldReminder.reminderType,
                        isEnabled = oldReminder.isEnabled,
                        notificationId = generateNotificationId(taskId, index),
                        hasFired = recalculatedMillis <= now
                    )
                }
                reminderDao.insertReminders(updatedReminders)
            }
        }

        if (newStatus != TaskStatus.COMPLETED && newStatus != TaskStatus.CANCELLED) {
            reminderScheduler.scheduleRemindersForTask(taskId)
        }
        widgetUpdater.refreshAllWidgetsAsync()
    }

    suspend fun duplicateTask(taskId: Long): Long? {
        val original = taskDao.getTaskWithDetailsById(taskId) ?: return null
        val copiedTask = original.task.copy(
            id = 0L,
            title = "${original.task.title} (Copy)",
            status = if (original.task.scheduledDate.isBefore(LocalDate.now())) TaskStatus.PENDING else original.task.status,
            scheduledDate = if (original.task.scheduledDate.isBefore(LocalDate.now())) LocalDate.now() else original.task.scheduledDate,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            completedAt = null
        )
        val drafts = original.reminders
            .filter { it.reminderType != ReminderType.SNOOZED }
            .map { ReminderDraft(it.reminderType, it.reminderDateTime, it.isEnabled) }
        return saveTask(
            task = copiedTask,
            subtasks = original.subtasks.map { it.title },
            reminderDrafts = drafts
        )
    }

    suspend fun deleteTask(taskId: Long) {
        reminderScheduler.cancelRemindersForTask(taskId)
        taskDao.deleteTaskById(taskId)
        widgetUpdater.refreshAllWidgetsAsync()
    }

    suspend fun toggleSubtask(subtaskId: Long, isCompleted: Boolean) {
        subtaskDao.setSubtaskCompleted(subtaskId, isCompleted)
        widgetUpdater.refreshAllWidgetsAsync()
    }

    suspend fun syncOverdueTasks(today: LocalDate = LocalDate.now()): Int {
        val pastIncomplete = taskDao.getPastIncompleteTasks(today)
        val idsToMark = pastIncomplete
            .filter { it.status == TaskStatus.PENDING || it.status == TaskStatus.ONGOING }
            .map { it.id }
        if (idsToMark.isNotEmpty()) {
            taskDao.updateStatusForIds(idsToMark, TaskStatus.OVERDUE, System.currentTimeMillis())
            widgetUpdater.refreshAllWidgetsAsync()
        }
        return idsToMark.size
    }

    suspend fun rescheduleAllOverdueToToday(): Int {
        val today = LocalDate.now()
        val pastIncomplete = taskDao.getPastIncompleteTasks(today)
        pastIncomplete.forEach { task ->
            rescheduleTask(
                taskId = task.id,
                newDate = today,
                newStartTime = task.startTime,
                newEndTime = task.endTime
            )
        }
        return pastIncomplete.size
    }

    suspend fun scheduleSnooze(taskId: Long, snoozeMinutes: Long = 15L) {
        val now = System.currentTimeMillis()
        val snoozeTime = now + Duration.ofMinutes(snoozeMinutes).toMillis()
        val existing = reminderDao.getRemindersForTask(taskId)
        val nextIndex = (existing.size + 10).coerceAtLeast(10)
        val notificationId = generateNotificationId(taskId, nextIndex) + ((now / 1000L) % 1000).toInt()
        val snoozeEntity = ReminderEntity(
            taskId = taskId,
            reminderDateTime = snoozeTime,
            reminderType = ReminderType.SNOOZED,
            isEnabled = true,
            notificationId = notificationId,
            hasFired = false
        )
        val insertedId = reminderDao.insertReminder(snoozeEntity)
        reminderScheduler.scheduleReminder(snoozeEntity.copy(id = insertedId))
    }

    private fun computeStatusForDate(requested: TaskStatus, date: LocalDate): TaskStatus {
        return when {
            requested == TaskStatus.COMPLETED || requested == TaskStatus.CANCELLED -> requested
            date.isBefore(LocalDate.now()) -> TaskStatus.OVERDUE
            requested == TaskStatus.OVERDUE && !date.isBefore(LocalDate.now()) -> TaskStatus.PENDING
            else -> requested
        }
    }

    private fun buildReminderEntities(
        taskId: Long,
        scheduledDate: LocalDate,
        startTime: LocalTime?,
        drafts: List<ReminderDraft>
    ): List<ReminderEntity> {
        val anchorTime = startTime ?: LocalTime.of(9, 0)
        val anchorMillis = DateTimeUtils.toEpochMillis(scheduledDate, anchorTime)
        val now = System.currentTimeMillis()
        return drafts.mapIndexedNotNull { index, draft ->
            val triggerMillis = when (draft.type) {
                ReminderType.CUSTOM, ReminderType.SNOOZED -> draft.customDateTimeMillis ?: return@mapIndexedNotNull null
                else -> anchorMillis - Duration.ofMinutes(draft.type.offsetMinutes).toMillis()
            }
            ReminderEntity(
                taskId = taskId,
                reminderDateTime = triggerMillis,
                reminderType = draft.type,
                isEnabled = draft.isEnabled,
                notificationId = generateNotificationId(taskId, index),
                hasFired = triggerMillis <= now
            )
        }
    }

    private fun generateNotificationId(taskId: Long, index: Int): Int {
        return ((taskId * 100L + index) % Int.MAX_VALUE).toInt().coerceAtLeast(1)
    }
}
