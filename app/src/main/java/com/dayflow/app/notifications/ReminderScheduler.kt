package com.dayflow.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.core.util.PermissionHelper
import com.dayflow.app.data.local.dao.ReminderDao
import com.dayflow.app.data.local.entity.ReminderEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reminderDao: ReminderDao
) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun canUseExactAlarms(): Boolean = PermissionHelper.canScheduleExactAlarms(context)

    fun scheduleReminder(reminder: ReminderEntity) {
        if (!reminder.isEnabled || reminder.hasFired) {
            Log.d(
                TAG,
                "Skipping reminder id=${reminder.id} taskId=${reminder.taskId}: isEnabled=${reminder.isEnabled}, hasFired=${reminder.hasFired}"
            )
            cancelReminder(reminder.notificationId)
            return
        }

        val now = System.currentTimeMillis()
        val rawTriggerAt = reminder.reminderDateTime
        if (rawTriggerAt < now - GRACE_PAST_WINDOW_MS) {
            Log.w(
                TAG,
                "Skipping past reminder id=${reminder.id} taskId=${reminder.taskId} scheduled=${DateTimeUtils.formatTimestamp(rawTriggerAt)} now=${DateTimeUtils.formatTimestamp(now)}"
            )
            return
        }

        val triggerAt = if (rawTriggerAt <= now) now + 1500L else rawTriggerAt
        val pendingIntent = buildAlarmPendingIntent(
            reminderId = reminder.id,
            taskId = reminder.taskId,
            notificationId = reminder.notificationId
        )
        val manager = alarmManager
        if (manager == null) {
            Log.e(TAG, "AlarmManager unavailable; cannot schedule reminder id=${reminder.id}")
            return
        }
        manager.cancel(pendingIntent)

        val exactPermitted = PermissionHelper.canScheduleExactAlarms(context)
        if (exactPermitted) {
            try {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
                Log.i(
                    TAG,
                    "Scheduled EXACT alarm reminderId=${reminder.id} taskId=${reminder.taskId} notifId=${reminder.notificationId} at=${DateTimeUtils.formatTimestamp(triggerAt)} ($triggerAt)"
                )
                return
            } catch (e: SecurityException) {
                Log.w(TAG, "Exact alarm SecurityException; falling back to inexact alarm", e)
            }
        } else {
            Log.w(TAG, "Exact alarm permission not granted; scheduling INEXACT fallback")
        }

        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent
        )
        Log.i(
            TAG,
            "Scheduled INEXACT alarm reminderId=${reminder.id} taskId=${reminder.taskId} notifId=${reminder.notificationId} at=${DateTimeUtils.formatTimestamp(triggerAt)} ($triggerAt)"
        )
    }

    fun cancelReminder(notificationId: Int) {
        val manager = alarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TASK_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            manager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.d(TAG, "Cancelled alarm for notificationId=$notificationId")
        }
    }

    suspend fun cancelRemindersForTask(taskId: Long) {
        val reminders = reminderDao.getRemindersForTask(taskId)
        Log.d(TAG, "Cancelling ${reminders.size} reminders for taskId=$taskId")
        reminders.forEach { cancelReminder(it.notificationId) }
    }

    suspend fun scheduleRemindersForTask(taskId: Long) {
        val reminders = reminderDao.getRemindersForTask(taskId)
        Log.d(TAG, "Scheduling ${reminders.size} reminders for taskId=$taskId")
        reminders.forEach { scheduleReminder(it) }
    }

    suspend fun restoreAllFutureReminders() {
        val now = System.currentTimeMillis() - GRACE_PAST_WINDOW_MS
        val pending = reminderDao.getPendingFutureReminders(now)
        Log.i(TAG, "Restoring ${pending.size} pending reminders")
        pending.forEach { scheduleReminder(it) }
    }

    private fun buildAlarmPendingIntent(
        reminderId: Long,
        taskId: Long,
        notificationId: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TASK_REMINDER
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(AlarmReceiver.EXTRA_TASK_ID, taskId)
            putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val TAG = "DayflowReminders"
        const val GRACE_PAST_WINDOW_MS = 60_000L
    }
}
