package com.dayflow.app.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.action.actionParametersOf
import com.dayflow.app.MainActivity
import com.dayflow.app.notifications.NotificationHelper
import dagger.hilt.android.EntryPointAccessors

object WidgetActionKeys {
    val TaskId = ActionParameters.Key<Long>("task_id")
    val OpenQuickAdd = ActionParameters.Key<Boolean>("open_quick_add")
}

class ToggleTaskCompletionAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[WidgetActionKeys.TaskId] ?: return
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        entryPoint.taskRepository().toggleTaskCompletion(taskId)
    }
}

class OpenAppAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[WidgetActionKeys.TaskId]
        val quickAdd = parameters[WidgetActionKeys.OpenQuickAdd] ?: false
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (taskId != null && taskId > 0L) {
                putExtra(NotificationHelper.EXTRA_OPEN_TASK_ID, taskId)
            }
            if (quickAdd) {
                putExtra(NotificationHelper.EXTRA_OPEN_QUICK_ADD, true)
            }
        }
        context.startActivity(intent)
    }
}

fun openAppAction() = actionRunCallback<OpenAppAction>()

fun openTaskAction(taskId: Long) = actionRunCallback<OpenAppAction>(
    actionParametersOf(WidgetActionKeys.TaskId to taskId)
)

fun openQuickAddAction() = actionRunCallback<OpenAppAction>(
    actionParametersOf(WidgetActionKeys.OpenQuickAdd to true)
)

fun toggleTaskAction(taskId: Long) = actionRunCallback<ToggleTaskCompletionAction>(
    actionParametersOf(WidgetActionKeys.TaskId to taskId)
)
