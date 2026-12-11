package com.dayflow.app.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.unit.ColorProvider
import com.dayflow.app.data.local.dao.TaskDao
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun taskDao(): TaskDao
    fun taskRepository(): TaskRepository
}

data class WidgetSnapshot(
    val today: LocalDate,
    val todayTasks: List<TaskWithDetails>,
    val upcomingTasks: List<TaskWithDetails>,
    val completedCount: Int,
    val totalCount: Int,
    val remainingCount: Int
) {
    val progress: Float
        get() = if (totalCount == 0) 0f else (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}

object WidgetDataLoader {
    suspend fun load(context: Context): WidgetSnapshot {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val taskDao = entryPoint.taskDao()
        val today = LocalDate.now()
        val todayTasks = sortTodayTasks(taskDao.getTasksForDateSync(today))
        val upcoming = taskDao.getUpcomingTasksSync(today).take(3)
        return buildSnapshot(today, todayTasks, upcoming)
    }

    fun observe(context: Context): Flow<WidgetSnapshot> {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val taskDao = entryPoint.taskDao()
        return taskDao.observeAllTasksWithDetails().map { allTasks ->
            val today = LocalDate.now()
            val todayTasks = sortTodayTasks(allTasks.filter { it.task.scheduledDate == today })
            val upcoming = allTasks.filter {
                it.task.scheduledDate.isAfter(today) &&
                    (it.task.status == TaskStatus.PENDING || it.task.status == TaskStatus.ONGOING)
            }.sortedWith(
                compareBy<TaskWithDetails> { it.task.scheduledDate }
                    .thenBy { it.task.startTime }
            ).take(3)
            buildSnapshot(today, todayTasks, upcoming)
        }
    }

    private fun sortTodayTasks(tasks: List<TaskWithDetails>): List<TaskWithDetails> {
        return tasks
            .filter { it.task.status != TaskStatus.CANCELLED }
            .sortedWith(
                compareBy<TaskWithDetails> { it.task.status == TaskStatus.COMPLETED }
                    .thenBy { it.task.startTime }
                    .thenByDescending { it.task.priority.weight }
            )
    }

    private fun buildSnapshot(
        today: LocalDate,
        todayTasks: List<TaskWithDetails>,
        upcoming: List<TaskWithDetails>
    ): WidgetSnapshot {
        val completed = todayTasks.count { it.task.status == TaskStatus.COMPLETED }
        val total = todayTasks.size
        return WidgetSnapshot(
            today = today,
            todayTasks = todayTasks,
            upcomingTasks = upcoming,
            completedCount = completed,
            totalCount = total,
            remainingCount = (total - completed).coerceAtLeast(0)
        )
    }
}

object WidgetPalette {
    val glassBorder: ColorProvider = DayNightColorProvider(
        day = Color(0xCCFFFFFF),
        night = Color(0x389BB8F0)
    )
    val glassShell: ColorProvider = DayNightColorProvider(
        day = Color(0xEBEEF4FD),
        night = Color(0xEB151D30)
    )
    val glassInnerCard: ColorProvider = DayNightColorProvider(
        day = Color(0xD9FFFFFF),
        night = Color(0xCC212B42)
    )
    val glassChip: ColorProvider = DayNightColorProvider(
        day = Color(0xBFE2EBFA),
        night = Color(0xB32C3855)
    )
    val primary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF28375E),
        night = Color(0xFF9EC0FF)
    )
    val onPrimary: ColorProvider = DayNightColorProvider(
        day = Color(0xFFFFFFFF),
        night = Color(0xFF101726)
    )
    val accent: ColorProvider = DayNightColorProvider(
        day = Color(0xFF5D7FE0),
        night = Color(0xFF9EB9FF)
    )
    val secondary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF66AD91),
        night = Color(0xFF79C7A8)
    )
    val textPrimary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF172036),
        night = Color(0xFFF3F6FC)
    )
    val textSecondary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF5E6A85),
        night = Color(0xFFA7B3CC)
    )
    val progressTrack: ColorProvider = DayNightColorProvider(
        day = Color(0x3328375E),
        night = Color(0x33FFFFFF)
    )
    val success: ColorProvider = DayNightColorProvider(
        day = Color(0xFF4CA87B),
        night = Color(0xFF6CD1A0)
    )
    val warning: ColorProvider = DayNightColorProvider(
        day = Color(0xFFE5A446),
        night = Color(0xFFF2BC6B)
    )
    val danger: ColorProvider = DayNightColorProvider(
        day = Color(0xFFE06D6D),
        night = Color(0xFFF08A8A)
    )

    fun priorityColor(priority: TaskPriority): ColorProvider = when (priority) {
        TaskPriority.LOW -> secondary
        TaskPriority.MEDIUM -> accent
        TaskPriority.HIGH -> warning
        TaskPriority.URGENT -> danger
    }
}
