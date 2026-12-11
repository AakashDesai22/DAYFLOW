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
        val todayTasks = taskDao.getTasksForDateSync(today)
            .filter { it.task.status != TaskStatus.CANCELLED }
            .sortedWith(
                compareBy<TaskWithDetails> { it.task.status == TaskStatus.COMPLETED }
                    .thenBy { it.task.startTime }
                    .thenByDescending { it.task.priority.weight }
            )
        val upcoming = taskDao.getUpcomingTasksSync(today).take(3)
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
    val surface: ColorProvider = DayNightColorProvider(
        day = Color(0xFFFFFFFF),
        night = Color(0xFF202733)
    )
    val surfaceVariant: ColorProvider = DayNightColorProvider(
        day = Color(0xFFF6F7F9),
        night = Color(0xFF141922)
    )
    val primary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF202A44),
        night = Color(0xFF83A9D5)
    )
    val onPrimary: ColorProvider = DayNightColorProvider(
        day = Color(0xFFFFFFFF),
        night = Color(0xFF141922)
    )
    val secondary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF86A995),
        night = Color(0xFF86A995)
    )
    val accent: ColorProvider = DayNightColorProvider(
        day = Color(0xFF83A9D5),
        night = Color(0xFF83A9D5)
    )
    val textPrimary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF161C2B),
        night = Color(0xFFF2F5FA)
    )
    val textSecondary: ColorProvider = DayNightColorProvider(
        day = Color(0xFF636D82),
        night = Color(0xFFA2ACC0)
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

    fun priorityColor(priority: TaskPriority): ColorProvider = when (priority) {
        TaskPriority.LOW -> secondary
        TaskPriority.MEDIUM -> accent
        TaskPriority.HIGH -> warning
        TaskPriority.URGENT -> danger
    }
}
