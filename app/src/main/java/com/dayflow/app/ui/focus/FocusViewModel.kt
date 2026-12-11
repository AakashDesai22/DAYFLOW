package com.dayflow.app.ui.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dayflow.app.data.local.entity.FocusSessionEntity
import com.dayflow.app.data.preferences.UserPreferencesDataStore
import com.dayflow.app.data.repository.FocusRepository
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.FocusStatus
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import com.dayflow.app.focus.FocusTimerManager
import com.dayflow.app.focus.FocusTimerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class FocusUiState(
    val timerState: FocusTimerState = FocusTimerState(),
    val activeTasks: List<TaskWithDetails> = emptyList(),
    val todaySessions: List<FocusSessionEntity> = emptyList(),
    val todayFocusMinutes: Int = 0,
    val completedSessionsToday: Int = 0,
    val defaultMinutes: Int = 25
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val focusTimerManager: FocusTimerManager,
    taskRepository: TaskRepository,
    focusRepository: FocusRepository,
    preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    val uiState: StateFlow<FocusUiState> = combine(
        focusTimerManager.state,
        taskRepository.observeAllTasks(),
        focusRepository.observeTodaySessions(),
        preferencesDataStore.preferencesFlow
    ) { timer, tasks, sessions, prefs ->
        val active = tasks.filter {
            it.task.status != TaskStatus.COMPLETED && it.task.status != TaskStatus.CANCELLED
        }
        val focusMins = (sessions.sumOf { it.durationSeconds } / 60L).toInt()
        val completedCount = sessions.count { it.status == FocusStatus.COMPLETED }
        FocusUiState(
            timerState = timer,
            activeTasks = active,
            todaySessions = sessions,
            todayFocusMinutes = focusMins,
            completedSessionsToday = completedCount,
            defaultMinutes = prefs.defaultFocusMinutes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FocusUiState()
    )

    fun startSession(taskId: Long?, taskTitle: String, durationMinutes: Int) {
        focusTimerManager.startSession(taskId, taskTitle, durationMinutes)
    }

    fun pause() = focusTimerManager.pause()
    fun resume() = focusTimerManager.resume()
    fun completeSession() = focusTimerManager.completeSession()
    fun cancelSession() = focusTimerManager.cancelSession()
    fun dismissFinished() = focusTimerManager.dismissFinished()
}
