package com.dayflow.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.focus.FocusTimerManager
import com.dayflow.app.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootAndTimeChangeReceiver : BroadcastReceiver() {

    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var summaryWorkScheduler: SummaryWorkScheduler
    @Inject lateinit var widgetUpdater: WidgetUpdater
    @Inject lateinit var focusTimerManager: FocusTimerManager

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        )
        if (action !in supported) return

        Log.i(ReminderScheduler.TAG, "BootAndTimeChangeReceiver.onReceive action=$action")
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                taskRepository.syncOverdueTasks()
                reminderScheduler.restoreAllFutureReminders()
                summaryWorkScheduler.rescheduleAll()
                widgetUpdater.refreshAllWidgets()
                focusTimerManager.restoreFromPersistence()
            } catch (e: Exception) {
                Log.e(ReminderScheduler.TAG, "Error handling $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
