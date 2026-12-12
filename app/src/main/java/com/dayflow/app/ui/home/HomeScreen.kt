package com.dayflow.app.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayflow.app.core.designsystem.DangerRed
import com.dayflow.app.core.designsystem.DayflowGlassButton
import com.dayflow.app.core.designsystem.DayflowGlassCard
import com.dayflow.app.core.designsystem.DayflowGlassIconButton
import com.dayflow.app.core.designsystem.DayflowGlassProgressCard
import com.dayflow.app.core.designsystem.DayflowGlassSectionHeader
import com.dayflow.app.core.designsystem.DayflowGlassStatCard
import com.dayflow.app.core.designsystem.DayflowGlassTaskCard
import com.dayflow.app.core.designsystem.DayflowRadius
import com.dayflow.app.core.designsystem.DayflowSpacing
import com.dayflow.app.core.designsystem.DayflowSwipeToDeleteContainer
import com.dayflow.app.core.designsystem.EmptyStateCard
import com.dayflow.app.core.designsystem.SageGreen
import com.dayflow.app.core.designsystem.SoftBlue
import com.dayflow.app.core.designsystem.WarningAmber
import com.dayflow.app.core.designsystem.badgeColor
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails

@Composable
fun HomeScreen(
    onOpenQuickAdd: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenTask: (TaskWithDetails) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenCalendarOverdue: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = DayflowSpacing.lg,
            end = DayflowSpacing.lg,
            top = DayflowSpacing.md,
            bottom = DayflowSpacing.bottomBarClearance
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${DateTimeUtils.greetingForHour()}, ${state.userName}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = DateTimeUtils.formatFullDate(state.today),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DayflowGlassIconButton(
                        onClick = onOpenSearch,
                        icon = Icons.Rounded.Search,
                        contentDescription = "Search"
                    )
                    DayflowGlassButton(
                        onClick = onOpenQuickAdd,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quick Add")
                    }
                }
            }
        }

        item {
            DayflowGlassProgressCard(
                title = "Today's Flow",
                subtitle = "Your Day. Your Plan. Your Flow.",
                completionPercent = state.completionPercent,
                completedCount = state.completedTodayCount,
                pendingCount = state.pendingTodayCount,
                overdueCount = state.overdueCount,
                onOverdueClick = onOpenCalendarOverdue
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DayflowGlassStatCard(
                    value = "${state.completedThisWeekCount} done",
                    label = "7-day analytics",
                    icon = Icons.Rounded.Analytics,
                    accentColor = SoftBlue,
                    onClick = onOpenAnalytics,
                    modifier = Modifier.weight(1f)
                )
                DayflowGlassStatCard(
                    value = "${state.focusMinutesToday} min",
                    label = "Focus mode",
                    icon = Icons.Rounded.Timer,
                    accentColor = SageGreen,
                    onClick = onOpenFocus,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.overdueCount > 0) {
            item {
                DayflowGlassCard(
                    onClick = onOpenCalendarOverdue,
                    tintColor = DangerRed.copy(alpha = 0.14f),
                    cornerRadius = DayflowRadius.md,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${state.overdueCount} overdue task${if (state.overdueCount == 1) "" else "s"} waiting",
                                style = MaterialTheme.typography.titleSmall,
                                color = DangerRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Reschedule",
                            style = MaterialTheme.typography.labelLarge,
                            color = DangerRed
                        )
                    }
                }
            }
        }

        if (state.focusTasks.isNotEmpty()) {
            item {
                DayflowGlassSectionHeader(
                    title = "Top Focus Tasks",
                    icon = Icons.Rounded.Bolt,
                    iconTint = WarningAmber
                )
            }
            items(state.focusTasks, key = { "focus_${it.task.id}" }) { details ->
                val statusTint = details.task.status.badgeColor()
                val ringColor by animateColorAsState(
                    targetValue = if (details.task.status == TaskStatus.COMPLETED) com.dayflow.app.core.designsystem.SuccessGreen else statusTint,
                    label = "focusRing"
                )
                DayflowGlassCard(
                    modifier = Modifier.animateItem(),
                    onClick = { onOpenTask(details) },
                    cornerRadius = DayflowRadius.md,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(details.task.priority.badgeColor())
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = details.task.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${details.task.priority.label} • ${DateTimeUtils.formatTimeRange(details.task.startTime, details.task.endTime)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (details.task.status == TaskStatus.OVERDUE) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .border(2.dp, ringColor, CircleShape)
                                .clickable { viewModel.toggleTaskCompletion(details.task.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.Transparent)
                            )
                        }
                    }
                }
            }
        }

        item {
            DayflowGlassSectionHeader(title = "Today's Tasks (${state.todayTasks.size})")
        }
        if (state.todayTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.TaskAlt,
                    title = "No tasks for today",
                    subtitle = "Add your key priorities to build momentum.",
                    actionLabel = "Add Task",
                    onAction = onOpenQuickAdd
                )
            }
        } else {
            items(state.todayTasks, key = { "today_${it.task.id}" }) { details ->
                DayflowSwipeToDeleteContainer(
                    itemKey = "today_${details.task.id}",
                    onDelete = { onDeleteTask(details.task.id) },
                    modifier = Modifier.animateItem()
                ) { clickGuard ->
                    DayflowGlassTaskCard(
                        details = details,
                        onToggleComplete = { viewModel.toggleTaskCompletion(details.task.id) },
                        onClick = clickGuard { onOpenTask(details) },
                        onDeleteClick = { onDeleteTask(details.task.id) }
                    )
                }
            }
        }

        if (state.upcomingTasks.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                DayflowGlassSectionHeader(title = "Upcoming")
            }
            items(state.upcomingTasks, key = { "upcoming_${it.task.id}" }) { details ->
                DayflowSwipeToDeleteContainer(
                    itemKey = "upcoming_${details.task.id}",
                    onDelete = { onDeleteTask(details.task.id) },
                    modifier = Modifier.animateItem()
                ) { clickGuard ->
                    DayflowGlassTaskCard(
                        details = details,
                        showDate = true,
                        onToggleComplete = { viewModel.toggleTaskCompletion(details.task.id) },
                        onClick = clickGuard { onOpenTask(details) },
                        onDeleteClick = { onDeleteTask(details.task.id) }
                    )
                }
            }
        }
    }
}
