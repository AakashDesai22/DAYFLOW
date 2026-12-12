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
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.TaskStatus

class MediumDayflowWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialSnapshot = WidgetDataLoader.load(context)
        provideContent {
            currentState<Preferences>()[WIDGET_REFRESH_KEY]
            val snapshot by WidgetDataLoader.observe(context).collectAsState(initial = initialSnapshot)
            MediumWidgetContent(context, snapshot)
        }
    }
}

@Composable
private fun MediumWidgetContent(context: Context, snapshot: WidgetSnapshot) {
    val openApp = openAppAction(context)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(WidgetPalette.glassBorder)
            .clickable(openApp)
            .padding(1.5.dp)
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(20.5.dp)
                .background(WidgetPalette.glassShell)
                .clickable(openApp)
                .padding(14.dp)
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(openApp),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "Today • ${DateTimeUtils.formatDate(snapshot.today)}",
                        style = TextStyle(
                            color = WidgetPalette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(10.dp)
                        .background(WidgetPalette.glassChip)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${snapshot.remainingCount} left",
                        style = TextStyle(
                            color = WidgetPalette.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            if (snapshot.todayTasks.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(14.dp)
                        .background(WidgetPalette.glassInnerCard)
                        .clickable(openApp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All clear today — tap anywhere to open DAYFLOW",
                        style = TextStyle(
                            color = WidgetPalette.textSecondary,
                            fontSize = 12.sp
                        )
                    )
                }
            } else {
                // Bounded Column keeps all empty space below items clickable to open the app
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(openApp)
                ) {
                    snapshot.todayTasks.take(4).forEach { details ->
                        val task = details.task
                        val isDone = task.status == TaskStatus.COMPLETED
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 2.5.dp)
                                .cornerRadius(12.dp)
                                .background(WidgetPalette.glassInnerCard)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.Vertical.CenterVertically
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .width(3.dp)
                                    .height(22.dp)
                                    .cornerRadius(2.dp)
                                    .background(WidgetPalette.statusColor(task.status))
                            ) {}
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            CheckBox(
                                checked = isDone,
                                onCheckedChange = toggleTaskAction(task.id)
                            )
                            Spacer(modifier = GlanceModifier.width(6.dp))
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
                                task.startTime?.let {
                                    Text(
                                        text = DateTimeUtils.formatTime(it),
                                        style = TextStyle(
                                            color = if (task.status == TaskStatus.OVERDUE) WidgetPalette.danger else WidgetPalette.textSecondary,
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            Box(
                                modifier = GlanceModifier
                                    .width(7.dp)
                                    .height(7.dp)
                                    .cornerRadius(3.5.dp)
                                    .background(WidgetPalette.priorityColor(task.priority))
                            ) {}
                        }
                    }
                }
                Spacer(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .clickable(openApp)
                )
            }
        }
    }
}

class MediumDayflowWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediumDayflowWidget()
}
