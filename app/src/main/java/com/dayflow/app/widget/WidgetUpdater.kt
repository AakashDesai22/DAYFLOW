package com.dayflow.app.widget

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

val WIDGET_REFRESH_KEY = longPreferencesKey("widget_refresh_ts")

@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAllWidgetsAsync() {
        scope.launch {
            refreshAllWidgets()
        }
    }

    suspend fun refreshAllWidgets() {
        val manager = GlanceAppWidgetManager(context)
        val ts = System.currentTimeMillis()
        coroutineScope {
            launch { updateWidgetType(manager, SmallDayflowWidget(), ts) }
            launch { updateWidgetType(manager, MediumDayflowWidget(), ts) }
            launch { updateWidgetType(manager, LargeDayflowWidget(), ts) }
        }
    }

    private suspend fun <T : GlanceAppWidget> updateWidgetType(
        manager: GlanceAppWidgetManager,
        widget: T,
        timestamp: Long
    ) {
        runCatching {
            val ids = manager.getGlanceIds(widget::class.java)
            ids.forEach { glanceId ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[WIDGET_REFRESH_KEY] = timestamp
                    }
                }
                widget.update(context, glanceId)
            }
            if (ids.isNotEmpty()) {
                Log.d(TAG, "Updated ${ids.size} instance(s) of ${widget::class.java.simpleName} at $timestamp")
            }
        }.onFailure {
            Log.w(TAG, "${widget::class.java.simpleName} update failed", it)
        }
    }

    companion object {
        private const val TAG = "DayflowWidgets"
    }
}
