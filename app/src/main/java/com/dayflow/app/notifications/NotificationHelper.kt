package com.dayflow.app.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dayflow.app.MainActivity
import com.dayflow.app.R
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.core.util.PermissionHelper
import com.dayflow.app.data.local.entity.TaskEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Objects
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val EXTRA_OPEN_TASK_ID = "extra_open_task_id"
        const val EXTRA_OPEN_QUICK_ADD = "extra_open_quick_add"
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val NOTIF_ID_MORNING = 900001
        const val NOTIF_ID_EVENING = 900002
        const val NOTIF_ID_OVERDUE = 900003
        const val NOTIF_ID_FOCUS = 900004
        const val NOTIF_ID_TEST = 900099
    }

    fun showTaskReminder(task: TaskEntity, notificationId: Int) {
        val granted = PermissionHelper.hasNotificationPermission(context)
        if (!granted) {
            Log.w(ReminderScheduler.TAG, "Cannot show reminder notifId=$notificationId: POST_NOTIFICATIONS denied")
            return
        }
        NotificationChannels.ensureChannels(context)
        val channelImportance = context.getSystemService(NotificationManager::class.java)
            ?.getNotificationChannel(NotificationChannels.CHANNEL_REMINDERS)?.importance
        Log.d(ReminderScheduler.TAG, "Posting reminder notifId=$notificationId channelImportance=$channelImportance")

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TASK_ID, task.id)
        }
        val openPending = PendingIntent.getActivity(
            context,
            Objects.hash(notificationId, "open"),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_COMPLETE_TASK
            putExtra(NotificationActionReceiver.EXTRA_TASK_ID, task.id)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val completePending = PendingIntent.getBroadcast(
            context,
            Objects.hash(notificationId, "complete"),
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SNOOZE_TASK
            putExtra(NotificationActionReceiver.EXTRA_TASK_ID, task.id)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            Objects.hash(notificationId, "snooze"),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeSummary = DateTimeUtils.formatTimeRange(task.startTime, task.endTime)
        val bodyText = buildString {
            append(timeSummary)
            if (task.description.isNotBlank()) {
                append(" • ")
                append(task.description.take(80))
            }
        }

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.title)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Complete", completePending)
            .addAction(0, "Snooze 15m", snoozePending)
            .addAction(0, "Open", openPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            Log.i(ReminderScheduler.TAG, "NotificationManager.notify succeeded notifId=$notificationId")
        } catch (e: SecurityException) {
            Log.e(ReminderScheduler.TAG, "NotificationManager.notify failed with SecurityException", e)
        }
    }

    fun showTestNotificationNow(): Boolean {
        val granted = PermissionHelper.hasNotificationPermission(context)
        if (!granted) {
            Log.w(ReminderScheduler.TAG, "Test notification skipped: POST_NOTIFICATIONS denied")
            return false
        }
        NotificationChannels.ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, "home")
        }
        val openPending = PendingIntent.getActivity(
            context,
            NOTIF_ID_TEST,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("DAYFLOW Test Reminder")
            .setContentText("Notifications and high-priority reminders are working on this device.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_TEST, notification)
            Log.i(ReminderScheduler.TAG, "Immediate test notification posted")
            true
        } catch (e: SecurityException) {
            Log.e(ReminderScheduler.TAG, "Immediate test notification failed", e)
            false
        }
    }

    fun showMorningAgenda(todayTasks: List<TaskEntity>) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        NotificationChannels.ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, "home")
        }
        val openPending = PendingIntent.getActivity(
            context,
            NOTIF_ID_MORNING,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (todayTasks.isEmpty()) {
            "Fresh day ahead"
        } else {
            "Today's Agenda • ${todayTasks.size} task${if (todayTasks.size == 1) "" else "s"}"
        }
        val text = if (todayTasks.isEmpty()) {
            "Your schedule is clear today. Plan your top priorities in DAYFLOW."
        } else {
            todayTasks.take(4).joinToString("\n") { task ->
                "• ${DateTimeUtils.formatTime(task.startTime)} — ${task.title}"
            }
        }

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_SUMMARIES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(if (todayTasks.isEmpty()) text else "${todayTasks.first().title} and more")
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_MORNING, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showEveningSummary(pendingCount: Int, overdueCount: Int) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        if (pendingCount == 0 && overdueCount == 0) return
        NotificationChannels.ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, "tasks")
        }
        val openPending = PendingIntent.getActivity(
            context,
            NOTIF_ID_EVENING,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val message = buildString {
            append("You have $pendingCount pending task${if (pendingCount == 1) "" else "s"} today")
            if (overdueCount > 0) {
                append(" and $overdueCount overdue")
            }
            append(". Review or reschedule for tomorrow.")
        }

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_SUMMARIES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Evening Wrap-Up")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_EVENING, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showOverdueAlert(overdueCount: Int) {
        if (!PermissionHelper.hasNotificationPermission(context) || overdueCount <= 0) return
        NotificationChannels.ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, "calendar")
        }
        val openPending = PendingIntent.getActivity(
            context,
            NOTIF_ID_OVERDUE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val message = "$overdueCount overdue task${if (overdueCount == 1) "" else "s"} need attention. Tap to reschedule."
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_OVERDUE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Overdue Tasks")
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_OVERDUE, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showFocusCompletedNotification(taskTitle: String, durationSeconds: Long) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        NotificationChannels.ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, "focus")
        }
        val openPending = PendingIntent.getActivity(
            context,
            NOTIF_ID_FOCUS,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val label = taskTitle.ifBlank { "Deep Focus" }
        val durationText = DateTimeUtils.formatDurationSeconds(durationSeconds)
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Focus Session Complete")
            .setContentText("Finished $durationText • $label")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_FOCUS, notification)
            Log.i(ReminderScheduler.TAG, "Focus completion notification posted: $label ($durationText)")
        } catch (e: SecurityException) {
            Log.e(ReminderScheduler.TAG, "Focus completion notification failed", e)
        }
    }

    fun cancelNotification(notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
        Log.d(ReminderScheduler.TAG, "Cancelled notification notifId=$notificationId")
    }
}
