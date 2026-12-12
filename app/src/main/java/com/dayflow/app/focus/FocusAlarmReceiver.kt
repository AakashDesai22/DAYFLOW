package com.dayflow.app.focus

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class FocusAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var focusTimerManager: FocusTimerManager

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FOCUS_COMPLETE) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                focusTimerManager.syncFromClockAndHandleCompletion()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_FOCUS_COMPLETE = "com.dayflow.app.ACTION_FOCUS_COMPLETE"
    }
}
