package com.dayflow.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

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
        runCatching { SmallDayflowWidget().updateAll(context) }
        runCatching { MediumDayflowWidget().updateAll(context) }
        runCatching { LargeDayflowWidget().updateAll(context) }
    }
}
