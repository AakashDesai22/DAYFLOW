package com.dayflow.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.dayflow.app.core.designsystem.DangerRed
import com.dayflow.app.core.designsystem.DayflowButtonStyle
import com.dayflow.app.core.designsystem.DayflowGlassBottomSheet
import com.dayflow.app.core.designsystem.DayflowGlassButton
import com.dayflow.app.core.designsystem.DayflowGlassCard
import com.dayflow.app.core.designsystem.DayflowGlassDialog
import com.dayflow.app.core.designsystem.DayflowGlassIconButton
import com.dayflow.app.core.designsystem.DayflowRadius
import com.dayflow.app.core.designsystem.StatusBadge
import com.dayflow.app.core.designsystem.badgeColor
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.RecurrenceType
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskDetailSheet(
    details: TaskWithDetails,
    onDismiss: () -> Unit,
    onToggleComplete: () -> Unit,
    onSetStatus: (TaskStatus) -> Unit,
    onToggleSubtask: (Long, Boolean) -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onStartFocus: () -> Unit,
    onOpenNote: (Long) -> Unit
) {
    val task = details.task
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmDelete by remember { mutableStateOf(false) }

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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusBadge(label = task.status.label, color = task.status.badgeColor())
                    StatusBadge(label = task.priority.label, color = task.priority.badgeColor())
                    details.category?.let { cat ->
                        StatusBadge(label = cat.name, color = Color(cat.colorHex))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayflowGlassIconButton(onClick = onEdit, icon = Icons.Rounded.Edit, contentDescription = "Edit", size = 36.dp)
                    DayflowGlassIconButton(onClick = onDuplicate, icon = Icons.Rounded.ContentCopy, contentDescription = "Duplicate", size = 36.dp)
                    DayflowGlassIconButton(onClick = { confirmDelete = true }, icon = Icons.Rounded.Delete, contentDescription = "Delete", tint = DangerRed, size = 36.dp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = task.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${DateTimeUtils.formatFullDate(task.scheduledDate)} • ${DateTimeUtils.formatTimeRange(task.startTime, task.endTime)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (task.recurrenceRule != null && task.recurrenceRule.type != RecurrenceType.NONE) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Repeats ${task.recurrenceRule.type.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (task.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                DayflowGlassCard(cornerRadius = DayflowRadius.md, contentPadding = PaddingValues(12.dp)) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DayflowGlassButton(
                    onClick = onToggleComplete,
                    style = if (task.status == TaskStatus.COMPLETED) DayflowButtonStyle.TONAL else DayflowButtonStyle.SUCCESS,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (task.status == TaskStatus.COMPLETED) "Reopen" else "Complete")
                }

                if (task.status != TaskStatus.COMPLETED && task.status != TaskStatus.CANCELLED) {
                    DayflowGlassButton(
                        onClick = {
                            val next = if (task.status == TaskStatus.ONGOING) TaskStatus.PENDING else TaskStatus.ONGOING
                            onSetStatus(next)
                        },
                        style = DayflowButtonStyle.TONAL,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (task.status == TaskStatus.ONGOING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (task.status == TaskStatus.ONGOING) "Pause" else "Start")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            DayflowGlassButton(
                onClick = onStartFocus,
                style = DayflowButtonStyle.TONAL,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start Focus Session on This Task")
            }

            if (details.subtasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))
                Text("Subtasks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                details.subtasks.sortedBy { it.sortOrder }.forEach { sub ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleSubtask(sub.id, !sub.isCompleted) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = sub.isCompleted,
                            onCheckedChange = { checked -> onToggleSubtask(sub.id, checked) }
                        )
                        Text(
                            text = sub.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (sub.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (details.reminders.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text("Reminders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                details.reminders.forEach { reminder ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${reminder.reminderType.label} • ${DateTimeUtils.formatTimestamp(reminder.reminderDateTime)}" +
                                if (reminder.hasFired) " (Fired/Past)" else " (Scheduled)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (details.linkedNotes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text("Linked Notes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                details.linkedNotes.forEach { note ->
                    DayflowGlassCard(
                        onClick = { onOpenNote(note.id) },
                        modifier = Modifier.padding(vertical = 4.dp),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NoteAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title.ifBlank { "Untitled Note" }, style = MaterialTheme.typography.titleSmall)
                                Text(note.content.take(60), style = MaterialTheme.typography.bodySmall, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = buildString {
                    append("Created ${DateTimeUtils.formatTimestamp(task.createdAt)}")
                    task.completedAt?.let { append(" • Completed ${DateTimeUtils.formatTimestamp(it)}") }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (confirmDelete) {
        DayflowGlassDialog(
            onDismissRequest = { confirmDelete = false },
            title = "Delete task?",
            confirmButton = {
                DayflowGlassButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    style = DayflowButtonStyle.DANGER
                ) { Text("Delete") }
            },
            dismissButton = {
                DayflowGlassButton(
                    onClick = { confirmDelete = false },
                    style = DayflowButtonStyle.TONAL
                ) { Text("Cancel") }
            }
        ) {
            Text(
                text = "This removes \"${task.title}\" and cancels its scheduled reminders.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
