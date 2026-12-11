package com.dayflow.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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

    fun canUseExactAlarms(): Boolean = alarmManager?.canScheduleExactAlarms() == true

    fun scheduleReminder(reminder: ReminderEntity) {
        if (!reminder.isEnabled || reminder.hasFired) {
            cancelReminder(reminder.notificationId)
            return
        }
        val triggerAt = reminder.reminderDateTime
        if (triggerAt <= System.currentTimeMillis()) return

        val pendingIntent = buildAlarmPendingIntent(
            reminderId = reminder.id,
            taskId = reminder.taskId,
            notificationId = reminder.notificationId
        )
        val manager = alarmManager ?: return
        manager.cancel(pendingIntent)

        if (manager.canScheduleExactAlarms()) {
            try {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fallback to inexact Doze-compatible alarm below.
            }
        }
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent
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
        }
    }

    suspend fun cancelRemindersForTask(taskId: Long) {
        val reminders = reminderDao.getRemindersForTask(taskId)
        reminders.forEach { cancelReminder(it.notificationId) }
    }

    suspend fun scheduleRemindersForTask(taskId: Long) {
        val reminders = reminderDao.getRemindersForTask(taskId)
        reminders.forEach { scheduleReminder(it) }
    }

    suspend fun restoreAllFutureReminders() {
        val now = System.currentTimeMillis()
        val pending = reminderDao.getPendingFutureReminders(now)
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
}
