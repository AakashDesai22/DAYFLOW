package com.dayflow.app

import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.data.repository.ReminderDraft
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ReminderSchedulingTest {

    @Test
    fun buildReminderEntities_calculatesOffsetsAndPreservesMultipleReminders() {
        val date = LocalDate.of(2026, 12, 12)
        val startTime = LocalTime.of(10, 0)
        val anchorMillis = DateTimeUtils.toEpochMillis(date, startTime)
        val nowMillis = anchorMillis - 2 * 3_600_000L

        val drafts = listOf(
            ReminderDraft(ReminderType.AT_START_TIME),
            ReminderDraft(ReminderType.TEN_MIN_BEFORE),
            ReminderDraft(ReminderType.THIRTY_MIN_BEFORE),
            ReminderDraft(ReminderType.CUSTOM, customDateTimeMillis = anchorMillis + 900_000L)
        )

        val entities = TaskRepository.buildReminderEntities(
            taskId = 42L,
            scheduledDate = date,
            startTime = startTime,
            drafts = drafts,
            nowMillis = nowMillis
        )

        assertEquals(4, entities.size)
        assertEquals(anchorMillis, entities[0].reminderDateTime)
        assertEquals(anchorMillis - 10 * 60_000L, entities[1].reminderDateTime)
        assertEquals(anchorMillis - 30 * 60_000L, entities[2].reminderDateTime)
        assertEquals(anchorMillis + 900_000L, entities[3].reminderDateTime)
        assertTrue(entities.all { !it.hasFired && it.isEnabled })
        assertEquals(4, entities.map { it.notificationId }.toSet().size)
    }

    @Test
    fun buildReminderEntities_respectsGraceWindowAndMarksOldRemindersFired() {
        val date = LocalDate.of(2026, 12, 12)
        val startTime = LocalTime.of(10, 0)
        val anchorMillis = DateTimeUtils.toEpochMillis(date, startTime)

        // 20 seconds after start time -> inside 60s grace window, should NOT be marked fired
        val withinGraceNow = anchorMillis + 20_000L
        val withinGrace = TaskRepository.buildReminderEntities(
            taskId = 7L,
            scheduledDate = date,
            startTime = startTime,
            drafts = listOf(ReminderDraft(ReminderType.AT_START_TIME)),
            nowMillis = withinGraceNow
        )
        assertFalse(withinGrace.first().hasFired)

        // 5 minutes after start time -> past grace window, marked fired
        val pastGraceNow = anchorMillis + 5 * 60_000L
        val pastGrace = TaskRepository.buildReminderEntities(
            taskId = 7L,
            scheduledDate = date,
            startTime = startTime,
            drafts = listOf(ReminderDraft(ReminderType.AT_START_TIME)),
            nowMillis = pastGraceNow
        )
        assertTrue(pastGrace.first().hasFired)
    }

    @Test
    fun notificationIds_neverCollideAcrossTasksOrDynamicSnooze() {
        val task1Id0 = TaskRepository.generateNotificationId(1L, 0)
        val task1Id1 = TaskRepository.generateNotificationId(1L, 1)
        val task2Id0 = TaskRepository.generateNotificationId(2L, 0)
        val snoozeId = TaskRepository.nextDynamicNotificationId(task2Id0)
        val nextSnoozeId = TaskRepository.nextDynamicNotificationId(snoozeId)

        assertNotEquals(task1Id0, task1Id1)
        assertNotEquals(task1Id0, task2Id0)
        assertNotEquals(task2Id0, snoozeId)
        assertNotEquals(snoozeId, nextSnoozeId)
        assertTrue(snoozeId >= 1_000_000_000)
    }
}
