package com.dayflow.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dayflow.app.data.local.entity.CategoryEntity
import com.dayflow.app.data.local.entity.FocusSessionEntity
import com.dayflow.app.data.preferences.UserPreferences
import com.dayflow.app.data.preferences.UserPreferencesDataStore
import com.dayflow.app.data.repository.CategoryRepository
import com.dayflow.app.data.repository.FocusRepository
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.FocusStatus
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

data class HomeUiState(
    val isLoading: Boolean = true,
    val userName: String = "Achiever",
    val today: LocalDate = LocalDate.now(),
    val todayTasks: List<TaskWithDetails> = emptyList(),
    val upcomingTasks: List<TaskWithDetails> = emptyList(),
    val focusTasks: List<TaskWithDetails> = emptyList(),
    val completedTodayCount: Int = 0,
    val pendingTodayCount: Int = 0,
    val overdueCount: Int = 0,
    val completionPercent: Int = 0,
    val completedThisWeekCount: Int = 0,
    val focusMinutesToday: Int = 0,
    val categories: List<CategoryEntity> = emptyList(),
    val showCompletedOnHome: Boolean = true
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val focusRepository: FocusRepository,
    preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        taskRepository.observeAllTasks(),
        categoryRepository.observeAllCategories(),
        focusRepository.observeTodaySessions(),
        preferencesDataStore.preferencesFlow
    ) { allTasks, categories, todayFocus, prefs ->
        buildState(allTasks, categories, todayFocus, prefs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            categoryRepository.ensureDefaultCategories()
            taskRepository.syncOverdueTasks()
        }
    }

    fun toggleTaskCompletion(taskId: Long) {
        viewModelScope.launch {
            taskRepository.toggleTaskCompletion(taskId)
        }
    }

    private fun buildState(
        allTasks: List<TaskWithDetails>,
        categories: List<CategoryEntity>,
        todayFocus: List<FocusSessionEntity>,
        prefs: UserPreferences
    ): HomeUiState {
        val today = LocalDate.now()
        val weekStart = today.minusDays(6)

        val todayActiveAndDone = allTasks.filter {
            it.task.scheduledDate == today && it.task.status != TaskStatus.CANCELLED
        }.sortedWith(
            compareBy<TaskWithDetails> { it.task.status == TaskStatus.COMPLETED }
                .thenByDescending { it.task.priority.weight }
                .thenBy { it.task.startTime }
        )

        val visibleToday = if (prefs.showCompletedTasksOnHome) {
            todayActiveAndDone
        } else {
            todayActiveAndDone.filter { it.task.status != TaskStatus.COMPLETED }
        }

        val completedToday = todayActiveAndDone.count { it.task.status == TaskStatus.COMPLETED }
        val pendingToday = todayActiveAndDone.count { it.task.status != TaskStatus.COMPLETED }
        val totalToday = todayActiveAndDone.size
        val pct = if (totalToday == 0) 0 else ((completedToday.toFloat() / totalToday.toFloat()) * 100f).roundToInt()

        val overdue = allTasks.count { it.task.status == TaskStatus.OVERDUE }
        val upcoming = allTasks.filter {
            it.task.scheduledDate.isAfter(today) &&
                it.task.status != TaskStatus.COMPLETED &&
                it.task.status != TaskStatus.CANCELLED
        }.sortedWith(
            compareBy<TaskWithDetails> { it.task.scheduledDate }
                .thenBy { it.task.startTime }
        ).take(5)

        val focusTop3 = allTasks.filter {
            it.task.status != TaskStatus.COMPLETED &&
                it.task.status != TaskStatus.CANCELLED &&
                !it.task.scheduledDate.isAfter(today.plusDays(1))
        }.sortedWith(
            compareByDescending<TaskWithDetails> { it.task.status == TaskStatus.ONGOING }
                .thenByDescending { it.task.priority.weight }
                .thenBy { it.task.scheduledDate }
                .thenBy { it.task.startTime }
        ).take(3)

        val completedThisWeek = allTasks.count {
            it.task.status == TaskStatus.COMPLETED &&
                !it.task.scheduledDate.isBefore(weekStart) &&
                !it.task.scheduledDate.isAfter(today)
        }
        val focusMinutes = (todayFocus
            .filter { it.status == FocusStatus.COMPLETED || it.durationSeconds >= 60L }
            .sumOf { it.durationSeconds } / 60L).toInt()

        return HomeUiState(
            isLoading = false,
            userName = prefs.userName,
            today = today,
            todayTasks = visibleToday,
            upcomingTasks = upcoming,
            focusTasks = focusTop3,
            completedTodayCount = completedToday,
            pendingTodayCount = pendingToday,
            overdueCount = overdue,
            completionPercent = pct,
            completedThisWeekCount = completedThisWeek,
            focusMinutesToday = focusMinutes,
            categories = categories,
            showCompletedOnHome = prefs.showCompletedTasksOnHome
        )
    }
}
