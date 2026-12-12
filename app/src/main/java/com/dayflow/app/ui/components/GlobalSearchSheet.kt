package com.dayflow.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dayflow.app.core.designsystem.DayflowGlassBottomSheet
import com.dayflow.app.core.designsystem.DayflowGlassCard
import com.dayflow.app.core.designsystem.DayflowGlassChip
import com.dayflow.app.core.designsystem.DayflowGlassIconButton
import com.dayflow.app.core.designsystem.DayflowGlassTaskCard
import com.dayflow.app.core.designsystem.DayflowGlassTextField
import com.dayflow.app.core.designsystem.EmptyStateCard
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.data.local.entity.NoteEntity
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import java.time.LocalDate

enum class QuickSearchBucket(val label: String) {
    ALL("All"),
    UPCOMING("Upcoming"),
    OVERDUE("Overdue"),
    RECENTLY_COMPLETED("Completed")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    tasks: List<TaskWithDetails>,
    notes: List<NoteEntity>,
    onDismiss: () -> Unit,
    onToggleTask: (Long) -> Unit,
    onOpenTask: (TaskWithDetails) -> Unit,
    onOpenNote: (Long) -> Unit,
    onQuickAddTask: () -> Unit,
    onQuickAddNote: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var bucket by remember { mutableStateOf(QuickSearchBucket.ALL) }
    val today = LocalDate.now()

    val filteredTasks = remember(tasks, query, bucket) {
        val q = query.trim().lowercase()
        tasks.filter { details ->
            val t = details.task
            val matchesBucket = when (bucket) {
                QuickSearchBucket.ALL -> true
                QuickSearchBucket.UPCOMING -> t.scheduledDate.isAfter(today) && t.status != TaskStatus.COMPLETED && t.status != TaskStatus.CANCELLED
                QuickSearchBucket.OVERDUE -> t.status == TaskStatus.OVERDUE
                QuickSearchBucket.RECENTLY_COMPLETED -> t.status == TaskStatus.COMPLETED
            }
            val matchesQuery = q.isEmpty() ||
                t.title.lowercase().contains(q) ||
                t.description.lowercase().contains(q) ||
                (details.category?.name?.lowercase()?.contains(q) == true)
            matchesBucket && matchesQuery
        }.let { list ->
            if (bucket == QuickSearchBucket.RECENTLY_COMPLETED) {
                list.sortedByDescending { it.task.completedAt ?: it.task.updatedAt }
            } else list
        }
    }

    val filteredNotes = remember(notes, query, bucket) {
        if (bucket != QuickSearchBucket.ALL) emptyList()
        else {
            val q = query.trim().lowercase()
            notes.filter { note ->
                q.isEmpty() ||
                    note.title.lowercase().contains(q) ||
                    note.content.lowercase().contains(q) ||
                    note.tags.lowercase().contains(q) ||
                    note.category.lowercase().contains(q)
            }
        }
    }

    DayflowGlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Search & Quick Actions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                DayflowGlassIconButton(
                    onClick = onDismiss,
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    size = 38.dp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            DayflowGlassTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                placeholder = "Search tasks, categories, notes, tags..."
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DayflowGlassChip(
                    label = "Quick Task",
                    selected = false,
                    leadingIcon = Icons.Rounded.Add,
                    onClick = {
                        onDismiss()
                        onQuickAddTask()
                    }
                )
                DayflowGlassChip(
                    label = "Quick Note",
                    selected = false,
                    leadingIcon = Icons.AutoMirrored.Rounded.NoteAdd,
                    onClick = {
                        onDismiss()
                        onQuickAddNote()
                    }
                )
                QuickSearchBucket.entries.forEach { b ->
                    DayflowGlassChip(
                        label = b.label,
                        selected = bucket == b,
                        onClick = { bucket = b }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filteredTasks.isEmpty() && filteredNotes.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Search,
                            title = "No matches found",
                            subtitle = "Try another keyword or switch quick filters."
                        )
                    }
                } else {
                    if (filteredTasks.isNotEmpty()) {
                        item {
                            Text("Tasks (${filteredTasks.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        items(filteredTasks, key = { "task_${it.task.id}" }) { details ->
                            DayflowGlassTaskCard(
                                details = details,
                                showDate = true,
                                onToggleComplete = { onToggleTask(details.task.id) },
                                onClick = {
                                    onDismiss()
                                    onOpenTask(details)
                                }
                            )
                        }
                    }
                    if (filteredNotes.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Notes (${filteredNotes.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        items(filteredNotes, key = { "note_${it.id}" }) { note ->
                            DayflowGlassCard(
                                onClick = {
                                    onDismiss()
                                    onOpenNote(note.id)
                                },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Text(
                                    text = note.title.ifBlank { "Untitled Note" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (note.content.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = note.content.take(100),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${note.category} • ${DateTimeUtils.formatTimestamp(note.updatedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
