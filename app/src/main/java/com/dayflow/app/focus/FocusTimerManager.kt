package com.dayflow.app.focus

import com.dayflow.app.data.local.entity.FocusSessionEntity
import com.dayflow.app.data.repository.FocusRepository
import com.dayflow.app.domain.model.FocusStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class FocusTimerState(
    val isActive: Boolean = false,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val taskId: Long? = null,
    val taskTitle: String = "",
    val targetDurationSeconds: Long = 25 * 60L,
    val remainingSeconds: Long = 25 * 60L,
    val elapsedSeconds: Long = 0L,
    val sessionStartMillis: Long = 0L
) {
    val progress: Float
        get() = if (targetDurationSeconds <= 0L) 0f
        else (elapsedSeconds.toFloat() / targetDurationSeconds.toFloat()).coerceIn(0f, 1f)
}

@Singleton
class FocusTimerManager @Inject constructor(
    private val focusRepository: FocusRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(FocusTimerState())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    fun startSession(taskId: Long?, taskTitle: String, durationMinutes: Int) {
        tickerJob?.cancel()
        val targetSeconds = durationMinutes.coerceIn(1, 180) * 60L
        val now = System.currentTimeMillis()
        _state.value = FocusTimerState(
            isActive = true,
            isRunning = true,
            isFinished = false,
            taskId = taskId,
            taskTitle = taskTitle.ifBlank { "Deep Focus" },
            targetDurationSeconds = targetSeconds,
            remainingSeconds = targetSeconds,
            elapsedSeconds = 0L,
            sessionStartMillis = now
        )
        startTicker()
    }

    fun pause() {
        tickerJob?.cancel()
        _state.update { it.copy(isRunning = false) }
    }

    fun resume() {
        val current = _state.value
        if (!current.isActive || current.isRunning || current.remainingSeconds <= 0L) return
        _state.update { it.copy(isRunning = true) }
        startTicker()
    }

    fun completeSession() {
        tickerJob?.cancel()
        val current = _state.value
        if (!current.isActive) return
        val now = System.currentTimeMillis()
        scope.launch {
            if (current.elapsedSeconds > 0L) {
                focusRepository.recordSession(
                    FocusSessionEntity(
                        taskId = current.taskId,
                        taskTitleSnapshot = current.taskTitle,
                        startTime = current.sessionStartMillis,
                        endTime = now,
                        durationSeconds = current.elapsedSeconds,
                        targetDurationSeconds = current.targetDurationSeconds,
                        status = FocusStatus.COMPLETED
                    )
                )
            }
        }
        _state.value = FocusTimerState(targetDurationSeconds = current.targetDurationSeconds, remainingSeconds = current.targetDurationSeconds)
    }

    fun cancelSession() {
        tickerJob?.cancel()
        val current = _state.value
        if (!current.isActive) return
        val now = System.currentTimeMillis()
        scope.launch {
            if (current.elapsedSeconds >= 10L) {
                focusRepository.recordSession(
                    FocusSessionEntity(
                        taskId = current.taskId,
                        taskTitleSnapshot = current.taskTitle,
                        startTime = current.sessionStartMillis,
                        endTime = now,
                        durationSeconds = current.elapsedSeconds,
                        targetDurationSeconds = current.targetDurationSeconds,
                        status = FocusStatus.CANCELLED
                    )
                )
            }
        }
        _state.value = FocusTimerState(targetDurationSeconds = current.targetDurationSeconds, remainingSeconds = current.targetDurationSeconds)
    }

    fun dismissFinished() {
        val current = _state.value
        _state.value = FocusTimerState(targetDurationSeconds = current.targetDurationSeconds, remainingSeconds = current.targetDurationSeconds)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = _state.value
                if (!current.isRunning) break
                val nextRemaining = (current.remainingSeconds - 1L).coerceAtLeast(0L)
                val nextElapsed = current.elapsedSeconds + 1L
                if (nextRemaining == 0L) {
                    val finishedAt = System.currentTimeMillis()
                    _state.update {
                        it.copy(
                            isRunning = false,
                            isFinished = true,
                            remainingSeconds = 0L,
                            elapsedSeconds = nextElapsed
                        )
                    }
                    focusRepository.recordSession(
                        FocusSessionEntity(
                            taskId = current.taskId,
                            taskTitleSnapshot = current.taskTitle,
                            startTime = current.sessionStartMillis,
                            endTime = finishedAt,
                            durationSeconds = nextElapsed,
                            targetDurationSeconds = current.targetDurationSeconds,
                            status = FocusStatus.COMPLETED
                        )
                    )
                    break
                } else {
                    _state.update {
                        it.copy(
                            remainingSeconds = nextRemaining,
                            elapsedSeconds = nextElapsed
                        )
                    }
                }
            }
        }
    }
}
