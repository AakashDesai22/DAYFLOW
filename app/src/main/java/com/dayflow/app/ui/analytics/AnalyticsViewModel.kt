package com.dayflow.app.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dayflow.app.data.repository.CategoryRepository
import com.dayflow.app.data.repository.FocusRepository
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

data class DailyBarPoint(
    val date: LocalDate,
    val dayLabel: String,
    val completed: Int,
    val total: Int
)

data class CategoryBreakdown(
    val name: String,
    val colorHex: Long,
    val completedCount: Int,
    val totalCount: Int
)

data class WeekdayStat(
    val dayName: String,
    val completedCount: Int
)

data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val dailyCompletionPercent: Int = 0,
    val monthlyCompleted: Int = 0,
    val monthlyTotal: Int = 0,
    val monthlyCompletionPercent: Int = 0,
    val totalCompleted: Int = 0,
    val totalPending: Int = 0,
    val totalOverdue: Int = 0,
    val currentStreakDays: Int = 0,
    val totalFocusMinutes: Int = 0,
    val weeklyChart: List<DailyBarPoint> = emptyList(),
    val categoryDistribution: List<CategoryBreakdown> = emptyList(),
    val mostProductiveDays: List<WeekdayStat> = emptyList()
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    taskRepository: TaskRepository,
    categoryRepository: CategoryRepository,
    focusRepository: FocusRepository
) : ViewModel() {

    val uiState: StateFlow<AnalyticsUiState> = combine(
        taskRepository.observeAllTasks(),
        categoryRepository.observeAllCategories(),
        focusRepository.observeAllSessions()
    ) { tasks, categories, sessions ->
        val today = LocalDate.now()
        val nonCancelled = tasks.filter { it.task.status != TaskStatus.CANCELLED }

        val todayTasks = nonCancelled.filter { it.task.scheduledDate == today }
        val todayDone = todayTasks.count { it.task.status == TaskStatus.COMPLETED }
        val dailyPct = if (todayTasks.isEmpty()) 0 else ((todayDone.toFloat() / todayTasks.size) * 100f).roundToInt()

        val currentMonth = YearMonth.from(today)
        val monthTasks = nonCancelled.filter { YearMonth.from(it.task.scheduledDate) == currentMonth }
        val monthDone = monthTasks.count { it.task.status == TaskStatus.COMPLETED }
        val monthPct = if (monthTasks.isEmpty()) 0 else ((monthDone.toFloat() / monthTasks.size) * 100f).roundToInt()

        val totalCompleted = nonCancelled.count { it.task.status == TaskStatus.COMPLETED }
        val totalPending = nonCancelled.count {
            it.task.status == TaskStatus.PENDING || it.task.status == TaskStatus.ONGOING
        }
        val totalOverdue = nonCancelled.count { it.task.status == TaskStatus.OVERDUE }

        val weeklyPoints = (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val dayList = nonCancelled.filter { it.task.scheduledDate == d }
            DailyBarPoint(
                date = d,
                dayLabel = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                completed = dayList.count { it.task.status == TaskStatus.COMPLETED },
                total = dayList.size
            )
        }

        val catMap = categories.associateBy { it.id }
        val catBreakdown = nonCancelled
            .groupBy { it.task.categoryId }
            .map { (catId, list) ->
                val cat = catMap[catId]
                CategoryBreakdown(
                    name = cat?.name ?: "Other",
                    colorHex = cat?.colorHex ?: 0xFF83A9D5L,
                    completedCount = list.count { it.task.status == TaskStatus.COMPLETED },
                    totalCount = list.size
                )
            }
            .sortedByDescending { it.totalCount }

        val completedDates = nonCancelled
            .filter { it.task.status == TaskStatus.COMPLETED }
            .map { it.task.scheduledDate }
            .toSet()

        var streak = 0
        var probe = if (today in completedDates) today else today.minusDays(1)
        while (probe in completedDates) {
            streak++
            probe = probe.minusDays(1)
        }

        val weekdayStats = DayOfWeek.entries.map { dow ->
            val count = nonCancelled.count {
                it.task.status == TaskStatus.COMPLETED && it.task.scheduledDate.dayOfWeek == dow
            }
            WeekdayStat(
                dayName = dow.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                completedCount = count
            )
        }.sortedByDescending { it.completedCount }

        val focusMinutes = (sessions.sumOf { it.durationSeconds } / 60L).toInt()

        AnalyticsUiState(
            isLoading = false,
            dailyCompletionPercent = dailyPct,
            monthlyCompleted = monthDone,
            monthlyTotal = monthTasks.size,
            monthlyCompletionPercent = monthPct,
            totalCompleted = totalCompleted,
            totalPending = totalPending,
            totalOverdue = totalOverdue,
            currentStreakDays = streak,
            totalFocusMinutes = focusMinutes,
            weeklyChart = weeklyPoints,
            categoryDistribution = catBreakdown,
            mostProductiveDays = weekdayStats
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AnalyticsUiState()
    )
}
