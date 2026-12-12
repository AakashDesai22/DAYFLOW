package com.dayflow.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayflow.app.core.designsystem.DangerRed
import com.dayflow.app.core.designsystem.DayflowButtonStyle
import com.dayflow.app.core.designsystem.DayflowGlassButton
import com.dayflow.app.core.designsystem.DayflowGlassCard
import com.dayflow.app.core.designsystem.DayflowGlassChip
import com.dayflow.app.core.designsystem.DayflowGlassDialog
import com.dayflow.app.core.designsystem.DayflowGlassIconButton
import com.dayflow.app.core.designsystem.DayflowGlassSectionHeader
import com.dayflow.app.core.designsystem.DayflowGlassSegmentedRow
import com.dayflow.app.core.designsystem.DayflowGlassTaskCard
import com.dayflow.app.core.designsystem.DayflowRadius
import com.dayflow.app.core.designsystem.DayflowSpacing
import com.dayflow.app.core.designsystem.EmptyStateCard
import com.dayflow.app.core.designsystem.LocalDayflowColors
import com.dayflow.app.core.designsystem.OngoingLavender
import com.dayflow.app.core.designsystem.SoftBlue
import com.dayflow.app.core.designsystem.StatusBadge
import com.dayflow.app.core.designsystem.SuccessGreen
import com.dayflow.app.core.designsystem.badgeColor
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private sealed interface DropTargetKey {
    data class DateCell(val date: LocalDate) : DropTargetKey
    data class TimeSlot(val date: LocalDate, val hour: Int) : DropTargetKey
}

