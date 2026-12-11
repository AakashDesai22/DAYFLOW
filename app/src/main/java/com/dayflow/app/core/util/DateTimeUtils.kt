package com.dayflow.app.core.util

import com.dayflow.app.domain.model.RecurrenceRule
import com.dayflow.app.domain.model.RecurrenceType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
    private val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    fun formatDate(date: LocalDate): String = date.format(dateFormatter)
    fun formatFullDate(date: LocalDate): String = date.format(fullDateFormatter)
    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)
    fun formatMonthYear(date: LocalDate): String = date.format(monthYearFormatter)
    fun formatTime(time: LocalTime?): String = time?.format(timeFormatter) ?: "Anytime"

    fun formatTimeRange(start: LocalTime?, end: LocalTime?): String {
        if (start == null) return "Anytime"
        val startText = start.format(timeFormatter)
        return if (end != null) "$startText – ${end.format(timeFormatter)}" else startText
    }

    fun formatTimestamp(millis: Long): String {
        val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        return "${dt.toLocalDate().format(shortDateFormatter)} • ${dt.toLocalTime().format(timeFormatter)}"
    }

    fun formatDurationSeconds(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    fun greetingForHour(hour: Int = LocalTime.now().hour): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }

    fun toEpochMillis(date: LocalDate, time: LocalTime, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return LocalDateTime.of(date, time).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun toLocalDateTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDateTime {
        return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDateTime()
    }

    fun computeNextOccurrence(currentDate: LocalDate, rule: RecurrenceRule?): LocalDate? {
        if (rule == null || rule.type == RecurrenceType.NONE) return null
        val interval = rule.interval.coerceAtLeast(1).toLong()
        val candidate = when (rule.type) {
            RecurrenceType.NONE -> return null
            RecurrenceType.DAILY -> currentDate.plusDays(interval)
            RecurrenceType.WEEKLY -> currentDate.plusWeeks(interval)
            RecurrenceType.MONTHLY -> currentDate.plusMonths(interval)
            RecurrenceType.CUSTOM_DAYS -> {
                val allowedDays = rule.daysOfWeek.mapNotNull {
                    runCatching { DayOfWeek.of(it) }.getOrNull()
                }.toSet()
                if (allowedDays.isEmpty()) {
                    currentDate.plusDays(1)
                } else {
                    var probe = currentDate.plusDays(1)
                    var guard = 0
                    while (probe.dayOfWeek !in allowedDays && guard < 14) {
                        probe = probe.plusDays(1)
                        guard++
                    }
                    probe
                }
            }
        }
        val endEpoch = rule.endDateEpochDay
        return if (endEpoch != null && candidate.toEpochDay() > endEpoch) null else candidate
    }
}
