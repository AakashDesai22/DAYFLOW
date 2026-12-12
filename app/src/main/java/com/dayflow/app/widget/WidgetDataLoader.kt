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
    // Layered translucent tonal surfaces aligned with DAYFLOW V2.0 palette
    val glassBorder: ColorProvider = DayNightColorProvider(
        day = Color(0xD9FFFFFF),
        night = Color(0x3883A9D5)
    )
    val glassShell: ColorProvider = DayNightColorProvider(
        day = Color(0xEDE7F0FA),
        night = Color(0xED131A2D)
    )
    val glassInnerCard: ColorProvider = DayNightColorProvider(
        day = Color(0xD9FFFFFF),
        night = Color(0xCC1E273F)
    )
    val glassChip: ColorProvider = DayNightColorProvider(
        day = Color(0xCCDFE8F9),
        night = Color(0xB8283452)
    )
    val primary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF202A44),
        night = Color(0xFF83A9D5)
    )
    val onPrimary: ColorProvider = DayNightColorProvider(
        day = Color(0xFFFFFFFF),
        night = Color(0xFF0E1422)
    )
    val accent: ColorProvider = DayNightColorProvider(
        day = Color(0xFF83A9D5),
        night = Color(0xFFC8BDF2)
    )
    val secondary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF86A995),
        night = Color(0xFF86A995)
    )
    val textPrimary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF172038),
        night = Color(0xFFF3F6FC)
    )
    val textSecondary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF5E6A85),
        night = Color(0xFFA2AFC9)
    )
    val progressTrack: ColorProvider = DayNightColorProvider(
        day = Color(0x2E202A44),
        night = Color(0x33FFFFFF)
    )
    val success: ColorProvider = DayNightColorProvider(
        day = Color(0xFF63B58A),
        night = Color(0xFF63B58A)
    )
    val warning: ColorProvider = DayNightColorProvider(
        day = Color(0xFFE8AF58),
        night = Color(0xFFE8AF58)
    )
    val danger: ColorProvider = DayNightColorProvider(
        day = Color(0xFFE47777),
        night = Color(0xFFE47777)
    )

    val ongoing: ColorProvider = DayNightColorProvider(
        day = Color(0xFFA99AD8),
        night = Color(0xFFA99AD8)
    )
    val muted: ColorProvider = DayNightColorProvider(
        day = Color(0xFF8A94A6),
        night = Color(0xFF8A94A6)
    )

    fun priorityColor(priority: TaskPriority): ColorProvider = when (priority) {
        TaskPriority.LOW -> secondary
        TaskPriority.MEDIUM -> accent
        TaskPriority.HIGH -> warning
        TaskPriority.URGENT -> danger
    }

    fun statusColor(status: TaskStatus): ColorProvider = when (status) {
        TaskStatus.PENDING -> accent
        TaskStatus.ONGOING -> ongoing
        TaskStatus.COMPLETED -> success
        TaskStatus.OVERDUE -> danger
        TaskStatus.CANCELLED -> muted
    }
}
