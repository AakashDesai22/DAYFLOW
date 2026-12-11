package com.dayflow.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.TaskStatus

class LargeDayflowWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetDataLoader.load(context)
        provideContent {
            LargeWidgetContent(snapshot)
        }
    }
}

@Composable
private fun LargeWidgetContent(snapshot: WidgetSnapshot) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(WidgetPalette.surface)
            .padding(16.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(openAppAction())
            ) {
                Text(
                    text = "TODAY'S AGENDA",
                    style = TextStyle(
                        color = WidgetPalette.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = DateTimeUtils.formatDate(snapshot.today),
                    style = TextStyle(
                        color = WidgetPalette.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .background(WidgetPalette.primary)
                    .clickable(openQuickAddAction())
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "+ Quick Add",
                    style = TextStyle(
                        color = WidgetPalette.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (snapshot.todayTasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(14.dp)
                    .background(WidgetPalette.surfaceVariant)
                    .padding(14.dp)
                    .clickable(openQuickAddAction()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No tasks scheduled for today. Tap + Quick Add to plan your flow.",
                    style = TextStyle(
                        color = WidgetPalette.textSecondary,
                        fontSize = 12.sp
                    )
                )
            }
        } else {
            LazyColumn(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
            ) {
                items(snapshot.todayTasks.take(8), itemId = { it.task.id }) { details ->
                    val task = details.task
                    val isDone = task.status == TaskStatus.COMPLETED
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .cornerRadius(12.dp)
                            .background(WidgetPalette.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        CheckBox(
                            checked = isDone,
                            onCheckedChange = toggleTaskAction(task.id)
                        )
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Column(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .clickable(openTaskAction(task.id))
                        ) {
                            Text(
                                text = task.title,
                                style = TextStyle(
                                    color = if (isDone) WidgetPalette.textSecondary else WidgetPalette.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = buildString {
                                    append(DateTimeUtils.formatTimeRange(task.startTime, task.endTime))
                                    details.category?.let { append(" • ${it.name}") }
                                },
                                style = TextStyle(
                                    color = WidgetPalette.textSecondary,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Box(
                            modifier = GlanceModifier
                                .size(8.dp)
                                .cornerRadius(4.dp)
                                .background(WidgetPalette.priorityColor(task.priority))
                        ) {}
                    }
                }
            }
        }

        if (snapshot.upcomingTasks.isNotEmpty()) {
            Spacer(modifier = GlanceModifier.height(10.dp))
            Text(
                text = "UPCOMING",
                style = TextStyle(
                    color = WidgetPalette.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            snapshot.upcomingTasks.take(2).forEach { details ->
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(openTaskAction(details.task.id))
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = "${DateTimeUtils.formatDate(details.task.scheduledDate)} • ${details.task.title}",
                        style = TextStyle(
                            color = WidgetPalette.textSecondary,
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class LargeDayflowWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeDayflowWidget()
}
