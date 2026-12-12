package com.dayflow.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dayflow.app.data.local.entity.CategoryEntity
import com.dayflow.app.data.local.entity.NoteEntity
import com.dayflow.app.data.local.entity.TaskEntity
import com.dayflow.app.data.preferences.UserPreferencesDataStore
import com.dayflow.app.data.repository.CategoryRepository
import com.dayflow.app.data.repository.DeletedTaskSnapshot
import com.dayflow.app.data.repository.NoteRepository
import com.dayflow.app.data.repository.ReminderDraft
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import com.dayflow.app.domain.model.ThemeMode
import com.dayflow.app.focus.FocusTimerManager
import com.dayflow.app.focus.FocusTimerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppShellState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val categories: List<CategoryEntity> = emptyList(),
    val allTasks: List<TaskWithDetails> = emptyList(),
    val allNotes: List<NoteEntity> = emptyList(),
    val focusTimerState: FocusTimerState = FocusTimerState()
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    noteRepository: NoteRepository,
    preferencesDataStore: UserPreferencesDataStore,
    private val focusTimerManager: FocusTimerManager
) : ViewModel() {

    val appState: StateFlow<AppShellState> = combine(
        preferencesDataStore.preferencesFlow,
        categoryRepository.observeAllCategories(),
        taskRepository.observeAllTasks(),
        noteRepository.observeAllNotes(),
        focusTimerManager.state
    ) { prefs, categories, tasks, notes, focusState ->
        AppShellState(
            themeMode = prefs.themeMode,
            categories = categories,
            allTasks = tasks,
            allNotes = notes,
            focusTimerState = focusState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppShellState()
    )

    fun saveTask(
        task: TaskEntity,
        subtasks: List<String>,
        existingDetails: TaskWithDetails?,
        reminderDrafts: List<ReminderDraft>
    ) {
        viewModelScope.launch {
            taskRepository.saveTask(
                task = task,
                subtasks = subtasks,
                existingSubtasks = existingDetails?.subtasks.orEmpty(),
                reminderDrafts = reminderDrafts
            )
        }
    }

    fun toggleTaskCompletion(taskId: Long) {
        viewModelScope.launch { taskRepository.toggleTaskCompletion(taskId) }
    }

    fun setTaskStatus(taskId: Long, status: TaskStatus) {
        viewModelScope.launch { taskRepository.setTaskStatus(taskId, status) }
    }

    fun toggleSubtask(subtaskId: Long, isCompleted: Boolean) {
        viewModelScope.launch { taskRepository.toggleSubtask(subtaskId, isCompleted) }
    }

    fun duplicateTask(taskId: Long) {
        viewModelScope.launch { taskRepository.duplicateTask(taskId) }
    }

    private val deletingTaskIds = mutableSetOf<Long>()
    private val _undoDeleteEvents = Channel<DeletedTaskSnapshot>(Channel.BUFFERED)
    val undoDeleteEvents: Flow<DeletedTaskSnapshot> = _undoDeleteEvents.receiveAsFlow()

    fun deleteTask(taskId: Long) {
        if (!deletingTaskIds.add(taskId)) return
        viewModelScope.launch {
            try {
                val snapshot = taskRepository.deleteTaskWithSnapshot(taskId)
                if (snapshot != null) {
                    _undoDeleteEvents.send(snapshot)
                }
            } finally {
                deletingTaskIds.remove(taskId)
            }
        }
    }

    fun restoreDeletedTask(snapshot: DeletedTaskSnapshot) {
        viewModelScope.launch {
            taskRepository.restoreTask(snapshot)
        }
    }

    fun toggleFocusPauseResume() {
        val current = focusTimerManager.state.value
        if (current.isRunning) focusTimerManager.pause() else focusTimerManager.resume()
    }
}
