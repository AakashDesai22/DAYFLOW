package com.dayflow.app.ui.focus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayflow.app.core.designsystem.DangerRed
import com.dayflow.app.core.designsystem.DayflowButtonStyle
import com.dayflow.app.core.designsystem.DayflowGlassButton
import com.dayflow.app.core.designsystem.DayflowGlassCard
import com.dayflow.app.core.designsystem.DayflowGlassChip
import com.dayflow.app.core.designsystem.DayflowGlassIconButton
import com.dayflow.app.core.designsystem.DayflowGlassSectionHeader
import com.dayflow.app.core.designsystem.DayflowGlassStatCard
import com.dayflow.app.core.designsystem.DayflowMotion
import com.dayflow.app.core.designsystem.DayflowSpacing
import com.dayflow.app.core.designsystem.Lavender
import com.dayflow.app.core.designsystem.SageGreen
import com.dayflow.app.core.designsystem.SoftBlue
import com.dayflow.app.core.designsystem.StatusBadge
import com.dayflow.app.core.designsystem.SuccessGreen
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.FocusStatus
import com.dayflow.app.ui.components.FocusDurationPickerDialog
import com.dayflow.app.ui.components.FocusDurationPresetRow
import com.dayflow.app.ui.components.formatFocusDurationShort

@Composable
fun FocusScreen(
    preselectedTaskId: Long? = null,
    onBack: () -> Unit,
    viewModel: FocusViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val timer = state.timerState

    var selectedTaskId by remember { mutableStateOf<Long?>(preselectedTaskId) }
    var selectedDuration by remember { mutableIntStateOf(state.defaultMinutes) }
    var userEditedDuration by remember { mutableStateOf(false) }
    var showTaskPicker by remember { mutableStateOf(false) }
    var showCustomPicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.defaultMinutes) {
        if (!userEditedDuration && !timer.isActive && !timer.isFinished) {
            selectedDuration = state.defaultMinutes
        }
    }

    LaunchedEffect(preselectedTaskId) {
        if (preselectedTaskId != null) selectedTaskId = preselectedTaskId
    }

    val selectedTask = state.activeTasks.firstOrNull { it.task.id == selectedTaskId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DayflowSpacing.lg, vertical = DayflowSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DayflowGlassIconButton(
                onClick = onBack,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("Focus Mode", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DayflowGlassCard(elevated = true, cornerRadius = 26.dp, contentPadding = PaddingValues(22.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val targetSeconds = if (timer.isActive || timer.isFinished) {
                            timer.targetDurationSeconds
                        } else {
                            selectedDuration * 60L
                        }
                        val displaySeconds = if (timer.isActive || timer.isFinished) {
                            timer.remainingSeconds
                        } else {
                            selectedDuration * 60L
                        }
                        val rawProgress = when {
                            timer.isFinished -> 1f
                            timer.isActive -> timer.progress
                            else -> 0f
                        }
                        val animatedProgress by animateFloatAsState(
                            targetValue = rawProgress,
                            animationSpec = DayflowMotion.standardSpring,
                            label = "focusProgressRing"
                        )
                        val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                        val ringBrush = Brush.sweepGradient(
                            if (timer.isFinished) listOf(SuccessGreen, SageGreen, SuccessGreen)
                            else listOf(SoftBlue, SageGreen, Lavender, SoftBlue)
                        )

                        Box(
                            modifier = Modifier.size(216.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = ringBrush,
                                    startAngle = -90f,
                                    sweepAngle = animatedProgress * 360f,
                                    useCenter = false,
                                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AnimatedVisibility(
                                    visible = timer.isFinished,
                                    enter = scaleIn(DayflowMotion.bouncySpring) + fadeIn(),
                                    exit = scaleOut() + fadeOut()
                                ) {
                                    StatusBadge(
                                        label = "Complete",
                                        color = SuccessGreen,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                                Text(
                                    text = DateTimeUtils.formatDurationSeconds(displaySeconds),
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when {
                                        timer.isFinished -> "Great focus on ${timer.taskTitle}!"
                                        timer.isActive -> timer.taskTitle
                                        else -> selectedTask?.task?.title ?: "Deep Focus"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Target: ${formatFocusDurationShort((targetSeconds / 60L).toInt().coerceAtLeast(1))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        if (!timer.isActive && !timer.isFinished) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                DayflowGlassButton(
                                    onClick = { showTaskPicker = true },
                                    style = DayflowButtonStyle.TONAL,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(selectedTask?.task?.title ?: "Select task (or Free Focus)")
                                }
                                DropdownMenu(expanded = showTaskPicker, onDismissRequest = { showTaskPicker = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Free Focus (No specific task)") },
                                        onClick = {
                                            selectedTaskId = null
                                            showTaskPicker = false
                                        }
                                    )
                                    state.activeTasks.forEach { details ->
                                        DropdownMenuItem(
                                            text = { Text(details.task.title) },
                                            onClick = {
                                                selectedTaskId = details.task.id
                                                showTaskPicker = false
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            FocusDurationPresetRow(
                                selectedMinutes = selectedDuration,
                                onSelectMinutes = { mins ->
                                    selectedDuration = mins
                                    userEditedDuration = true
                                },
                                onOpenCustomPicker = { showCustomPicker = true }
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            DayflowGlassButton(
                                onClick = {
                                    viewModel.startSession(
                                        taskId = selectedTask?.task?.id,
                                        taskTitle = selectedTask?.task?.title ?: "Deep Focus",
                                        durationMinutes = selectedDuration
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start Focus Session (${formatFocusDurationShort(selectedDuration)})", fontWeight = FontWeight.SemiBold)
                            }
                        } else if (timer.isFinished) {
                            DayflowGlassButton(
                                onClick = viewModel::dismissFinished,
                                style = DayflowButtonStyle.SUCCESS,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Done")
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DayflowGlassButton(
                                    onClick = { if (timer.isRunning) viewModel.pause() else viewModel.resume() },
                                    style = DayflowButtonStyle.PRIMARY,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (timer.isRunning) "Pause" else "Resume")
                                }

                                DayflowGlassButton(
                                    onClick = viewModel::completeSession,
                                    style = DayflowButtonStyle.SUCCESS,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Finish")
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            DayflowGlassButton(
                                onClick = viewModel::cancelSession,
                                style = DayflowButtonStyle.TONAL,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = DangerRed)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("End Session", color = DangerRed)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DayflowGlassStatCard(
                        value = "${state.todayFocusMinutes}m",
                        label = "Focused Today",
                        accentColor = SoftBlue,
                        modifier = Modifier.weight(1f)
                    )
                    DayflowGlassStatCard(
                        value = "${state.completedSessionsToday}",
                        label = "Completed Sessions",
                        accentColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (state.todaySessions.isNotEmpty()) {
                item {
                    DayflowGlassSectionHeader(title = "Today's Focus History")
                }
                items(state.todaySessions, key = { it.id }) { session ->
                    DayflowGlassCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.taskTitleSnapshot, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${DateTimeUtils.formatDurationSeconds(session.durationSeconds)} focused • ${DateTimeUtils.formatTimestamp(session.startTime)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                label = if (session.status == FocusStatus.COMPLETED) "Completed" else "Stopped",
                                color = if (session.status == FocusStatus.COMPLETED) SuccessGreen else DangerRed
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustomPicker) {
        FocusDurationPickerDialog(
            initialMinutes = selectedDuration,
            onDismiss = { showCustomPicker = false },
            onConfirmMinutes = { mins ->
                selectedDuration = mins
                userEditedDuration = true
                showCustomPicker = false
            }
        )
    }
}
