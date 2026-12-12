package com.dayflow.app.data.repository

import android.util.Log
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
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import com.dayflow.app.notifications.NotificationHelper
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

data class DeletedTaskSnapshot(
    val details: TaskWithDetails
)

@Singleton
class TaskRepository @Inject constructor(
    private val database: DayflowDatabase,
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val reminderDao: ReminderDao,
    private val categoryRepository: CategoryRepository,
    private val reminderScheduler: ReminderScheduler,
    private val notificationHelper: NotificationHelper,
    private val widgetUpdater: WidgetUpdater
) {
    fun observeAllTasks(): Flow<List<TaskWithDetails>> = taskDao.observeAllTasksWithDetails()

    fun observeTasksForDate(date: LocalDate): Flow<List<TaskWithDetails>> = taskDao.observeTasksForDate(date)

    fun observeTasksInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<TaskWithDetails>> =
        taskDao.observeTasksInRange(startDate, endDate)

    fun observeTaskById(taskId: Long): Flow<TaskWithDetails?> = taskDao.observeTaskById(taskId)

    fun observePendingReminderCount(): Flow<Int> =
        reminderDao.observePendingReminderCount(System.currentTimeMillis() - ReminderScheduler.GRACE_PAST_WINDOW_MS)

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
                drafts = reminderDrafts,
                nowMillis = now
            )
            if (reminders.isNotEmpty()) {
                reminderDao.insertReminders(reminders)
            }
            Log.i(
                ReminderScheduler.TAG,
                "Saved taskId=$taskId title='${normalizedTask.title}' remindersCreated=${reminders.size}"
            )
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

    suspend fun setTaskStatus(
        taskId: Long,
        newStatus: TaskStatus,
        syncWidgetNow: Boolean = false
    ) {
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
                        drafts = nextDrafts,
                        nowMillis = now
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
            existing.reminders.forEach { notificationHelper.cancelNotification(it.notificationId) }
        } else {
            reminderScheduler.scheduleRemindersForTask(taskId)
        }
        spawnedNextTaskId?.let { reminderScheduler.scheduleRemindersForTask(it) }

        if (syncWidgetNow) {
            widgetUpdater.refreshAllWidgets()
        } else {
            widgetUpdater.refreshAllWidgetsAsync()
        }
    }

    suspend fun toggleTaskCompletion(taskId: Long, syncWidgetNow: Boolean = false) {
        val task = taskDao.getTaskById(taskId) ?: return
        val nextStatus = if (task.status == TaskStatus.COMPLETED) {
            if (task.scheduledDate.isBefore(LocalDate.now())) TaskStatus.OVERDUE else TaskStatus.PENDING
        } else {
            TaskStatus.COMPLETED
        }
        setTaskStatus(taskId, nextStatus, syncWidgetNow = syncWidgetNow)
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
                        hasFired = isPastReminder(recalculatedMillis, now)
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
        deleteTaskWithSnapshot(taskId)
    }

    suspend fun deleteTaskWithSnapshot(taskId: Long): DeletedTaskSnapshot? {
        val snapshot = taskDao.getTaskWithDetailsById(taskId) ?: return null
        reminderScheduler.cancelRemindersForTask(taskId)
        snapshot.reminders.forEach { notificationHelper.cancelNotification(it.notificationId) }
        taskDao.deleteTaskById(taskId)
        widgetUpdater.refreshAllWidgetsAsync()
        Log.i(ReminderScheduler.TAG, "Deleted taskId=$taskId title='${snapshot.task.title}' remindersCancelled=${snapshot.reminders.size}")
        return DeletedTaskSnapshot(snapshot)
    }

    suspend fun restoreTask(snapshot: DeletedTaskSnapshot) {
        val details = snapshot.details
        val task = details.task
        if (taskDao.getTaskById(task.id) != null) return
        val now = System.currentTimeMillis()
        val restoredTask = task.copy(updatedAt = now)
        database.withTransaction {
            taskDao.insertTask(restoredTask)
            if (details.subtasks.isNotEmpty()) {
                subtaskDao.insertSubtasks(details.subtasks)
            }
            if (details.reminders.isNotEmpty()) {
                val restoredReminders = details.reminders.map { r ->
                    r.copy(hasFired = r.hasFired || isPastReminder(r.reminderDateTime, now))
                }
                reminderDao.insertReminders(restoredReminders)
            }
        }
        if (restoredTask.status != TaskStatus.COMPLETED && restoredTask.status != TaskStatus.CANCELLED) {
            reminderScheduler.scheduleRemindersForTask(restoredTask.id)
        }
        widgetUpdater.refreshAllWidgetsAsync()
        Log.i(ReminderScheduler.TAG, "Restored taskId=${restoredTask.id} title='${restoredTask.title}' reminders=${details.reminders.size}")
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
        val notificationId = nextDynamicNotificationId(reminderDao.getMaxNotificationId())
        val snoozeEntity = ReminderEntity(
            taskId = taskId,
            reminderDateTime = snoozeTime,
            reminderType = ReminderType.SNOOZED,
            isEnabled = true,
            notificationId = notificationId,
            hasFired = false
        )
        val insertedId = reminderDao.insertReminder(snoozeEntity)
        Log.i(ReminderScheduler.TAG, "Inserted snooze reminderId=$insertedId taskId=$taskId notifId=$notificationId")
        reminderScheduler.scheduleReminder(snoozeEntity.copy(id = insertedId))
    }

    suspend fun scheduleTestReminderInOneMinute(): Long {
        val triggerAt = System.currentTimeMillis() + 60_000L
        val targetDateTime = DateTimeUtils.toLocalDateTime(triggerAt)
        val task = TaskEntity(
            title = "DAYFLOW 1-Min Reminder Test",
            description = "Scheduled diagnostic alarm test",
            scheduledDate = targetDateTime.toLocalDate(),
            startTime = targetDateTime.toLocalTime().withSecond(0),
            priority = TaskPriority.HIGH,
            categoryId = 1L
        )
        saveTask(
            task = task,
            subtasks = emptyList(),
            reminderDrafts = listOf(
                ReminderDraft(
                    type = ReminderType.CUSTOM,
                    customDateTimeMillis = triggerAt,
                    isEnabled = true
                )
            )
        )
        return triggerAt
    }

    private fun computeStatusForDate(requested: TaskStatus, date: LocalDate): TaskStatus {
        return when {
            requested == TaskStatus.COMPLETED || requested == TaskStatus.CANCELLED -> requested
            date.isBefore(LocalDate.now()) -> TaskStatus.OVERDUE
            requested == TaskStatus.OVERDUE && !date.isBefore(LocalDate.now()) -> TaskStatus.PENDING
            else -> requested
        }
    }

    companion object {
        fun computeReminderTriggerMillis(
            scheduledDate: LocalDate,
            startTime: LocalTime?,
            draft: ReminderDraft
        ): Long? {
            return when (draft.type) {
                ReminderType.CUSTOM, ReminderType.SNOOZED -> draft.customDateTimeMillis
                else -> {
                    val anchorTime = startTime ?: LocalTime.of(9, 0)
                    val anchorMillis = DateTimeUtils.toEpochMillis(scheduledDate, anchorTime)
                    anchorMillis - Duration.ofMinutes(draft.type.offsetMinutes).toMillis()
                }
            }
        }

        fun isPastReminder(triggerMillis: Long, nowMillis: Long): Boolean {
            return triggerMillis < nowMillis - ReminderScheduler.GRACE_PAST_WINDOW_MS
        }

        fun buildReminderEntities(
            taskId: Long,
            scheduledDate: LocalDate,
            startTime: LocalTime?,
            drafts: List<ReminderDraft>,
            nowMillis: Long = System.currentTimeMillis()
        ): List<ReminderEntity> {
            return drafts.mapIndexedNotNull { index, draft ->
                val triggerMillis = computeReminderTriggerMillis(scheduledDate, startTime, draft)
                    ?: return@mapIndexedNotNull null
                ReminderEntity(
                    taskId = taskId,
                    reminderDateTime = triggerMillis,
                    reminderType = draft.type,
                    isEnabled = draft.isEnabled,
                    notificationId = generateNotificationId(taskId, index),
                    hasFired = isPastReminder(triggerMillis, nowMillis)
                )
            }
        }

        fun generateNotificationId(taskId: Long, index: Int): Int {
            return ((taskId * 10_000L + index) % 900_000_000L).toInt().coerceAtLeast(1)
        }

        fun nextDynamicNotificationId(currentMax: Int?): Int {
            val base = 1_000_000_000
            return maxOf(base, (currentMax ?: base) + 1)
        }
    }
}
