package com.dayflow.app.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dayflow.app.data.local.dao.TaskDao
import com.dayflow.app.data.preferences.UserPreferencesDataStore
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.widget.WidgetUpdater
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate

@HiltWorker
class DailySummaryWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val taskDao: TaskDao,
    private val taskRepository: TaskRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val notificationHelper: NotificationHelper,
    private val summaryWorkScheduler: SummaryWorkScheduler,
    private val widgetUpdater: WidgetUpdater
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_SUMMARY_TYPE) ?: TYPE_MAINTENANCE
        val prefs = preferencesDataStore.getPreferences()
        val today = LocalDate.now()

        taskRepository.syncOverdueTasks(today)
        widgetUpdater.refreshAllWidgets()

        when (type) {
            TYPE_MORNING -> {
                if (prefs.morningSummaryEnabled) {
                    val todayPending = taskDao.getTodayPendingTasks(today)
                    notificationHelper.showMorningAgenda(todayPending)
                }
                summaryWorkScheduler.scheduleMorningSummary(
                    prefs.morningSummaryEnabled,
                    prefs.morningSummaryHour,
                    prefs.morningSummaryMinute
                )
            }
            TYPE_EVENING -> {
                val todayPending = taskDao.getTodayPendingTasks(today)
                val overdue = taskDao.getPastIncompleteTasks(today)
                if (prefs.eveningSummaryEnabled) {
                    notificationHelper.showEveningSummary(todayPending.size, overdue.size)
                }
                if (prefs.overdueAlertsEnabled && overdue.isNotEmpty()) {
                    notificationHelper.showOverdueAlert(overdue.size)
                }
                summaryWorkScheduler.scheduleEveningSummary(
                    prefs.eveningSummaryEnabled,
                    prefs.eveningSummaryHour,
                    prefs.eveningSummaryMinute
                )
            }
            TYPE_MAINTENANCE -> {
                // Overdue sync and widget refresh already executed above
            }
        }
        return Result.success()
    }

    companion object {
        const val KEY_SUMMARY_TYPE = "summary_type"
        const val TYPE_MORNING = "morning"
        const val TYPE_EVENING = "evening"
        const val TYPE_MAINTENANCE = "maintenance"
    }
}
