package com.dayflow.app.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import com.dayflow.app.MainActivity
import com.dayflow.app.notifications.NotificationHelper
import dagger.hilt.android.EntryPointAccessors

object WidgetActionKeys {
    val TaskId = ActionParameters.Key<Long>("task_id")
}

class ToggleTaskCompletionAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[WidgetActionKeys.TaskId] ?: return
        Log.d("DayflowWidgets", "ToggleTaskCompletionAction taskId=$taskId glanceId=$glanceId")
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        entryPoint.taskRepository().toggleTaskCompletion(taskId, syncWidgetNow = true)
    }
}

fun openAppAction(context: Context): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        data = Uri.parse("dayflow://widget/home")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    return actionStartActivity(intent)
}

fun openTaskAction(context: Context, taskId: Long): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        data = Uri.parse("dayflow://widget/task/$taskId")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(NotificationHelper.EXTRA_OPEN_TASK_ID, taskId)
    }
    return actionStartActivity(intent)
}

fun openQuickAddAction(context: Context): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        data = Uri.parse("dayflow://widget/quick_add")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(NotificationHelper.EXTRA_OPEN_QUICK_ADD, true)
    }
    return actionStartActivity(intent)
}

fun toggleTaskAction(taskId: Long): Action = actionRunCallback<ToggleTaskCompletionAction>(
    actionParametersOf(WidgetActionKeys.TaskId to taskId)
)
