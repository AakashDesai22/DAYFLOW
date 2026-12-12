package com.dayflow.app

import com.dayflow.app.core.designsystem.DangerRed
import com.dayflow.app.core.designsystem.OngoingLavender
import com.dayflow.app.core.designsystem.SoftBlue
import com.dayflow.app.core.designsystem.SuccessGreen
import com.dayflow.app.core.designsystem.WarningAmber
import com.dayflow.app.core.designsystem.badgeColor
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.focus.FocusTimerManager
import com.dayflow.app.ui.components.formatFocusDurationShort
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusAndInteractionTest {

    @Test
    fun computeFocusProgress_tracksRunningAndPauseResumeSegmentsAccurately() {
        val targetSeconds = 90L * 60L // 1h 30m custom duration
        val startMillis = 1_700_000_000_000L

        // Running for 25 minutes
        val after25Min = startMillis + 25L * 60_000L
        val (elapsedRunning, remainingRunning) = FocusTimerManager.computeFocusProgress(
            targetDurationSeconds = targetSeconds,
            anchorElapsedSeconds = 0L,
            segmentStartMillis = startMillis,
            isRunning = true,
            nowMillis = after25Min
        )
        assertEquals(25L * 60L, elapsedRunning)
        assertEquals(65L * 60L, remainingRunning)

        // Paused for 10 minutes: wall clock keeps moving, timer should hold exact paused remaining
        val after10MinPause = after25Min + 10L * 60_000L
        val (elapsedPaused, remainingPaused) = FocusTimerManager.computeFocusProgress(
            targetDurationSeconds = targetSeconds,
            anchorElapsedSeconds = elapsedRunning,
            segmentStartMillis = 0L,
            isRunning = false,
            nowMillis = after10MinPause
        )
        assertEquals(25L * 60L, elapsedPaused)
        assertEquals(65L * 60L, remainingPaused)

        // Resumed and left in background past completion
        val resumeMillis = after10MinPause
        val longAfterCompletion = resumeMillis + 80L * 60_000L
        val (elapsedDone, remainingDone) = FocusTimerManager.computeFocusProgress(
            targetDurationSeconds = targetSeconds,
            anchorElapsedSeconds = elapsedPaused,
            segmentStartMillis = resumeMillis,
            isRunning = true,
            nowMillis = longAfterCompletion
        )
        assertEquals(targetSeconds, elapsedDone)
        assertEquals(0L, remainingDone)
    }

    @Test
    fun focusDurationFormatting_supportsMinutesAndHours() {
        assertEquals("10m", formatFocusDurationShort(10))
        assertEquals("1h", formatFocusDurationShort(60))
        assertEquals("1h 30m", formatFocusDurationShort(90))
        assertEquals("2h", formatFocusDurationShort(120))
        assertEquals("01:30:00", DateTimeUtils.formatDurationSeconds(90L * 60L))
    }

    @Test
    fun semanticColors_matchSpecifiedPaletteAcrossStatesAndPriorities() {
        assertEquals(SoftBlue, TaskStatus.PENDING.badgeColor())
        assertEquals(OngoingLavender, TaskStatus.ONGOING.badgeColor())
        assertEquals(SuccessGreen, TaskStatus.COMPLETED.badgeColor())
        assertEquals(DangerRed, TaskStatus.OVERDUE.badgeColor())

        assertEquals(WarningAmber, TaskPriority.HIGH.badgeColor())
        assertEquals(SoftBlue, TaskPriority.MEDIUM.badgeColor())
    }
}
