package com.dayflow.app.ui.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayflow.app.core.designsystem.DangerRed
import com.dayflow.app.core.designsystem.DayflowGlassCard
import com.dayflow.app.core.designsystem.DayflowGlassIconButton
import com.dayflow.app.core.designsystem.DayflowGlassSectionHeader
import com.dayflow.app.core.designsystem.DayflowSpacing
import com.dayflow.app.core.designsystem.SageGreen
import com.dayflow.app.core.designsystem.SoftBlue
import com.dayflow.app.core.designsystem.SuccessGreen
import com.dayflow.app.core.designsystem.WarningAmber

@Composable
fun AnalyticsScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
            Text("Productivity Analytics", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DayflowGlassCard(
                        modifier = Modifier.weight(1f),
                        elevated = true,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = WarningAmber)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Streak", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${state.currentStreakDays} day${if (state.currentStreakDays == 1) "" else "s"}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Consecutive active days", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    DayflowGlassCard(
                        modifier = Modifier.weight(1f),
                        elevated = true,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Text("Today's Completion", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${state.dailyCompletionPercent}%",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                        Text("Focus: ${state.totalFocusMinutes} min total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                DayflowGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        StatCounter("Completed", state.totalCompleted, SuccessGreen)
                        StatCounter("Pending", state.totalPending, SoftBlue)
                        StatCounter("Overdue", state.totalOverdue, DangerRed)
                    }
                }
            }

            item {
                DayflowGlassCard(elevated = true, contentPadding = PaddingValues(16.dp)) {
                    DayflowGlassSectionHeader(title = "Last 7 Days")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Completed vs scheduled tasks per day", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(16.dp))

                    val maxVal = (state.weeklyChart.maxOfOrNull { maxOf(it.total, it.completed) } ?: 1).coerceAtLeast(1)
                    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    val barBrush = Brush.verticalGradient(listOf(SoftBlue, SageGreen))

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    ) {
                        val count = state.weeklyChart.size.coerceAtLeast(1)
                        val slotWidth = size.width / count
                        val barWidth = (slotWidth * 0.42f).coerceAtMost(34.dp.toPx())
                        state.weeklyChart.forEachIndexed { idx, point ->
                            val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val totalHeight = (point.total.toFloat() / maxVal) * size.height
                            val doneHeight = (point.completed.toFloat() / maxVal) * size.height

                            if (totalHeight > 0f) {
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, size.height - totalHeight),
                                    size = Size(barWidth, totalHeight),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                            }
                            if (doneHeight > 0f) {
                                drawRoundRect(
                                    brush = barBrush,
                                    topLeft = Offset(x, size.height - doneHeight),
                                    size = Size(barWidth, doneHeight),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        state.weeklyChart.forEach { point ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(point.dayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${point.completed}/${point.total}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item {
                DayflowGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("This Month", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${state.monthlyCompletionPercent}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SuccessGreen)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { state.monthlyCompletionPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = SuccessGreen
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${state.monthlyCompleted} of ${state.monthlyTotal} scheduled tasks completed this month",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                DayflowGlassCard(contentPadding = PaddingValues(16.dp)) {
                    DayflowGlassSectionHeader(title = "Category Distribution")
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.categoryDistribution.isEmpty()) {
                        Text("No task data recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val totalAll = state.categoryDistribution.sumOf { it.totalCount }.coerceAtLeast(1)
                        state.categoryDistribution.forEach { cat ->
                            val ratio = cat.totalCount.toFloat() / totalAll.toFloat()
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(cat.colorHex))
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(cat.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    }
                                    Text("${cat.completedCount}/${cat.totalCount} done", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = Color(cat.colorHex)
                                )
                            }
                        }
                    }
                }
            }

            item {
                DayflowGlassCard(contentPadding = PaddingValues(16.dp)) {
                    DayflowGlassSectionHeader(title = "Most Productive Days")
                    Spacer(modifier = Modifier.height(8.dp))
                    state.mostProductiveDays.take(4).forEachIndexed { idx, stat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${idx + 1}. ${stat.dayName}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${stat.completedCount} completed",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (stat.completedCount > 0) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCounter(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