private data class PendingDropConfirmation(
    val task: TaskWithDetails,
    val targetDate: LocalDate,
    val targetHour: Int?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onOpenTask: (TaskWithDetails) -> Unit,
    onCreateTaskForDate: (LocalDate) -> Unit,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val dropTargets = remember { mutableStateMapOf<DropTargetKey, Rect>() }
    var rootOffset by remember { mutableStateOf(Offset.Zero) }
    var draggingTask by remember { mutableStateOf<TaskWithDetails?>(null) }
    var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
    var hoveredTarget by remember { mutableStateOf<DropTargetKey?>(null) }
    var pendingConfirmation by remember { mutableStateOf<PendingDropConfirmation?>(null) }
    var overdueDatePickerTask by remember { mutableStateOf<TaskWithDetails?>(null) }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    LaunchedEffect(state.viewMode, state.visibleMonth, state.selectedDate) {
        dropTargets.clear()
    }

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .onGloballyPositioned { coords ->
                rootOffset = coords.positionInRoot()
            }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = DayflowSpacing.lg,
                end = DayflowSpacing.lg,
                top = DayflowSpacing.md,
                bottom = DayflowSpacing.bottomBarClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Calendar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        DayflowGlassChip(
                            label = "Today",
                            selected = state.selectedDate == LocalDate.now(),
                            onClick = viewModel::goToToday
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    DayflowGlassSegmentedRow(
                        options = CalendarViewMode.entries.map { it.label },
                        selectedIndex = CalendarViewMode.entries.indexOf(state.viewMode),
                        onSelect = { idx -> viewModel.setViewMode(CalendarViewMode.entries[idx]) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DayflowGlassIconButton(
                            onClick = viewModel::navigatePrevious,
                            icon = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous",
                            size = 38.dp
                        )
                        val headerText = when (state.viewMode) {
                            CalendarViewMode.MONTH -> DateTimeUtils.formatMonthYear(state.visibleMonth.atDay(1))
                            CalendarViewMode.WEEK -> {
                                val days = CalendarViewModel.weekDaysFor(state.selectedDate)
                                "${DateTimeUtils.formatDate(days.first())} – ${DateTimeUtils.formatDate(days.last())}"
                            }
                            CalendarViewMode.DAY -> DateTimeUtils.formatFullDate(state.selectedDate)
                        }
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        DayflowGlassIconButton(
                            onClick = viewModel::navigateNext,
                            icon = Icons.Rounded.ChevronRight,
                            contentDescription = "Next",
                            size = 38.dp
                        )
                    }
                }
            }

            item {
                when (state.viewMode) {
                    CalendarViewMode.MONTH -> {
                        MonthGridCard(
                            visibleMonth = state.visibleMonth,
                            selectedDate = state.selectedDate,
                            tasksByDate = state.tasksByDate,
                            hoveredTarget = hoveredTarget,
                            onRegisterTarget = { key, rect -> dropTargets[key] = rect },
                            onSelectDate = viewModel::selectDate
                        )
                    }
                    CalendarViewMode.WEEK -> {
                        WeekGridCard(
                            selectedDate = state.selectedDate,
                            tasksByDate = state.tasksByDate,
                            hoveredTarget = hoveredTarget,
                            onRegisterTarget = { key, rect -> dropTargets[key] = rect },
                            onSelectDate = viewModel::selectDate,
                            onOpenTask = onOpenTask,
                            onStartDrag = { task, pointerRoot ->
                                draggingTask = task
                                dragPointerRoot = pointerRoot
                            },
                            onMoveDrag = { delta ->
                                dragPointerRoot += delta
                                hoveredTarget = dropTargets.entries.firstOrNull { it.value.contains(dragPointerRoot) }?.key
                            },
                            onEndDrag = {
                                val task = draggingTask
                                val target = hoveredTarget
                                if (task != null && target != null) {
                                    when (target) {
                                        is DropTargetKey.DateCell -> pendingConfirmation = PendingDropConfirmation(task, target.date, null)
                                        is DropTargetKey.TimeSlot -> pendingConfirmation = PendingDropConfirmation(task, target.date, target.hour)
                                    }
                                }
                                draggingTask = null
                                hoveredTarget = null
                            }
                        )
                    }
                    CalendarViewMode.DAY -> {
                        DayTimelineCard(
                            date = state.selectedDate,
                            tasks = state.selectedDateTasks,
                            hoveredTarget = hoveredTarget,
                            onRegisterTarget = { key, rect -> dropTargets[key] = rect },
                            onOpenTask = onOpenTask,
                            onToggleComplete = viewModel::toggleTaskCompletion,
                            onStartDrag = { task, pointerRoot ->
                                draggingTask = task
                                dragPointerRoot = pointerRoot
                            },
                            onMoveDrag = { delta ->
                                dragPointerRoot += delta
                                hoveredTarget = dropTargets.entries.firstOrNull { it.value.contains(dragPointerRoot) }?.key
                            },
                            onEndDrag = {
                                val task = draggingTask
                                val target = hoveredTarget
                                if (task != null && target != null) {
                                    when (target) {
                                        is DropTargetKey.DateCell -> pendingConfirmation = PendingDropConfirmation(task, target.date, null)
                                        is DropTargetKey.TimeSlot -> pendingConfirmation = PendingDropConfirmation(task, target.date, target.hour)
                                    }
                                }
                                draggingTask = null
                                hoveredTarget = null
                            }
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Tip: Long-press and drag any task onto a date or time slot to reschedule.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (state.viewMode != CalendarViewMode.DAY) {
                item {
                    DayflowGlassSectionHeader(
                        title = DateTimeUtils.formatFullDate(state.selectedDate),
                        trailing = {
                            DayflowGlassChip(
                                label = "Add",
                                selected = false,
                                leadingIcon = Icons.Rounded.Add,
                                onClick = { onCreateTaskForDate(state.selectedDate) }
                            )
                        }
                    )
                }

                if (state.selectedDateTasks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.CalendarMonth,
                            title = "No tasks on ${DateTimeUtils.formatDate(state.selectedDate)}",
                            subtitle = "Tap Add to schedule a task for this day."
                        )
                    }
                } else {
                    items(state.selectedDateTasks, key = { "cal_${it.task.id}" }) { details ->
                        DraggableTaskAgendaCard(
                            details = details,
                            onToggleComplete = { viewModel.toggleTaskCompletion(details.task.id) },
                            onClick = { onOpenTask(details) },
                            onStartDrag = { pointerRoot ->
                                draggingTask = details
                                dragPointerRoot = pointerRoot
                            },
                            onMoveDrag = { delta ->
                                dragPointerRoot += delta
                                hoveredTarget = dropTargets.entries.firstOrNull { it.value.contains(dragPointerRoot) }?.key
                            },
                            onEndDrag = {
                                val task = draggingTask
                                val target = hoveredTarget
                                if (task != null && target != null) {
                                    when (target) {
                                        is DropTargetKey.DateCell -> pendingConfirmation = PendingDropConfirmation(task, target.date, null)
                                        is DropTargetKey.TimeSlot -> pendingConfirmation = PendingDropConfirmation(task, target.date, target.hour)
                                    }
                                }
                                draggingTask = null
                                hoveredTarget = null
                            }
                        )
                    }
                }
            }

            if (state.overdueTasks.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    DayflowGlassSectionHeader(
                        title = "Overdue (${state.overdueTasks.size})",
                        icon = Icons.Rounded.Warning,
                        iconTint = DangerRed,
                        trailing = {
                            DayflowGlassChip(
                                label = "All to Today",
                                selected = false,
                                leadingIcon = Icons.Rounded.EventRepeat,
                                onClick = viewModel::rescheduleAllOverdueToToday
                            )
                        }
                    )
                }

                items(state.overdueTasks, key = { "overdue_${it.task.id}" }) { details ->
                    DayflowGlassCard(
                        onClick = { onOpenTask(details) },
                        cornerRadius = DayflowRadius.md,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(details.task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Was due ${DateTimeUtils.formatDate(details.task.scheduledDate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DangerRed
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DayflowGlassChip(
                                    label = "Today",
                                    selected = false,
                                    onClick = { viewModel.rescheduleTaskTo(details, LocalDate.now(), null) }
                                )
                                DayflowGlassChip(
                                    label = "Pick",
                                    selected = false,
                                    onClick = { overdueDatePickerTask = details }
                                )
                            }
                        }
                    }
                }
            }
        }

        draggingTask?.let { task ->
            val localPos = dragPointerRoot - rootOffset
            Surface(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (localPos.x - 120f).roundToInt(),
                            (localPos.y - 60f).roundToInt()
                        )
                    },
                shape = RoundedCornerShape(DayflowRadius.md),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.DragIndicator, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = task.task.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp)
        )
    }

    pendingConfirmation?.let { pending ->
        val newTimeLabel = pending.targetHour?.let { DateTimeUtils.formatTime(LocalTime.of(it, 0)) }
            ?: DateTimeUtils.formatTime(pending.task.task.startTime)
        DayflowGlassDialog(
            onDismissRequest = { pendingConfirmation = null },
            title = "Reschedule task?",
            confirmButton = {
                DayflowGlassButton(onClick = {
                    viewModel.rescheduleTaskTo(pending.task, pending.targetDate, pending.targetHour)
                    pendingConfirmation = null
                }) { Text("Move") }
            },
            dismissButton = {
                DayflowGlassButton(
                    onClick = { pendingConfirmation = null },
                    style = DayflowButtonStyle.TONAL
                ) { Text("Cancel") }
            }
        ) {
            Text(
                "Move \"${pending.task.task.title}\" to ${DateTimeUtils.formatFullDate(pending.targetDate)} ($newTimeLabel)? Reminders will be updated automatically.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    overdueDatePickerTask?.let { details ->
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { overdueDatePickerTask = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.rescheduleTaskTo(details, picked, null)
                    }
                    overdueDatePickerTask = null
                }) { Text("Reschedule") }
            },
            dismissButton = {
                TextButton(onClick = { overdueDatePickerTask = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun MonthGridCard(
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    tasksByDate: Map<LocalDate, List<TaskWithDetails>>,
    hoveredTarget: DropTargetKey?,
    onRegisterTarget: (DropTargetKey, Rect) -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val firstDay = visibleMonth.atDay(1)
    val leadingEmpty = (firstDay.dayOfWeek.value - 1)
    val daysInMonth = visibleMonth.lengthOfMonth()
    val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7
    val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    DayflowGlassCard(elevated = true, contentPadding = PaddingValues(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            dayNames.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        val rows = totalCells / 7
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 0 until 7) {
                    val idx = row * 7 + col
                    val dayNum = idx - leadingEmpty + 1
                    if (dayNum in 1..daysInMonth) {
                        val cellDate = visibleMonth.atDay(dayNum)
                        val dayTasks = tasksByDate[cellDate].orEmpty()
                        val isToday = cellDate == today
                        val isSelected = cellDate == selectedDate
                        val targetKey = DropTargetKey.DateCell(cellDate)
                        val isHovered = hoveredTarget == targetKey

                        val cellBg = when {
                            isHovered -> SoftBlue.copy(alpha = 0.30f)
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.Transparent
                        }
                        val textColor = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.95f)
                                .onGloballyPositioned { coords ->
                                    onRegisterTarget(targetKey, coords.boundsInRoot())
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(cellBg)
                                .then(
                                    if (isHovered) Modifier.border(2.dp, SoftBlue, RoundedCornerShape(12.dp))
                                    else Modifier
                                )
                                .clickable { onSelectDate(cellDate) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dayNum.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = textColor
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                dayTasks.take(3).forEach { item ->
                                    val dotColor = when (item.task.status) {
                                        TaskStatus.COMPLETED -> SuccessGreen
                                        TaskStatus.OVERDUE -> DangerRed
                                        TaskStatus.ONGOING -> OngoingLavender
                                        else -> item.category?.let { Color(it.colorHex) } ?: SoftBlue
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else dotColor)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun WeekGridCard(
    selectedDate: LocalDate,
    tasksByDate: Map<LocalDate, List<TaskWithDetails>>,
    hoveredTarget: DropTargetKey?,
    onRegisterTarget: (DropTargetKey, Rect) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onOpenTask: (TaskWithDetails) -> Unit,
    onStartDrag: (TaskWithDetails, Offset) -> Unit,
    onMoveDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit
) {
    val today = LocalDate.now()
    val weekDays = remember(selectedDate) { CalendarViewModel.weekDaysFor(selectedDate) }
    val timeBlocks = listOf(8, 10, 12, 14, 16, 18, 20)
    val ext = LocalDayflowColors.current

    DayflowGlassCard(elevated = true, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekDays.forEach { day ->
                val targetKey = DropTargetKey.DateCell(day)
                val isHovered = hoveredTarget == targetKey
                val isSelected = day == selectedDate
                val isToday = day == today
                val dayTasks = tasksByDate[day].orEmpty()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { onRegisterTarget(targetKey, it.boundsInRoot()) }
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isHovered -> SoftBlue.copy(alpha = 0.30f)
                                isSelected -> MaterialTheme.colorScheme.primary
                                isToday -> MaterialTheme.colorScheme.primaryContainer
                                else -> ext.glassSurface
                            }
                        )
                        .clickable { onSelectDate(day) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        dayTasks.take(3).forEach { item ->
                            val weekDotColor = when (item.task.status) {
                                TaskStatus.COMPLETED -> SuccessGreen
                                TaskStatus.OVERDUE -> DangerRed
                                TaskStatus.ONGOING -> OngoingLavender
                                else -> item.category?.let { Color(it.colorHex) } ?: SoftBlue
                            }
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) Color.White else weekDotColor)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Time Slots (${DateTimeUtils.formatDate(selectedDate)})",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))

        val dayTasks = tasksByDate[selectedDate].orEmpty()
        timeBlocks.forEach { blockHour ->
            val slotKey = DropTargetKey.TimeSlot(selectedDate, blockHour)
            val isHovered = hoveredTarget == slotKey
            val slotTasks = dayTasks.filter { t ->
                val h = t.task.startTime?.hour
                h != null && h >= blockHour && h < blockHour + 2
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { onRegisterTarget(slotKey, it.boundsInRoot()) }
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isHovered) SoftBlue.copy(alpha = 0.24f) else ext.glassSurface.copy(alpha = 0.55f))
                    .border(
                        width = if (isHovered) 1.5.dp else 0.7.dp,
                        color = if (isHovered) SoftBlue else ext.cardBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateTimeUtils.formatTime(LocalTime.of(blockHour, 0)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(70.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (slotTasks.isEmpty()) {
                        Text(
                            text = "Available slot",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    } else {
                        slotTasks.forEach { details ->
                            MiniDraggableSlotChip(
                                details = details,
                                onClick = { onOpenTask(details) },
                                onStartDrag = { ptr -> onStartDrag(details, ptr) },
                                onMoveDrag = onMoveDrag,
                                onEndDrag = onEndDrag
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(5.dp))
        }
    }
}

@Composable
private fun DayTimelineCard(
    date: LocalDate,
    tasks: List<TaskWithDetails>,
    hoveredTarget: DropTargetKey?,
    onRegisterTarget: (DropTargetKey, Rect) -> Unit,
    onOpenTask: (TaskWithDetails) -> Unit,
    onToggleComplete: (Long) -> Unit,
    onStartDrag: (TaskWithDetails, Offset) -> Unit,
    onMoveDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit
) {
    val anytimeTasks = tasks.filter { it.task.startTime == null }
    val hours = (6..22).toList()
    val ext = LocalDayflowColors.current

    DayflowGlassCard(elevated = true, contentPadding = PaddingValues(14.dp)) {
        if (anytimeTasks.isNotEmpty()) {
            Text("Anytime", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(6.dp))
            anytimeTasks.forEach { details ->
                MiniDraggableSlotChip(
                    details = details,
                    onClick = { onOpenTask(details) },
                    onStartDrag = { ptr -> onStartDrag(details, ptr) },
                    onMoveDrag = onMoveDrag,
                    onEndDrag = onEndDrag
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        hours.forEach { hour ->
            val slotKey = DropTargetKey.TimeSlot(date, hour)
            val isHovered = hoveredTarget == slotKey
            val hourTasks = tasks.filter { it.task.startTime?.hour == hour }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { onRegisterTarget(slotKey, it.boundsInRoot()) }
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isHovered) SoftBlue.copy(alpha = 0.24f) else ext.glassSurface.copy(alpha = 0.5f))
                    .border(
                        width = if (isHovered) 1.5.dp else 0.7.dp,
                        color = if (isHovered) SoftBlue else ext.cardBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateTimeUtils.formatTime(LocalTime.of(hour, 0)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(68.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    hourTasks.forEach { details ->
                        MiniDraggableSlotChip(
                            details = details,
                            onClick = { onOpenTask(details) },
                            onStartDrag = { ptr -> onStartDrag(details, ptr) },
                            onMoveDrag = onMoveDrag,
                            onEndDrag = onEndDrag,
                            onToggleComplete = { onToggleComplete(details.task.id) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun MiniDraggableSlotChip(
    details: TaskWithDetails,
    onClick: () -> Unit,
    onStartDrag: (Offset) -> Unit,
    onMoveDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
    onToggleComplete: (() -> Unit)? = null
) {
    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val catColor = details.category?.let { Color(it.colorHex) } ?: SoftBlue
    val isDone = details.task.status == TaskStatus.COMPLETED

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = catColor.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, catColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { itemCoords = it }
            .pointerInput(details.task.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        val rootPos = (itemCoords?.positionInRoot() ?: Offset.Zero) + localOffset
                        onStartDrag(rootPos)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onMoveDrag(dragAmount)
                    },
                    onDragEnd = { onEndDrag() },
                    onDragCancel = { onEndDrag() }
                )
            }
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = "Drag",
                tint = catColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = details.task.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall.copy(
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            StatusBadge(label = details.task.status.label, color = details.task.status.badgeColor())
            if (onToggleComplete != null) {
                Spacer(modifier = Modifier.width(4.dp))
                DayflowGlassChip(
                    label = if (isDone) "Undo" else "Done",
                    selected = isDone,
                    onClick = onToggleComplete
                )
            }
        }
    }
}

@Composable
private fun DraggableTaskAgendaCard(
    details: TaskWithDetails,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    onStartDrag: (Offset) -> Unit,
    onMoveDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit
) {
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords = it }
            .pointerInput(details.task.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        val rootPos = (coords?.positionInRoot() ?: Offset.Zero) + localOffset
                        onStartDrag(rootPos)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onMoveDrag(dragAmount)
                    },
                    onDragEnd = { onEndDrag() },
                    onDragCancel = { onEndDrag() }
                )
            }
    ) {
        DayflowGlassTaskCard(
            details = details,
            onToggleComplete = onToggleComplete,
            onClick = onClick
        )
    }
}
