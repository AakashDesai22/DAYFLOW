package com.dayflow.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {
    const val CHANNEL_REMINDERS = "dayflow_reminders"
    const val CHANNEL_OVERDUE = "dayflow_overdue"
    const val CHANNEL_SUMMARIES = "dayflow_summaries"
    const val CHANNEL_FOCUS = "dayflow_focus"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_REMINDERS,
                "Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled reminders for your tasks and events"
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_FOCUS,
                "Focus Mode Timer",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a Focus Mode session finishes"
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_OVERDUE,
                "Overdue Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts for overdue tasks that need rescheduling"
            },
            NotificationChannel(
                CHANNEL_SUMMARIES,
                "Daily Agenda & Summaries",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Morning agenda and evening pending-task summaries"
            }
        )
        manager.createNotificationChannels(channels)
    }
}
