package com.dayflow.app.ui.notes

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayflow.app.core.designsystem.DangerRed
import com.dayflow.app.core.designsystem.EmptyStateCard
import com.dayflow.app.core.designsystem.GlassBottomSheet
import com.dayflow.app.core.designsystem.GlassButton
import com.dayflow.app.core.designsystem.GlassCard
import com.dayflow.app.core.designsystem.GlassTextField
import com.dayflow.app.core.designsystem.SoftBlue
import com.dayflow.app.core.designsystem.StatusBadge
import com.dayflow.app.core.designsystem.WarningAmber
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.data.local.entity.NoteEntity
import com.dayflow.app.domain.model.TaskWithDetails
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NotesScreen(
    externalOpenNoteId: Long?,
    externalCreateNoteTrigger: Boolean,
    onConsumedExternalNoteRequest: () -> Unit,
    viewModel: NotesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    LaunchedEffect(externalOpenNoteId, state.notes) {
        if (externalOpenNoteId != null) {
            val found = state.notes.firstOrNull { it.id == externalOpenNoteId }
            if (found != null) {
                editingNote = found
                showEditor = true
                onConsumedExternalNoteRequest()
            }
        }
    }

    LaunchedEffect(externalCreateNoteTrigger) {
        if (externalCreateNoteTrigger) {
            editingNote = NoteEntity(title = "", content = "")
            showEditor = true
            onConsumedExternalNoteRequest()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Notes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${state.notes.size} note${if (state.notes.size == 1) "" else "s"} • Auto-saved offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassButton(
                    onClick = {
                        editingNote = NoteEntity(title = "", content = "")
                        showEditor = true
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Note")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            GlassTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearch,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearch("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                placeholder = "Search notes, categories, or tags..."
            )

            if (state.categories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.categories.forEach { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { viewModel.selectCategory(cat) },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        }

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 164.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.recentNotes.isNotEmpty() && state.searchQuery.isBlank() && state.selectedCategory == null) {
                    item {
                        Text(
                            text = "Recently Edited",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.recentNotes, key = { "recent_${it.id}" }) { note ->
                                GlassCard(
                                    onClick = {
                                        editingNote = note
                                        showEditor = true
                                    },
                                    elevated = true,
                                    cornerRadius = 18.dp,
                                    contentPadding = PaddingValues(13.dp),
                                    modifier = Modifier.width(205.dp)
                                ) {
                                    Text(
                                        text = note.title.ifBlank { "Untitled" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = note.content.ifBlank { "Empty note" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "All Notes (${state.notes.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (state.notes.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.NoteAlt,
                            title = "No notes yet",
                            subtitle = "Capture ideas, lecture notes, or meeting summaries offline.",
                            actionLabel = "Create Note",
                            onAction = {
                                editingNote = NoteEntity(title = "", content = "")
                                showEditor = true
                            }
                        )
                    }
                } else {
                    items(state.notes, key = { it.id }) { note ->
                        val linkedTaskTitle = state.tasksForLinking
                            .firstOrNull { it.task.id == note.linkedTaskId }?.task?.title
                        NoteListCard(
                            note = note,
                            linkedTaskTitle = linkedTaskTitle,
                            onClick = {
                                editingNote = note
                                showEditor = true
                            },
                            onTogglePin = { viewModel.togglePin(note.id) }
                        )
                    }
                }
            }
        }
    }

    if (showEditor && editingNote != null) {
        NoteEditorSheet(
            initialNote = editingNote!!,
            tasksForLinking = state.tasksForLinking,
            onSave = { note -> viewModel.saveNote(note) },
            onDelete = { id ->
                viewModel.deleteNote(id)
                showEditor = false
                editingNote = null
            },
            onDismiss = {
                showEditor = false
                editingNote = null
            }
        )
    }
}

@Composable
private fun NoteListCard(
    note: NoteEntity,
    linkedTaskTitle: String?,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    GlassCard(
        onClick = onClick,
        elevated = note.isPinned,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = note.title.ifBlank { "Untitled Note" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onTogglePin, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = if (note.isPinned) "Unpin" else "Pin",
                    tint = if (note.isPinned) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (note.content.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(label = note.category, color = SoftBlue)
            if (note.tags.isNotBlank()) {
                Text(
                    text = note.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = DateTimeUtils.formatTimestamp(note.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (linkedTaskTitle != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Task: $linkedTaskTitle",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditorSheet(
    initialNote: NoteEntity,
    tasksForLinking: List<TaskWithDetails>,
    onSave: suspend (NoteEntity) -> Long,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var currentId by remember { mutableLongStateOf(initialNote.id) }
    var title by remember { mutableStateOf(initialNote.title) }
    var content by remember { mutableStateOf(initialNote.content) }
    var category by remember { mutableStateOf(initialNote.category) }
    var tags by remember { mutableStateOf(initialNote.tags) }
    var isPinned by remember { mutableStateOf(initialNote.isPinned) }
    var linkedTaskId by remember { mutableStateOf(initialNote.linkedTaskId) }
    var saveStatus by remember { mutableStateOf("Saved") }
    var showTaskDropdown by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(title, content, category, tags, isPinned, linkedTaskId) {
        if (title.isBlank() && content.isBlank() && currentId == 0L) return@LaunchedEffect
        saveStatus = "Saving..."
        delay(450L)
        val savedId = onSave(
            initialNote.copy(
                id = currentId,
                title = title,
                content = content,
                category = category,
                tags = tags,
                isPinned = isPinned,
                linkedTaskId = linkedTaskId
            )
        )
        if (currentId == 0L) currentId = savedId
        saveStatus = "Auto-saved"
    }

    GlassBottomSheet(
        onDismissRequest = {
            scope.launch {
                if (title.isNotBlank() || content.isNotBlank()) {
                    onSave(
                        initialNote.copy(
                            id = currentId,
                            title = title,
                            content = content,
                            category = category,
                            tags = tags,
                            isPinned = isPinned,
                            linkedTaskId = linkedTaskId
                        )
                    )
                }
                onDismiss()
            }
        },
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
                    text = saveStatus,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row {
                    IconButton(onClick = { isPinned = !isPinned }) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Pin",
                            tint = if (isPinned) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (currentId != 0L) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = DangerRed)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }

            GlassTextField(
                value = title,
                onValueChange = { title = it },
                label = "Title",
                placeholder = "Note title"
            )
            Spacer(modifier = Modifier.height(10.dp))

            GlassTextField(
                value = content,
                onValueChange = { content = it },
                label = "Content",
                placeholder = "Write your thoughts, meeting notes, or checklist...",
                singleLine = false,
                minLines = 6,
                maxLines = 14
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = "Category",
                    placeholder = "General",
                    modifier = Modifier.weight(1f)
                )
                GlassTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = "Tags (comma)",
                    placeholder = "ideas, work",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Box {
                val linkedTitle = tasksForLinking.firstOrNull { it.task.id == linkedTaskId }?.task?.title
                OutlinedButton(
                    onClick = { showTaskDropdown = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(linkedTitle?.let { "Linked to: $it" } ?: "Attach to a Task (Optional)")
                }
                DropdownMenu(expanded = showTaskDropdown, onDismissRequest = { showTaskDropdown = false }) {
                    DropdownMenuItem(
                        text = { Text("None") },
                        onClick = {
                            linkedTaskId = null
                            showTaskDropdown = false
                        }
                    )
                    tasksForLinking.take(15).forEach { details ->
                        DropdownMenuItem(
                            text = { Text(details.task.title) },
                            onClick = {
                                linkedTaskId = details.task.id
                                showTaskDropdown = false
                            }
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete note?") },
            text = { Text("This note will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(currentId)
                }) {
                    Text("Delete", color = DangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}
