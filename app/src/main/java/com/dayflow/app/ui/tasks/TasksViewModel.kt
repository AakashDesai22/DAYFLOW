package com.dayflow.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dayflow.app.data.local.entity.CategoryEntity
import com.dayflow.app.data.repository.CategoryRepository
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskSortOption
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class DateFilterOption(val label: String) {
    ALL("All Dates"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    OVERDUE("Overdue")
}

data class TasksFilterState(
    val searchQuery: String = "",
    val dateFilter: DateFilterOption = DateFilterOption.ALL,
    val selectedCategoryId: Long? = null,
    val selectedPriority: TaskPriority? = null,
    val selectedStatus: TaskStatus? = null,
    val sortOption: TaskSortOption = TaskSortOption.TIME
)

data class TasksUiState(
    val isLoading: Boolean = true,
    val tasks: List<TaskWithDetails> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val filter: TasksFilterState = TasksFilterState()
)

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    categoryRepository: CategoryRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(TasksFilterState())

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.observeAllTasks(),
        categoryRepository.observeAllCategories(),
        filterFlow
    ) { allTasks, categories, filter ->
        val today = LocalDate.now()
        val query = filter.searchQuery.trim().lowercase()

        val filtered = allTasks.filter { details ->
            val t = details.task
            val matchesQuery = query.isEmpty() ||
                t.title.lowercase().contains(query) ||
                t.description.lowercase().contains(query) ||
                (details.category?.name?.lowercase()?.contains(query) == true)

            val matchesDate = when (filter.dateFilter) {
                DateFilterOption.ALL -> true
                DateFilterOption.TODAY -> t.scheduledDate == today
                DateFilterOption.UPCOMING -> t.scheduledDate.isAfter(today)
                DateFilterOption.OVERDUE -> t.status == TaskStatus.OVERDUE
            }

            val matchesCat = filter.selectedCategoryId == null || t.categoryId == filter.selectedCategoryId
            val matchesPrio = filter.selectedPriority == null || t.priority == filter.selectedPriority
            val matchesStatus = filter.selectedStatus == null || t.status == filter.selectedStatus

            matchesQuery && matchesDate && matchesCat && matchesPrio && matchesStatus
        }

        val sorted = when (filter.sortOption) {
            TaskSortOption.TIME -> filtered.sortedWith(
                compareBy<TaskWithDetails> { it.task.status == TaskStatus.COMPLETED }
                    .thenBy { it.task.scheduledDate }
                    .thenBy { it.task.startTime }
            )
            TaskSortOption.PRIORITY -> filtered.sortedWith(
                compareBy<TaskWithDetails> { it.task.status == TaskStatus.COMPLETED }
                    .thenByDescending { it.task.priority.weight }
                    .thenBy { it.task.scheduledDate }
            )
            TaskSortOption.CREATED_DATE -> filtered.sortedByDescending { it.task.createdAt }
        }

        TasksUiState(
            isLoading = false,
            tasks = sorted,
            categories = categories,
            filter = filter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TasksUiState()
    )

    fun updateSearch(query: String) = filterFlow.update { it.copy(searchQuery = query) }
    fun updateDateFilter(opt: DateFilterOption) = filterFlow.update { it.copy(dateFilter = opt) }
    fun updateCategoryFilter(id: Long?) = filterFlow.update {
        it.copy(selectedCategoryId = if (it.selectedCategoryId == id) null else id)
    }
    fun updatePriorityFilter(p: TaskPriority?) = filterFlow.update {
        it.copy(selectedPriority = if (it.selectedPriority == p) null else p)
    }
    fun updateStatusFilter(s: TaskStatus?) = filterFlow.update {
        it.copy(selectedStatus = if (it.selectedStatus == s) null else s)
    }
    fun updateSortOption(opt: TaskSortOption) = filterFlow.update { it.copy(sortOption = opt) }
    fun clearFilters() = filterFlow.update { TasksFilterState(searchQuery = it.searchQuery) }

    fun toggleTaskCompletion(taskId: Long) {
        viewModelScope.launch { taskRepository.toggleTaskCompletion(taskId) }
    }
}
