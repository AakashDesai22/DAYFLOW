package com.dayflow.app.ui.focus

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayflow.app.core.designsystem.DangerRed
import com.dayflow.app.core.designsystem.GlassButton
import com.dayflow.app.core.designsystem.GlassCard
import com.dayflow.app.core.designsystem.GlassIconButton
import com.dayflow.app.core.designsystem.SageGreen
import com.dayflow.app.core.designsystem.SoftBlue
import com.dayflow.app.core.designsystem.SoftLavender
import com.dayflow.app.core.designsystem.StatusBadge
import com.dayflow.app.core.designsystem.SuccessGreen
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.FocusStatus

@Composable
fun FocusScreen(
    preselectedTaskId: Long? = null,
    onBack: () -> Unit,
    viewModel: FocusViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val timer = state.timerState

    var selectedTaskId by remember { mutableStateOf<Long?>(preselectedTaskId) }
    var selectedDuration by remember(state.defaultMinutes) { mutableIntStateOf(state.defaultMinutes) }
    var showTaskPicker by remember { mutableStateOf(false) }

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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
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
                GlassCard(elevated = true, cornerRadius = 26.dp, contentPadding = PaddingValues(22.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val displaySeconds = if (timer.isActive || timer.isFinished) {
                            timer.remainingSeconds
                        } else {
                            selectedDuration * 60L
                        }
                        val progress = if (timer.isActive || timer.isFinished) timer.progress else 0f
                        val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                        val ringBrush = Brush.sweepGradient(
                            if (timer.isFinished) listOf(SuccessGreen, SageGreen, SuccessGreen)
                            else listOf(SoftBlue, SageGreen, SoftLavender, SoftBlue)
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
                                    sweepAngle = progress * 360f,
                                    useCenter = false,
                                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = DateTimeUtils.formatDurationSeconds(displaySeconds),
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when {
                                        timer.isFinished -> "Session Complete!"
                                        timer.isActive -> timer.taskTitle
                                        else -> selectedTask?.task?.title ?: "Deep Focus"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        if (!timer.isActive && !timer.isFinished) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { showTaskPicker = true },
                                    shape = RoundedCornerShape(14.dp),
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 25, 45, 60).forEach { mins ->
                                    FilterChip(
                                        selected = selectedDuration == mins,
                                        onClick = { selectedDuration = mins },
                                        label = { Text("${mins}m") }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            GlassButton(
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
                                Text("Start Focus Session", fontWeight = FontWeight.SemiBold)
                            }
                        } else if (timer.isFinished) {
                            GlassButton(
                                onClick = viewModel::dismissFinished,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Done")
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
                                    onClick = { if (timer.isRunning) viewModel.pause() else viewModel.resume() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (timer.isRunning) "Pause" else "Resume")
                                }

                                GlassButton(
                                    onClick = viewModel::completeSession,
                                    containerColor = SuccessGreen,
                                    contentColor = Color.White,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Finish")
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = viewModel::cancelSession,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = DangerRed)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cancel Session", color = DangerRed)
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${state.todayFocusMinutes}m",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = SoftBlue
                            )
                            Text("Focused Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${state.completedSessionsToday}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen
                            )
                            Text("Completed Sessions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (state.todaySessions.isNotEmpty()) {
                item {
                    Text("Today's Focus History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(state.todaySessions, key = { it.id }) { session ->
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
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
}
