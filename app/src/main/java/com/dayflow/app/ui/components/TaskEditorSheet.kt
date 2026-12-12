package com.dayflow.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dayflow.app.core.designsystem.DayflowButtonStyle
import com.dayflow.app.core.designsystem.DayflowGlassBottomSheet
import com.dayflow.app.core.designsystem.DayflowGlassButton
import com.dayflow.app.core.designsystem.DayflowGlassChip
import com.dayflow.app.core.designsystem.DayflowGlassDialog
import com.dayflow.app.core.designsystem.DayflowGlassIconButton
import com.dayflow.app.core.designsystem.DayflowGlassTextField
import com.dayflow.app.core.designsystem.WarningAmber
import com.dayflow.app.core.designsystem.badgeColor
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.data.local.entity.CategoryEntity
import com.dayflow.app.data.local.entity.TaskEntity
import com.dayflow.app.data.repository.ReminderDraft
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.RecurrenceRule
import com.dayflow.app.domain.model.RecurrenceType
import com.dayflow.app.domain.model.ReminderType
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    categories: List<CategoryEntity>,
    initialTask: TaskWithDetails? = null,
    initialDate: LocalDate = LocalDate.now(),
    startInQuickMode: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        task: TaskEntity,
        subtasks: List<String>,
        reminderDrafts: List<ReminderDraft>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialTask != null

    var title by remember { mutableStateOf(initialTask?.task?.title ?: "") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var description by remember { mutableStateOf(initialTask?.task?.description ?: "") }
    var scheduledDate by remember { mutableStateOf(initialTask?.task?.scheduledDate ?: initialDate) }
    var startTime by remember { mutableStateOf(initialTask?.task?.startTime) }
    var endTime by remember { mutableStateOf(initialTask?.task?.endTime) }
    var priority by remember { mutableStateOf(initialTask?.task?.priority ?: TaskPriority.MEDIUM) }
    var categoryId by remember {
        mutableStateOf(
            initialTask?.task?.categoryId ?: categories.firstOrNull()?.id ?: 1L
        )
    }
    var recurrenceType by remember {
        mutableStateOf(initialTask?.task?.recurrenceRule?.type ?: RecurrenceType.NONE)
    }
    var customDays by remember {
        mutableStateOf(initialTask?.task?.recurrenceRule?.daysOfWeek?.toSet() ?: setOf(1, 3, 5))
    }

    var expandedDetails by remember { mutableStateOf(!startInQuickMode || isEditing) }
    var userClearedAutoReminder by remember { mutableStateOf(false) }

    val subtaskTitles = remember {
        mutableStateListOf<String>().apply {
            initialTask?.subtasks?.sortedBy { it.sortOrder }?.forEach { add(it.title) }
        }
    }
    var newSubtaskInput by remember { mutableStateOf("") }

    val reminderDrafts = remember {
        mutableStateListOf<ReminderDraft>().apply {
            if (initialTask != null) {
                initialTask.reminders
                    .filter { it.reminderType != ReminderType.SNOOZED }
                    .forEach { add(ReminderDraft(it.reminderType, it.reminderDateTime, it.isEnabled)) }
            }
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showCustomReminderTimePicker by remember { mutableStateOf(false) }

    val nowMillis = System.currentTimeMillis()
    val hasPastReminderWarning = reminderDrafts.any { draft ->
        val trigger = TaskRepository.computeReminderTriggerMillis(scheduledDate, startTime, draft)
        trigger != null && TaskRepository.isPastReminder(trigger, nowMillis)
    }

    DayflowGlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) "Edit Task" else if (!expandedDetails) "Quick Add Task" else "New Task",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                DayflowGlassIconButton(
                    onClick = onDismiss,
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    size = 38.dp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            DayflowGlassTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (titleError != null) titleError = null
                },
                label = "Task title *",
                placeholder = "What needs to get done?",
                isError = titleError != null,
                supportingText = titleError?.let { msg -> { Text(msg) } }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DayflowGlassChip(
                    label = "Today",
                    selected = scheduledDate == LocalDate.now(),
                    onClick = { scheduledDate = LocalDate.now() }
                )
                DayflowGlassChip(
                    label = "Tomorrow",
                    selected = scheduledDate == LocalDate.now().plusDays(1),
                    onClick = { scheduledDate = LocalDate.now().plusDays(1) }
                )
                DayflowGlassChip(
                    label = DateTimeUtils.formatDate(scheduledDate),
                    selected = scheduledDate != LocalDate.now() && scheduledDate != LocalDate.now().plusDays(1),
                    leadingIcon = Icons.Rounded.CalendarToday,
                    onClick = { showDatePicker = true }
                )
                DayflowGlassChip(
                    label = startTime?.let { DateTimeUtils.formatTime(it) } ?: "Add time",
                    selected = startTime != null,
                    leadingIcon = Icons.Rounded.Schedule,
                    onClick = { showStartTimePicker = true }
                )
                val hasAnyReminder = reminderDrafts.isNotEmpty()
                DayflowGlassChip(
                    label = if (hasAnyReminder) "Remind (${reminderDrafts.size})"
                    else if (startTime != null) "Remind me"
                    else "Set reminder",
                    selected = hasAnyReminder,
                    leadingIcon = Icons.Rounded.Alarm,
                    onClick = {
                        if (startTime != null) {
                            if (reminderDrafts.any { it.type == ReminderType.AT_START_TIME }) {
                                reminderDrafts.removeAll { it.type == ReminderType.AT_START_TIME }
                                userClearedAutoReminder = true
                            } else {
                                reminderDrafts.add(ReminderDraft(ReminderType.AT_START_TIME))
                                userClearedAutoReminder = false
                            }
                        } else {
                            showCustomReminderTimePicker = true
                        }
                    }
                )
            }

            if (hasPastReminderWarning) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Note: Selected reminder time is in the past. Pick a future start time or custom reminder.",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarningAmber
                )
            }

            if (!isEditing) {
                Spacer(modifier = Modifier.height(6.dp))
                DayflowGlassChip(
                    label = if (expandedDetails) "Fewer options" else "More options (priority, reminders, subtasks, repeat)",
                    selected = expandedDetails,
                    leadingIcon = if (expandedDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    onClick = { expandedDetails = !expandedDetails }
                )
            }

            AnimatedVisibility(visible = expandedDetails) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    DayflowGlassTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = "Description",
                        placeholder = "Optional notes or context",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DayflowGlassButton(
                            onClick = { showStartTimePicker = true },
                            style = DayflowButtonStyle.TONAL,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(startTime?.let { "Start: ${DateTimeUtils.formatTime(it)}" } ?: "Set start time")
                        }
                        DayflowGlassButton(
                            onClick = { showEndTimePicker = true },
                            style = DayflowButtonStyle.TONAL,
                            enabled = startTime != null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(endTime?.let { "End: ${DateTimeUtils.formatTime(it)}" } ?: "Set end time")
                        }
                    }
                    if (startTime != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        DayflowGlassChip(
                            label = "Clear time",
                            selected = false,
                            leadingIcon = Icons.Rounded.Close,
                            onClick = {
                                startTime = null
                                endTime = null
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Priority", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TaskPriority.entries.forEach { item ->
                            DayflowGlassChip(
                                label = item.label,
                                selected = priority == item,
                                leadingDotColor = item.badgeColor(),
                                onClick = { priority = item }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            DayflowGlassChip(
                                label = cat.name,
                                selected = categoryId == cat.id,
                                leadingDotColor = Color(cat.colorHex),
                                onClick = { categoryId = cat.id }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Reminders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (startTime == null) {
                        Text(
                            text = "Relative reminders use 9:00 AM if no start time is set, or choose Custom time.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            ReminderType.AT_START_TIME,
                            ReminderType.TEN_MIN_BEFORE,
                            ReminderType.THIRTY_MIN_BEFORE,
                            ReminderType.ONE_HOUR_BEFORE
                        ).forEach { type ->
                            val exists = reminderDrafts.any { it.type == type }
                            DayflowGlassChip(
                                label = type.label,
                                selected = exists,
                                leadingIcon = Icons.Rounded.Alarm,
                                onClick = {
                                    if (exists) {
                                        reminderDrafts.removeAll { it.type == type }
                                        if (type == ReminderType.AT_START_TIME) userClearedAutoReminder = true
                                    } else {
                                        reminderDrafts.add(ReminderDraft(type = type))
                                        if (type == ReminderType.AT_START_TIME) userClearedAutoReminder = false
                                    }
                                }
                            )
                        }
                        DayflowGlassChip(
                            label = "Custom time",
                            selected = reminderDrafts.any { it.type == ReminderType.CUSTOM },
                            leadingIcon = Icons.Rounded.Add,
                            onClick = { showCustomReminderTimePicker = true }
                        )
                    }
                    if (reminderDrafts.any { it.type == ReminderType.CUSTOM }) {
                        Spacer(modifier = Modifier.height(6.dp))
                        reminderDrafts.filter { it.type == ReminderType.CUSTOM }.forEach { custom ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Custom: ${custom.customDateTimeMillis?.let { DateTimeUtils.formatTimestamp(it) } ?: ""}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                DayflowGlassChip(
                                    label = "Remove",
                                    selected = false,
                                    onClick = { reminderDrafts.remove(custom) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Repeat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecurrenceType.entries.forEach { type ->
                            DayflowGlassChip(
                                label = type.label,
                                selected = recurrenceType == type,
                                onClick = { recurrenceType = type }
                            )
                        }
                    }
                    if (recurrenceType == RecurrenceType.CUSTOM_DAYS) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            dayLabels.forEach { (dayNum, label) ->
                                val selected = dayNum in customDays
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable {
                                            customDays = if (selected && customDays.size > 1) {
                                                customDays - dayNum
                                            } else {
                                                customDays + dayNum
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Subtasks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DayflowGlassTextField(
                            value = newSubtaskInput,
                            onValueChange = { newSubtaskInput = it },
                            placeholder = "Add a subtask step",
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        DayflowGlassIconButton(
                            onClick = {
                                val trimmed = newSubtaskInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    subtaskTitles.add(trimmed)
                                    newSubtaskInput = ""
                                }
                            },
                            icon = Icons.Rounded.Add,
                            contentDescription = "Add subtask"
                        )
                    }
                    subtaskTitles.forEachIndexed { index, sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "• $sub",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { subtaskTitles.removeAt(index) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove subtask", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            DayflowGlassButton(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        titleError = "Please enter a task title"
                        return@DayflowGlassButton
                    }
                    val finalEndTime = if (startTime != null && endTime != null && endTime!!.isAfter(startTime)) {
                        endTime
                    } else null
                    val rule = if (recurrenceType == RecurrenceType.NONE) {
                        null
                    } else {
                        RecurrenceRule(
                            type = recurrenceType,
                            interval = 1,
                            daysOfWeek = if (recurrenceType == RecurrenceType.CUSTOM_DAYS) customDays.sorted() else emptyList()
                        )
                    }
                    val entity = (initialTask?.task ?: TaskEntity(title = trimmed, scheduledDate = scheduledDate)).copy(
                        title = trimmed,
                        description = description.trim(),
                        scheduledDate = scheduledDate,
                        startTime = startTime,
                        endTime = finalEndTime,
                        priority = priority,
                        categoryId = categoryId,
                        recurrenceRule = rule,
                        status = initialTask?.task?.status ?: TaskStatus.PENDING
                    )
                    onSave(entity, subtaskTitles.toList(), reminderDrafts.toList())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (isEditing) "Save Changes" else "Save Task", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = scheduledDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            scheduledDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showStartTimePicker) {
        val defaultStart = startTime ?: LocalTime.now().plusMinutes(5)
        val state = rememberTimePickerState(
            initialHour = defaultStart.hour,
            initialMinute = defaultStart.minute
        )
        DayflowGlassDialog(
            onDismissRequest = { showStartTimePicker = false },
            title = "Start Time",
            confirmButton = {
                DayflowGlassButton(
                    onClick = {
                        val picked = LocalTime.of(state.hour, state.minute)
                        startTime = picked
                        if (!isEditing && !userClearedAutoReminder && reminderDrafts.isEmpty()) {
                            reminderDrafts.add(ReminderDraft(ReminderType.AT_START_TIME))
                        }
                        showStartTimePicker = false
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) { Text("Set") }
            },
            dismissButton = {
                DayflowGlassButton(
                    onClick = { showStartTimePicker = false },
                    style = DayflowButtonStyle.TONAL,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) { Text("Cancel") }
            }
        ) {
            TimePicker(state = state)
        }
    }

    if (showEndTimePicker) {
        val defaultEnd = startTime?.plusHours(1) ?: LocalTime.of(10, 0)
        val state = rememberTimePickerState(
            initialHour = endTime?.hour ?: defaultEnd.hour,
            initialMinute = endTime?.minute ?: defaultEnd.minute
        )
        DayflowGlassDialog(
            onDismissRequest = { showEndTimePicker = false },
            title = "End Time",
            confirmButton = {
                DayflowGlassButton(
                    onClick = {
                        endTime = LocalTime.of(state.hour, state.minute)
                        showEndTimePicker = false
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) { Text("Set") }
            },
            dismissButton = {
                DayflowGlassButton(
                    onClick = { showEndTimePicker = false },
                    style = DayflowButtonStyle.TONAL,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) { Text("Cancel") }
            }
        ) {
            TimePicker(state = state)
        }
    }

    if (showCustomReminderTimePicker) {
        val defaultRem = startTime ?: LocalTime.now().plusMinutes(5)
        val state = rememberTimePickerState(
            initialHour = defaultRem.hour,
            initialMinute = defaultRem.minute
        )
        DayflowGlassDialog(
            onDismissRequest = { showCustomReminderTimePicker = false },
            title = "Reminder for ${DateTimeUtils.formatDate(scheduledDate)}",
            confirmButton = {
                DayflowGlassButton(
                    onClick = {
                        val millis = DateTimeUtils.toEpochMillis(scheduledDate, LocalTime.of(state.hour, state.minute))
                        reminderDrafts.add(ReminderDraft(type = ReminderType.CUSTOM, customDateTimeMillis = millis))
                        showCustomReminderTimePicker = false
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) { Text("Add") }
            },
            dismissButton = {
                DayflowGlassButton(
                    onClick = { showCustomReminderTimePicker = false },
                    style = DayflowButtonStyle.TONAL,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) { Text("Cancel") }
            }
        ) {
            TimePicker(state = state)
        }
    }
}
