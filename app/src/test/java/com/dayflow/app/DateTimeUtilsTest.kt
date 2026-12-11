package com.dayflow.app

import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.RecurrenceRule
import com.dayflow.app.domain.model.RecurrenceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DateTimeUtilsTest {

    @Test
    fun computeNextOccurrence_daily_advancesByInterval() {
        val date = LocalDate.of(2026, 12, 11)
        val rule = RecurrenceRule(type = RecurrenceType.DAILY, interval = 2)
        assertEquals(LocalDate.of(2026, 12, 13), DateTimeUtils.computeNextOccurrence(date, rule))
    }

    @Test
    fun computeNextOccurrence_weekly_advancesByWeeks() {
        val date = LocalDate.of(2026, 12, 11)
        val rule = RecurrenceRule(type = RecurrenceType.WEEKLY, interval = 1)
        assertEquals(LocalDate.of(2026, 12, 18), DateTimeUtils.computeNextOccurrence(date, rule))
    }

    @Test
    fun computeNextOccurrence_customDays_findsNextAllowedWeekday() {
        // 2026-12-11 is Friday (5). Allowed: Mon(1), Wed(3). Next should be Mon 2026-12-14.
        val friday = LocalDate.of(2026, 12, 11)
        val rule = RecurrenceRule(type = RecurrenceType.CUSTOM_DAYS, daysOfWeek = listOf(1, 3))
        assertEquals(LocalDate.of(2026, 12, 14), DateTimeUtils.computeNextOccurrence(friday, rule))
    }

    @Test
    fun computeNextOccurrence_respectsEndDate() {
        val date = LocalDate.of(2026, 12, 11)
        val rule = RecurrenceRule(
            type = RecurrenceType.DAILY,
            interval = 1,
            endDateEpochDay = LocalDate.of(2026, 12, 11).toEpochDay()
        )
        assertNull(DateTimeUtils.computeNextOccurrence(date, rule))
    }

    @Test
    fun formatDurationSeconds_formatsMinutesAndHours() {
        assertEquals("25:00", DateTimeUtils.formatDurationSeconds(1500))
        assertEquals("01:05:09", DateTimeUtils.formatDurationSeconds(3909))
    }
}
