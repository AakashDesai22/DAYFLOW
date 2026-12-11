package com.dayflow.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dayflow.app.core.util.PermissionHelper
import com.dayflow.app.data.local.dao.ReminderDao
import com.dayflow.app.data.local.dao.TaskDao
import com.dayflow.app.domain.model.TaskStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var reminderDao: ReminderDao
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        Log.i(
            ReminderScheduler.TAG,
            "AlarmReceiver.onReceive action=${intent.action} hasNotifPerm=${PermissionHelper.hasNotificationPermission(context)}"
        )
        if (intent.action != ACTION_TASK_REMINDER) return
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (reminderId <= 0L || taskId <= 0L || notificationId <= 0) {
            Log.w(
                ReminderScheduler.TAG,
                "Invalid alarm extras reminderId=$reminderId taskId=$taskId notificationId=$notificationId"
            )
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val reminder = reminderDao.getReminderById(reminderId)
                if (reminder == null) {
                    Log.w(ReminderScheduler.TAG, "Reminder not found in DB id=$reminderId")
                    return@launch
                }
                if (!reminder.isEnabled || reminder.hasFired) {
                    Log.d(
                        ReminderScheduler.TAG,
                        "Reminder suppressed id=$reminderId isEnabled=${reminder.isEnabled} hasFired=${reminder.hasFired}"
                    )
                    return@launch
                }
                val task = taskDao.getTaskById(taskId)
                if (task == null) {
                    Log.w(ReminderScheduler.TAG, "Task not found for reminder taskId=$taskId")
                    return@launch
                }
                if (task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED) {
                    Log.d(ReminderScheduler.TAG, "Task already ${task.status}; skipping notification taskId=$taskId")
                    return@launch
                }
                reminderDao.markReminderFired(reminderId)
                notificationHelper.showTaskReminder(task, notificationId)
                Log.i(
                    ReminderScheduler.TAG,
                    "Delivered reminder notification id=$reminderId taskId=$taskId notifId=$notificationId title='${task.title}'"
                )
            } catch (e: Exception) {
                Log.e(ReminderScheduler.TAG, "Error handling alarm delivery reminderId=$reminderId", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TASK_REMINDER = "com.dayflow.app.ACTION_TASK_REMINDER"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
