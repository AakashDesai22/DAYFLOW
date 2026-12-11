package com.dayflow.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

enum class CalendarViewMode(val label: String) {
    MONTH("Month"),
    WEEK("Week"),
    DAY("Day")
}

data class CalendarUiState(
    val isLoading: Boolean = true,
    val viewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val selectedDate: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
    val tasksByDate: Map<LocalDate, List<TaskWithDetails>> = emptyMap(),
    val selectedDateTasks: List<TaskWithDetails> = emptyList(),
    val overdueTasks: List<TaskWithDetails> = emptyList(),
    val message: String? = null
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val viewModeFlow = MutableStateFlow(CalendarViewMode.MONTH)
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val visibleMonthFlow = MutableStateFlow(YearMonth.now())
    private val messageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CalendarUiState> = combine(
        taskRepository.observeAllTasks(),
        viewModeFlow,
        selectedDateFlow,
        visibleMonthFlow,
        messageFlow
    ) { allTasks, viewMode, selectedDate, visibleMonth, message ->
        val grouped = allTasks
            .filter { it.task.status != TaskStatus.CANCELLED }
            .groupBy { it.task.scheduledDate }
            .mapValues { (_, list) ->
                list.sortedWith(
                    compareBy<TaskWithDetails> { it.task.status == TaskStatus.COMPLETED }
                        .thenBy { it.task.startTime }
                        .thenByDescending { it.task.priority.weight }
                )
            }
        val selectedList = grouped[selectedDate].orEmpty()
        val overdue = allTasks.filter { it.task.status == TaskStatus.OVERDUE }
            .sortedBy { it.task.scheduledDate }

        CalendarUiState(
            isLoading = false,
            viewMode = viewMode,
            selectedDate = selectedDate,
            visibleMonth = visibleMonth,
            tasksByDate = grouped,
            selectedDateTasks = selectedList,
            overdueTasks = overdue,
            message = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CalendarUiState()
    )

    fun setViewMode(mode: CalendarViewMode) {
        viewModeFlow.value = mode
    }

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
        visibleMonthFlow.value = YearMonth.from(date)
    }

    fun navigatePrevious() {
        when (viewModeFlow.value) {
            CalendarViewMode.MONTH -> {
                val prev = visibleMonthFlow.value.minusMonths(1)
                visibleMonthFlow.value = prev
                selectedDateFlow.value = prev.atDay(1)
            }
            CalendarViewMode.WEEK -> {
                val prev = selectedDateFlow.value.minusWeeks(1)
                selectedDateFlow.value = prev
                visibleMonthFlow.value = YearMonth.from(prev)
            }
            CalendarViewMode.DAY -> {
                val prev = selectedDateFlow.value.minusDays(1)
                selectedDateFlow.value = prev
                visibleMonthFlow.value = YearMonth.from(prev)
            }
        }
    }

    fun navigateNext() {
        when (viewModeFlow.value) {
            CalendarViewMode.MONTH -> {
                val next = visibleMonthFlow.value.plusMonths(1)
                visibleMonthFlow.value = next
                selectedDateFlow.value = next.atDay(1)
            }
            CalendarViewMode.WEEK -> {
                val next = selectedDateFlow.value.plusWeeks(1)
                selectedDateFlow.value = next
                visibleMonthFlow.value = YearMonth.from(next)
            }
            CalendarViewMode.DAY -> {
                val next = selectedDateFlow.value.plusDays(1)
                selectedDateFlow.value = next
                visibleMonthFlow.value = YearMonth.from(next)
            }
        }
    }

    fun goToToday() {
        val today = LocalDate.now()
        selectedDateFlow.value = today
        visibleMonthFlow.value = YearMonth.from(today)
    }

    fun toggleTaskCompletion(taskId: Long) {
        viewModelScope.launch { taskRepository.toggleTaskCompletion(taskId) }
    }

    fun rescheduleTaskTo(details: TaskWithDetails, targetDate: LocalDate, targetHour: Int?) {
        viewModelScope.launch {
            val oldTask = details.task
            val newStartTime: LocalTime?
            val newEndTime: LocalTime?
            if (targetHour != null) {
                newStartTime = LocalTime.of(targetHour.coerceIn(0, 23), 0)
                val durationMinutes = if (oldTask.startTime != null && oldTask.endTime != null) {
                    Duration.between(oldTask.startTime, oldTask.endTime).toMinutes().coerceAtLeast(30L)
                } else {
                    60L
                }
                val candidateEnd = newStartTime.plusMinutes(durationMinutes)
                newEndTime = if (candidateEnd.isAfter(newStartTime)) candidateEnd else null
            } else {
                newStartTime = oldTask.startTime
                newEndTime = oldTask.endTime
            }

            taskRepository.rescheduleTask(
                taskId = oldTask.id,
                newDate = targetDate,
                newStartTime = newStartTime,
                newEndTime = newEndTime
            )
            selectedDateFlow.value = targetDate
            visibleMonthFlow.value = YearMonth.from(targetDate)
            messageFlow.value = "Moved \"${oldTask.title}\" and updated reminders"
        }
    }

    fun rescheduleAllOverdueToToday() {
        viewModelScope.launch {
            val count = taskRepository.rescheduleAllOverdueToToday()
            if (count > 0) {
                messageFlow.value = "Rescheduled $count overdue task${if (count == 1) "" else "s"} to today"
            }
        }
    }

    fun clearMessage() {
        messageFlow.value = null
    }

    companion object {
        fun weekDaysFor(date: LocalDate): List<LocalDate> {
            val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            return (0L..6L).map { monday.plusDays(it) }
        }
    }
}
