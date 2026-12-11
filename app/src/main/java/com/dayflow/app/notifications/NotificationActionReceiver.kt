package com.dayflow.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.TaskStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        Log.i(
            ReminderScheduler.TAG,
            "NotificationActionReceiver action=${intent.action} taskId=$taskId notificationId=$notificationId"
        )
        if (taskId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_COMPLETE_TASK -> {
                        taskRepository.setTaskStatus(taskId, TaskStatus.COMPLETED, syncWidgetNow = true)
                        if (notificationId > 0) notificationHelper.cancelNotification(notificationId)
                        Log.i(ReminderScheduler.TAG, "Completed taskId=$taskId from notification action")
                    }
                    ACTION_SNOOZE_TASK -> {
                        taskRepository.scheduleSnooze(taskId, snoozeMinutes = 15L)
                        if (notificationId > 0) notificationHelper.cancelNotification(notificationId)
                        Log.i(ReminderScheduler.TAG, "Snoozed taskId=$taskId for 15m from notification action")
                    }
                }
            } catch (e: Exception) {
                Log.e(ReminderScheduler.TAG, "Failed notification action=${intent.action} taskId=$taskId", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE_TASK = "com.dayflow.app.ACTION_COMPLETE_TASK"
        const val ACTION_SNOOZE_TASK = "com.dayflow.app.ACTION_SNOOZE_TASK"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
