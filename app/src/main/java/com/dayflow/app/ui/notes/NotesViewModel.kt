package com.dayflow.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dayflow.app.data.local.entity.NoteEntity
import com.dayflow.app.data.repository.NoteRepository
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotesUiState(
    val isLoading: Boolean = true,
    val notes: List<NoteEntity> = emptyList(),
    val recentNotes: List<NoteEntity> = emptyList(),
    val tasksForLinking: List<TaskWithDetails> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val categories: List<String> = emptyList()
)

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val noteRepository: NoteRepository,
    taskRepository: TaskRepository
) : ViewModel() {

    private val searchFlow = MutableStateFlow("")
    private val categoryFilterFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<NotesUiState> = combine(
        noteRepository.observeAllNotes(),
        noteRepository.observeRecentNotes(5),
        taskRepository.observeAllTasks(),
        searchFlow,
        categoryFilterFlow
    ) { allNotes, recent, tasks, query, selectedCat ->
        val q = query.trim().lowercase()
        val categories = allNotes.map { it.category }.distinct().sorted()
        val filtered = allNotes.filter { note ->
            val matchesCat = selectedCat == null || note.category.equals(selectedCat, ignoreCase = true)
            val matchesQ = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q) ||
                note.tags.lowercase().contains(q) ||
                note.category.lowercase().contains(q)
            matchesCat && matchesQ
        }
        NotesUiState(
            isLoading = false,
            notes = filtered,
            recentNotes = recent,
            tasksForLinking = tasks.filter { it.task.status != TaskStatus.CANCELLED },
            searchQuery = query,
            selectedCategory = selectedCat,
            categories = categories
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = NotesUiState()
    )

    fun updateSearch(query: String) {
        searchFlow.value = query
    }

    fun selectCategory(cat: String?) {
        categoryFilterFlow.value = if (categoryFilterFlow.value == cat) null else cat
    }

    suspend fun saveNote(note: NoteEntity): Long = noteRepository.saveNote(note)

    fun togglePin(noteId: Long) {
        viewModelScope.launch { noteRepository.togglePin(noteId) }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch { noteRepository.deleteNote(noteId) }
    }
}
