package com.dayflow.app.focus

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dayflow.app.core.util.PermissionHelper
import com.dayflow.app.data.local.entity.FocusSessionEntity
import com.dayflow.app.data.preferences.PersistedFocusSession
import com.dayflow.app.data.preferences.UserPreferencesDataStore
import com.dayflow.app.data.repository.FocusRepository
import com.dayflow.app.domain.model.FocusStatus
import com.dayflow.app.notifications.NotificationHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    @ApplicationContext private val context: Context,
    private val focusRepository: FocusRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val notificationHelper: NotificationHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessionMutex = Mutex()
    private var tickerJob: Job? = null

    private var anchorElapsedSeconds: Long = 0L
    private var segmentStartMillis: Long = 0L

    private val _state = MutableStateFlow(FocusTimerState())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    init {
        scope.launch {
            restoreFromPersistence()
        }
    }

    fun startSession(taskId: Long?, taskTitle: String, durationMinutes: Int) {
        scope.launch {
            sessionMutex.withLock {
                val current = _state.value
                // Prevent starting multiple simultaneous active focus sessions
                if (current.isActive && !current.isFinished) {
                    Log.w(TAG, "Ignored startSession because a focus session is already active")
                    return@withLock
                }

                tickerJob?.cancel()
                val clampedMinutes = durationMinutes.coerceIn(1, MAX_FOCUS_MINUTES)
                val targetSeconds = clampedMinutes * 60L
                val now = System.currentTimeMillis()
                val title = taskTitle.ifBlank { "Deep Focus" }

                anchorElapsedSeconds = 0L
                segmentStartMillis = now

                val persisted = PersistedFocusSession(
                    isActive = true,
                    isRunning = true,
                    taskId = taskId,
                    taskTitle = title,
                    targetDurationSeconds = targetSeconds,
                    sessionStartMillis = now,
                    anchorElapsedSeconds = 0L,
                    segmentStartMillis = now
                )
                preferencesDataStore.saveFocusSession(persisted)

                _state.value = FocusTimerState(
                    isActive = true,
                    isRunning = true,
                    isFinished = false,
                    taskId = taskId,
                    taskTitle = title,
                    targetDurationSeconds = targetSeconds,
                    remainingSeconds = targetSeconds,
                    elapsedSeconds = 0L,
                    sessionStartMillis = now
                )
                scheduleCompletionAlarm(now + targetSeconds * 1000L)
                startTicker()
            }
        }
    }

    fun pause() {
        scope.launch {
            sessionMutex.withLock {
                val current = _state.value
                if (!current.isActive || !current.isRunning || current.isFinished) return@withLock

                tickerJob?.cancel()
                cancelCompletionAlarm()

                val now = System.currentTimeMillis()
                val (elapsed, remaining) = computeFocusProgress(
                    targetDurationSeconds = current.targetDurationSeconds,
                    anchorElapsedSeconds = anchorElapsedSeconds,
                    segmentStartMillis = segmentStartMillis,
                    isRunning = true,
                    nowMillis = now
                )

                anchorElapsedSeconds = elapsed
                segmentStartMillis = 0L

                if (remaining == 0L) {
                    finalizeNaturalCompletionLocked(current, elapsed, now)
                    return@withLock
                }

                preferencesDataStore.saveFocusSession(
                    PersistedFocusSession(
                        isActive = true,
                        isRunning = false,
                        taskId = current.taskId,
                        taskTitle = current.taskTitle,
                        targetDurationSeconds = current.targetDurationSeconds,
                        sessionStartMillis = current.sessionStartMillis,
                        anchorElapsedSeconds = elapsed,
                        segmentStartMillis = 0L
                    )
                )

                _state.value = current.copy(
                    isRunning = false,
                    elapsedSeconds = elapsed,
                    remainingSeconds = remaining
                )
            }
        }
    }

    fun resume() {
        scope.launch {
            sessionMutex.withLock {
                val current = _state.value
                if (!current.isActive || current.isRunning || current.isFinished || current.remainingSeconds <= 0L) {
                    return@withLock
                }

                val now = System.currentTimeMillis()
                segmentStartMillis = now

                preferencesDataStore.saveFocusSession(
                    PersistedFocusSession(
                        isActive = true,
                        isRunning = true,
                        taskId = current.taskId,
                        taskTitle = current.taskTitle,
                        targetDurationSeconds = current.targetDurationSeconds,
                        sessionStartMillis = current.sessionStartMillis,
                        anchorElapsedSeconds = anchorElapsedSeconds,
                        segmentStartMillis = now
                    )
                )

                _state.value = current.copy(isRunning = true)
                scheduleCompletionAlarm(now + current.remainingSeconds * 1000L)
                startTicker()
            }
        }
    }

    fun completeSession() {
        scope.launch {
            sessionMutex.withLock {
                val current = _state.value
                if (!current.isActive || current.isFinished) return@withLock

                tickerJob?.cancel()
                cancelCompletionAlarm()

                val now = System.currentTimeMillis()
                val (elapsed, _) = computeFocusProgress(
                    targetDurationSeconds = current.targetDurationSeconds,
                    anchorElapsedSeconds = anchorElapsedSeconds,
                    segmentStartMillis = segmentStartMillis,
                    isRunning = current.isRunning,
                    nowMillis = now
                )

                if (elapsed > 0L) {
                    focusRepository.recordSession(
                        FocusSessionEntity(
                            taskId = current.taskId,
                            taskTitleSnapshot = current.taskTitle,
                            startTime = current.sessionStartMillis,
                            endTime = now,
                            durationSeconds = elapsed,
                            targetDurationSeconds = current.targetDurationSeconds,
                            status = FocusStatus.COMPLETED
                        )
                    )
                }

                anchorElapsedSeconds = 0L
                segmentStartMillis = 0L
                preferencesDataStore.clearFocusSession()
                _state.value = FocusTimerState(
                    targetDurationSeconds = current.targetDurationSeconds,
                    remainingSeconds = current.targetDurationSeconds
                )
            }
        }
    }

    fun cancelSession() {
        scope.launch {
            sessionMutex.withLock {
                val current = _state.value
                if (!current.isActive || current.isFinished) return@withLock

                tickerJob?.cancel()
                cancelCompletionAlarm()

                val now = System.currentTimeMillis()
                val (elapsed, _) = computeFocusProgress(
                    targetDurationSeconds = current.targetDurationSeconds,
                    anchorElapsedSeconds = anchorElapsedSeconds,
                    segmentStartMillis = segmentStartMillis,
                    isRunning = current.isRunning,
                    nowMillis = now
                )

                if (elapsed >= 10L) {
                    focusRepository.recordSession(
                        FocusSessionEntity(
                            taskId = current.taskId,
                            taskTitleSnapshot = current.taskTitle,
                            startTime = current.sessionStartMillis,
                            endTime = now,
                            durationSeconds = elapsed,
                            targetDurationSeconds = current.targetDurationSeconds,
                            status = FocusStatus.CANCELLED
                        )
                    )
                }

                anchorElapsedSeconds = 0L
                segmentStartMillis = 0L
                preferencesDataStore.clearFocusSession()
                _state.value = FocusTimerState(
                    targetDurationSeconds = current.targetDurationSeconds,
                    remainingSeconds = current.targetDurationSeconds
                )
            }
        }
    }

    fun dismissFinished() {
        val current = _state.value
        _state.value = FocusTimerState(
            targetDurationSeconds = current.targetDurationSeconds,
            remainingSeconds = current.targetDurationSeconds
        )
    }

    suspend fun restoreFromPersistence() {
        sessionMutex.withLock {
            val saved = preferencesDataStore.getFocusSession()
            if (!saved.isActive) return@withLock

            anchorElapsedSeconds = saved.anchorElapsedSeconds
            segmentStartMillis = saved.segmentStartMillis

            val now = System.currentTimeMillis()
            val (elapsed, remaining) = computeFocusProgress(
                targetDurationSeconds = saved.targetDurationSeconds,
                anchorElapsedSeconds = saved.anchorElapsedSeconds,
                segmentStartMillis = saved.segmentStartMillis,
                isRunning = saved.isRunning,
                nowMillis = now
            )

            val restoredState = FocusTimerState(
                isActive = true,
                isRunning = saved.isRunning,
                isFinished = false,
                taskId = saved.taskId,
                taskTitle = saved.taskTitle.ifBlank { "Deep Focus" },
                targetDurationSeconds = saved.targetDurationSeconds,
                remainingSeconds = remaining,
                elapsedSeconds = elapsed,
                sessionStartMillis = saved.sessionStartMillis
            )

            if (saved.isRunning && remaining == 0L) {
                finalizeNaturalCompletionLocked(restoredState, elapsed, now)
            } else {
                _state.value = restoredState
                if (saved.isRunning) {
                    scheduleCompletionAlarm(now + remaining * 1000L)
                    startTicker()
                }
            }
        }
    }

    suspend fun syncFromClockAndHandleCompletion() {
        sessionMutex.withLock {
            val current = _state.value
            if (!current.isActive) {
                val saved = preferencesDataStore.getFocusSession()
                if (saved.isActive) {
                    // Process restarted cleanly from BroadcastReceiver before UI launched
                    anchorElapsedSeconds = saved.anchorElapsedSeconds
                    segmentStartMillis = saved.segmentStartMillis
                    val now = System.currentTimeMillis()
                    val (elapsed, remaining) = computeFocusProgress(
                        targetDurationSeconds = saved.targetDurationSeconds,
                        anchorElapsedSeconds = saved.anchorElapsedSeconds,
                        segmentStartMillis = saved.segmentStartMillis,
                        isRunning = saved.isRunning,
                        nowMillis = now
                    )
                    val restored = FocusTimerState(
                        isActive = true,
                        isRunning = saved.isRunning,
                        isFinished = false,
                        taskId = saved.taskId,
                        taskTitle = saved.taskTitle.ifBlank { "Deep Focus" },
                        targetDurationSeconds = saved.targetDurationSeconds,
                        remainingSeconds = remaining,
                        elapsedSeconds = elapsed,
                        sessionStartMillis = saved.sessionStartMillis
                    )
                    if (saved.isRunning && remaining == 0L) {
                        finalizeNaturalCompletionLocked(restored, elapsed, now)
                    } else if (saved.isRunning) {
                        _state.value = restored
                        scheduleCompletionAlarm(now + remaining * 1000L)
                    }
                }
                return@withLock
            }

            if (!current.isRunning || current.isFinished) return@withLock

            val now = System.currentTimeMillis()
            val (elapsed, remaining) = computeFocusProgress(
                targetDurationSeconds = current.targetDurationSeconds,
                anchorElapsedSeconds = anchorElapsedSeconds,
                segmentStartMillis = segmentStartMillis,
                isRunning = true,
                nowMillis = now
            )
            if (remaining == 0L) {
                finalizeNaturalCompletionLocked(current, elapsed, now)
            } else {
                _state.value = current.copy(
                    elapsedSeconds = elapsed,
                    remainingSeconds = remaining
                )
            }
        }
    }

    fun syncFromClock() {
        scope.launch {
            syncFromClockAndHandleCompletion()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                delay(500L)
                var keepGoing = true
                sessionMutex.withLock {
                    val current = _state.value
                    if (!current.isActive || !current.isRunning || current.isFinished) {
                        keepGoing = false
                    } else {
                        val now = System.currentTimeMillis()
                        val (elapsed, remaining) = computeFocusProgress(
                            targetDurationSeconds = current.targetDurationSeconds,
                            anchorElapsedSeconds = anchorElapsedSeconds,
                            segmentStartMillis = segmentStartMillis,
                            isRunning = true,
                            nowMillis = now
                        )
                        if (remaining == 0L) {
                            finalizeNaturalCompletionLocked(current, elapsed, now)
                            keepGoing = false
                        } else if (elapsed != current.elapsedSeconds || remaining != current.remainingSeconds) {
                            _state.value = current.copy(
                                elapsedSeconds = elapsed,
                                remainingSeconds = remaining
                            )
                        }
                    }
                }
                if (!keepGoing) break
            }
        }
    }

    private suspend fun finalizeNaturalCompletionLocked(
        current: FocusTimerState,
        elapsed: Long,
        finishedAtMillis: Long
    ) {
        tickerJob?.cancel()
        cancelCompletionAlarm()
        preferencesDataStore.clearFocusSession()
        anchorElapsedSeconds = 0L
        segmentStartMillis = 0L

        val recordedDuration = elapsed.coerceAtLeast(current.targetDurationSeconds)
        _state.value = current.copy(
            isActive = false,
            isRunning = false,
            isFinished = true,
            remainingSeconds = 0L,
            elapsedSeconds = recordedDuration
        )
        focusRepository.recordSession(
            FocusSessionEntity(
                taskId = current.taskId,
                taskTitleSnapshot = current.taskTitle,
                startTime = current.sessionStartMillis,
                endTime = finishedAtMillis,
                durationSeconds = recordedDuration,
                targetDurationSeconds = current.targetDurationSeconds,
                status = FocusStatus.COMPLETED
            )
        )
        notificationHelper.showFocusCompletedNotification(
            taskTitle = current.taskTitle,
            durationSeconds = recordedDuration
        )
    }

    private fun scheduleCompletionAlarm(triggerAtMillis: Long) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildAlarmPendingIntent()
        manager.cancel(pendingIntent)
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 500L)
        if (PermissionHelper.canScheduleExactAlarms(context)) {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
                return
            } catch (_: SecurityException) {
            }
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
    }

    private fun cancelCompletionAlarm() {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, FocusAlarmReceiver::class.java).apply {
            action = FocusAlarmReceiver.ACTION_FOCUS_COMPLETE
        }
        val existing = PendingIntent.getBroadcast(
            context,
            NotificationHelper.NOTIF_ID_FOCUS,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        manager.cancel(existing)
        existing.cancel()
    }

    private fun buildAlarmPendingIntent(): PendingIntent {
        val intent = Intent(context, FocusAlarmReceiver::class.java).apply {
            action = FocusAlarmReceiver.ACTION_FOCUS_COMPLETE
        }
        return PendingIntent.getBroadcast(
            context,
            NotificationHelper.NOTIF_ID_FOCUS,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val TAG = "DayflowFocus"
        const val MAX_FOCUS_MINUTES = 480

        fun computeFocusProgress(
            targetDurationSeconds: Long,
            anchorElapsedSeconds: Long,
            segmentStartMillis: Long,
            isRunning: Boolean,
            nowMillis: Long
        ): Pair<Long, Long> {
            val safeTarget = targetDurationSeconds.coerceAtLeast(0L)
            val currentSegmentSeconds = if (isRunning && segmentStartMillis > 0L) {
                ((nowMillis - segmentStartMillis).coerceAtLeast(0L)) / 1000L
            } else {
                0L
            }
            val elapsed = (anchorElapsedSeconds + currentSegmentSeconds).coerceIn(0L, safeTarget)
            val remaining = (safeTarget - elapsed).coerceAtLeast(0L)
            return elapsed to remaining
        }
    }
}
