package com.dayflow.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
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
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.TaskStatus

class LargeDayflowWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialSnapshot = WidgetDataLoader.load(context)
        provideContent {
            currentState<Preferences>()[WIDGET_REFRESH_KEY]
            val snapshot by WidgetDataLoader.observe(context).collectAsState(initial = initialSnapshot)
            LargeWidgetContent(context, snapshot)
        }
    }
}

@Composable
private fun LargeWidgetContent(context: Context, snapshot: WidgetSnapshot) {
    val openApp = openAppAction(context)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(WidgetPalette.glassBorder)
            .clickable(openApp)
            .padding(1.5.dp)
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(22.5.dp)
                .background(WidgetPalette.glassShell)
                .clickable(openApp)
                .padding(15.dp)
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(openApp),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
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
                        .clickable(openQuickAddAction(context))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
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
                        .background(WidgetPalette.glassInnerCard)
                        .clickable(openApp)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tasks scheduled today. Tap + Quick Add or tap anywhere to open DAYFLOW.",
                        style = TextStyle(
                            color = WidgetPalette.textSecondary,
                            fontSize = 12.sp
                        )
                    )
                }
            } else {
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(openApp)
                ) {
                    snapshot.todayTasks.take(5).forEach { details ->
                        val task = details.task
                        val isDone = task.status == TaskStatus.COMPLETED
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .cornerRadius(13.dp)
                                .background(WidgetPalette.glassInnerCard)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Vertical.CenterVertically
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .width(3.dp)
                                    .height(24.dp)
                                    .cornerRadius(2.dp)
                                    .background(WidgetPalette.statusColor(task.status))
                            ) {}
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            CheckBox(
                                checked = isDone,
                                onCheckedChange = toggleTaskAction(task.id)
                            )
                            Spacer(modifier = GlanceModifier.width(8.dp))
                            Column(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .clickable(openTaskAction(context, task.id))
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
                                        color = if (task.status == TaskStatus.OVERDUE) WidgetPalette.danger else WidgetPalette.textSecondary,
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

            Spacer(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .clickable(openApp)
            )

            if (snapshot.upcomingTasks.isNotEmpty()) {
                Spacer(modifier = GlanceModifier.height(6.dp))
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(12.dp)
                        .background(WidgetPalette.glassChip)
                        .clickable(openApp)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "UPCOMING",
                        style = TextStyle(
                            color = WidgetPalette.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(3.dp))
                    snapshot.upcomingTasks.take(2).forEach { details ->
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .clickable(openTaskAction(context, details.task.id))
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Vertical.CenterVertically
                        ) {
                            Text(
                                text = "${DateTimeUtils.formatDate(details.task.scheduledDate)} • ${details.task.title}",
                                style = TextStyle(
                                    color = WidgetPalette.textPrimary,
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

class LargeDayflowWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeDayflowWidget()
}
