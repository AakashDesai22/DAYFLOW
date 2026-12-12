package com.dayflow.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dayflow.app.focus.FocusTimerManager
import com.dayflow.app.notifications.NotificationHelper
import com.dayflow.app.ui.navigation.DayflowApp
import com.dayflow.app.ui.navigation.ExternalLaunchRequest
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var focusTimerManager: FocusTimerManager

    private var launchRequest by mutableStateOf(ExternalLaunchRequest())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntent(intent)

        setContent {
            DayflowApp(
                launchRequest = launchRequest,
                onLaunchRequestConsumed = {
                    launchRequest = ExternalLaunchRequest()
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        focusTimerManager.syncFromClock()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?) {
        if (intent == null) return
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_OPEN_TASK_ID, -1L).takeIf { it > 0L }
        val quickAdd = intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_QUICK_ADD, false)
        val tab = intent.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB)
        if (taskId != null || quickAdd || tab != null) {
            launchRequest = ExternalLaunchRequest(
                taskId = taskId,
                openQuickAdd = quickAdd,
                openTab = tab,
                requestKey = System.currentTimeMillis()
            )
        }
    }
}
