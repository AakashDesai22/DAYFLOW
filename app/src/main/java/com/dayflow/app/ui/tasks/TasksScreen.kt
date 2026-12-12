package com.dayflow.app.ui.tasks

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayflow.app.core.designsystem.DayflowGlassChip
import com.dayflow.app.core.designsystem.DayflowGlassIconButton
import com.dayflow.app.core.designsystem.DayflowGlassTaskCard
import com.dayflow.app.core.designsystem.DayflowGlassTextField
import com.dayflow.app.core.designsystem.DayflowSpacing
import com.dayflow.app.core.designsystem.DayflowSwipeToDeleteContainer
import com.dayflow.app.core.designsystem.EmptyStateCard
import com.dayflow.app.core.designsystem.badgeColor
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskSortOption
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails

@Composable
fun TasksScreen(
    onOpenTask: (TaskWithDetails) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onCreateTask: () -> Unit,
    viewModel: TasksViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showFiltersRow by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = DayflowSpacing.lg, vertical = DayflowSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Tasks", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${state.tasks.size} task${if (state.tasks.size == 1) "" else "s"} • Sorted by ${state.filter.sortOption.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayflowGlassIconButton(
                        onClick = { showFiltersRow = !showFiltersRow },
                        icon = Icons.Rounded.FilterList,
                        contentDescription = "Filter"
                    )
                    Box {
                        DayflowGlassIconButton(
                            onClick = { showSortMenu = true },
                            icon = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort"
                        )
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            TaskSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text("Sort by ${option.label}") },
                                    onClick = {
                                        viewModel.updateSortOption(option)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            DayflowGlassTextField(
                value = state.filter.searchQuery,
                onValueChange = viewModel::updateSearch,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.filter.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearch("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                placeholder = "Search tasks..."
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateFilterOption.entries.forEach { option ->
                    DayflowGlassChip(
                        label = option.label,
                        selected = state.filter.dateFilter == option,
                        onClick = { viewModel.updateDateFilter(option) }
                    )
                }
            }

            AnimatedVisibility(visible = showFiltersRow) {
                Column {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.categories.forEach { cat ->
                            DayflowGlassChip(
                                label = cat.name,
                                selected = state.filter.selectedCategoryId == cat.id,
                                leadingDotColor = Color(cat.colorHex),
                                onClick = { viewModel.updateCategoryFilter(cat.id) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TaskPriority.entries.forEach { prio ->
                            DayflowGlassChip(
                                label = prio.label,
                                selected = state.filter.selectedPriority == prio,
                                leadingDotColor = prio.badgeColor(),
                                onClick = { viewModel.updatePriorityFilter(prio) }
                            )
                        }
                        TaskStatus.entries.forEach { status ->
                            DayflowGlassChip(
                                label = status.label,
                                selected = state.filter.selectedStatus == status,
                                leadingDotColor = status.badgeColor(),
                                onClick = { viewModel.updateStatusFilter(status) }
                            )
                        }
                        DayflowGlassChip(
                            label = "Reset",
                            selected = false,
                            leadingIcon = Icons.Rounded.Close,
                            onClick = viewModel::clearFilters
                        )
                    }
                }
            }
        }

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.tasks.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Rounded.Checklist,
                    title = "No matching tasks",
                    subtitle = "Create a new task or clear active filters.",
                    actionLabel = "Create Task",
                    onAction = onCreateTask
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = DayflowSpacing.lg,
                    end = DayflowSpacing.lg,
                    bottom = DayflowSpacing.bottomBarClearance
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.tasks, key = { it.task.id }) { details ->
                    DayflowSwipeToDeleteContainer(
                        itemKey = "tasks_${details.task.id}",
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
}
