package com.dayflow.app

import com.dayflow.app.data.local.Converters
import com.dayflow.app.data.repository.BackupPayload
import com.dayflow.app.data.repository.BackupTaskDto
import com.dayflow.app.domain.model.RecurrenceRule
import com.dayflow.app.domain.model.RecurrenceType
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ConvertersAndBackupTest {

    @Test
    fun converters_roundTripLocalDateTimeAndRecurrence() {
        val converters = Converters()
        val date = LocalDate.of(2026, 12, 11)
        val time = LocalTime.of(14, 30)
        val rule = RecurrenceRule(RecurrenceType.CUSTOM_DAYS, interval = 1, daysOfWeek = listOf(1, 5))

        assertEquals(date, converters.toLocalDate(converters.fromLocalDate(date)))
        assertEquals(time, converters.toLocalTime(converters.fromLocalTime(time)))
        assertEquals(rule, converters.toRecurrenceRule(converters.fromRecurrenceRule(rule)))
    }

    @Test
    fun backupPayload_serializesAndDeserializesCleanly() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val payload = BackupPayload(
            tasks = listOf(
                BackupTaskDto(
                    id = 1L,
                    title = "Finish DAYFLOW",
                    description = "Build and verify APK",
                    scheduledDate = "2026-12-11",
                    startTime = "09:00:00",
                    endTime = "10:30:00",
                    status = TaskStatus.PENDING,
                    priority = TaskPriority.HIGH,
                    categoryId = 4L,
                    createdAt = 1000L,
                    updatedAt = 1000L
                )
            )
        )
        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<BackupPayload>(encoded)
        assertEquals("DAYFLOW", decoded.appName)
        assertEquals(1, decoded.tasks.size)
        assertNotNull(decoded.tasks.first().startTime)
        assertEquals("Finish DAYFLOW", decoded.tasks.first().title)
    }
}
