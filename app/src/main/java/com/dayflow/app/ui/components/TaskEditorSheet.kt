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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.dayflow.app.core.designsystem.GlassBottomSheet
import com.dayflow.app.core.designsystem.GlassButton
import com.dayflow.app.core.designsystem.GlassTextField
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

    // Check if any selected reminder evaluates to a past timestamp
    val nowMillis = System.currentTimeMillis()
    val hasPastReminderWarning = reminderDrafts.any { draft ->
        val trigger = TaskRepository.computeReminderTriggerMillis(scheduledDate, startTime, draft)
        trigger != null && TaskRepository.isPastReminder(trigger, nowMillis)
    }

    GlassBottomSheet(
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
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            GlassTextField(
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
                FilterChip(
                    selected = scheduledDate == LocalDate.now(),
                    onClick = { scheduledDate = LocalDate.now() },
                    label = { Text("Today") }
                )
                FilterChip(
                    selected = scheduledDate == LocalDate.now().plusDays(1),
                    onClick = { scheduledDate = LocalDate.now().plusDays(1) },
                    label = { Text("Tomorrow") }
                )
                FilterChip(
                    selected = scheduledDate != LocalDate.now() && scheduledDate != LocalDate.now().plusDays(1),
                    onClick = { showDatePicker = true },
                    leadingIcon = {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(DateTimeUtils.formatDate(scheduledDate)) }
                )
                FilterChip(
                    selected = startTime != null,
                    onClick = { showStartTimePicker = true },
                    leadingIcon = {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(startTime?.let { DateTimeUtils.formatTime(it) } ?: "Add time") }
                )
                // Always keep reminder access right in Quick Add too
                val hasAnyReminder = reminderDrafts.isNotEmpty()
                FilterChip(
                    selected = hasAnyReminder,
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
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(
                            if (hasAnyReminder) "Remind (${reminderDrafts.size})"
                            else if (startTime != null) "Remind me"
                            else "Set reminder"
                        )
                    }
                )
            }

            if (hasPastReminderWarning) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Note: Selected reminder time is in the past. Pick a future start time or custom reminder.",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarningAmber
                )
            }

            if (!isEditing) {
                TextButton(
                    onClick = { expandedDetails = !expandedDetails },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Icon(
                        imageVector = if (expandedDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (expandedDetails) "Fewer options" else "More options (priority, reminders, subtasks, repeat)")
                }
            }

            AnimatedVisibility(visible = expandedDetails) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GlassTextField(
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
                        OutlinedButton(
                            onClick = { showStartTimePicker = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(startTime?.let { "Start: ${DateTimeUtils.formatTime(it)}" } ?: "Set start time")
                        }
                        OutlinedButton(
                            onClick = { showEndTimePicker = true },
                            enabled = startTime != null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(endTime?.let { "End: ${DateTimeUtils.formatTime(it)}" } ?: "Set end time")
                        }
                    }
                    if (startTime != null) {
                        TextButton(
                            onClick = {
                                startTime = null
                                endTime = null
                            }
                        ) {
                            Text("Clear time")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Priority", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TaskPriority.entries.forEach { item ->
                            FilterChip(
                                selected = priority == item,
                                onClick = { priority = item },
                                label = { Text(item.label) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(item.badgeColor())
                                    )
                                }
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
                            FilterChip(
                                selected = categoryId == cat.id,
                                onClick = { categoryId = cat.id },
                                label = { Text(cat.name) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(cat.colorHex))
                                    )
                                }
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
                            FilterChip(
                                selected = exists,
                                onClick = {
                                    if (exists) {
                                        reminderDrafts.removeAll { it.type == type }
                                        if (type == ReminderType.AT_START_TIME) userClearedAutoReminder = true
                                    } else {
                                        reminderDrafts.add(ReminderDraft(type = type))
                                        if (type == ReminderType.AT_START_TIME) userClearedAutoReminder = false
                                    }
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                label = { Text(type.label) }
                            )
                        }
                        FilterChip(
                            selected = reminderDrafts.any { it.type == ReminderType.CUSTOM },
                            onClick = { showCustomReminderTimePicker = true },
                            leadingIcon = {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            label = { Text("Custom time") }
                        )
                    }
                    if (reminderDrafts.any { it.type == ReminderType.CUSTOM }) {
                        Spacer(modifier = Modifier.height(4.dp))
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
                                TextButton(onClick = { reminderDrafts.remove(custom) }) {
                                    Text("Remove")
                                }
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
                            FilterChip(
                                selected = recurrenceType == type,
                                onClick = { recurrenceType = type },
                                label = { Text(type.label) }
                            )
                        }
                    }
                    if (recurrenceType == RecurrenceType.CUSTOM_DAYS) {
                        Spacer(modifier = Modifier.height(6.dp))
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
                        GlassTextField(
                            value = newSubtaskInput,
                            onValueChange = { newSubtaskInput = it },
                            placeholder = "Add a subtask step",
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val trimmed = newSubtaskInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    subtaskTitles.add(trimmed)
                                    newSubtaskInput = ""
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add subtask")
                        }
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

            GlassButton(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        titleError = "Please enter a task title"
                        return@GlassButton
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
        AlertDialog(
            onDismissRequest = { showStartTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = LocalTime.of(state.hour, state.minute)
                    startTime = picked
                    // Auto-enable an "At start time" reminder when a user assigns a time unless cleared
                    if (!isEditing && !userClearedAutoReminder && reminderDrafts.isEmpty()) {
                        reminderDrafts.add(ReminderDraft(ReminderType.AT_START_TIME))
                    }
                    showStartTimePicker = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showStartTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = state) }
        )
    }

    if (showEndTimePicker) {
        val defaultEnd = startTime?.plusHours(1) ?: LocalTime.of(10, 0)
        val state = rememberTimePickerState(
            initialHour = endTime?.hour ?: defaultEnd.hour,
            initialMinute = endTime?.minute ?: defaultEnd.minute
        )
        AlertDialog(
            onDismissRequest = { showEndTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    endTime = LocalTime.of(state.hour, state.minute)
                    showEndTimePicker = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showEndTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = state) }
        )
    }

    if (showCustomReminderTimePicker) {
        val defaultRem = startTime ?: LocalTime.now().plusMinutes(5)
        val state = rememberTimePickerState(
            initialHour = defaultRem.hour,
            initialMinute = defaultRem.minute
        )
        AlertDialog(
            onDismissRequest = { showCustomReminderTimePicker = false },
            title = { Text("Reminder for ${DateTimeUtils.formatDate(scheduledDate)}") },
            confirmButton = {
                TextButton(onClick = {
                    val millis = DateTimeUtils.toEpochMillis(scheduledDate, LocalTime.of(state.hour, state.minute))
                    reminderDrafts.add(ReminderDraft(type = ReminderType.CUSTOM, customDateTimeMillis = millis))
                    showCustomReminderTimePicker = false
                }) { Text("Add Reminder") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomReminderTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = state) }
        )
    }
}
