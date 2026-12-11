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
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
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
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.dayflow.app.core.util.DateTimeUtils
import kotlin.math.roundToInt

class SmallDayflowWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialSnapshot = WidgetDataLoader.load(context)
        provideContent {
            currentState<Preferences>()[WIDGET_REFRESH_KEY]
            val snapshot by WidgetDataLoader.observe(context).collectAsState(initial = initialSnapshot)
            SmallWidgetContent(context, snapshot)
        }
    }
}

@Composable
private fun SmallWidgetContent(context: Context, snapshot: WidgetSnapshot) {
    // Outer 1.5dp translucent glass border wrapper + full-surface clickable root
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(WidgetPalette.glassBorder)
            .clickable(openAppAction(context))
            .padding(1.5.dp)
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(20.5.dp)
                .background(WidgetPalette.glassShell)
                .clickable(openAppAction(context))
                .padding(14.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "DAYFLOW",
                    style = TextStyle(
                        color = WidgetPalette.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(8.dp)
                        .background(WidgetPalette.glassChip)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${(snapshot.progress * 100).roundToInt()}%",
                        style = TextStyle(
                            color = WidgetPalette.success,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = DateTimeUtils.formatDate(snapshot.today),
                style = TextStyle(
                    color = WidgetPalette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.defaultWeight())

            Text(
                text = "${snapshot.completedCount}/${snapshot.totalCount}",
                style = TextStyle(
                    color = WidgetPalette.primary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.height(6.dp))
            LinearProgressIndicator(
                progress = snapshot.progress,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .cornerRadius(3.dp),
                color = WidgetPalette.secondary,
                backgroundColor = WidgetPalette.progressTrack
            )
            Spacer(modifier = GlanceModifier.height(6.dp))
            Text(
                text = if (snapshot.totalCount == 0) "Clear schedule" else "${snapshot.remainingCount} remaining",
                style = TextStyle(
                    color = WidgetPalette.textSecondary,
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
        }
    }
}

class SmallDayflowWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallDayflowWidget()
}
