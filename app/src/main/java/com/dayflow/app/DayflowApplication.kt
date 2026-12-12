package com.dayflow.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.dayflow.app.data.repository.CategoryRepository
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.focus.FocusTimerManager
import com.dayflow.app.notifications.NotificationChannels
import com.dayflow.app.notifications.ReminderScheduler
import com.dayflow.app.notifications.SummaryWorkScheduler
import com.dayflow.app.widget.WidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class DayflowApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var categoryRepository: CategoryRepository
    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var summaryWorkScheduler: SummaryWorkScheduler
    @Inject lateinit var widgetUpdater: WidgetUpdater
    @Inject lateinit var focusTimerManager: FocusTimerManager

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureChannels(this)
        appScope.launch {
            categoryRepository.ensureDefaultCategories()
            taskRepository.syncOverdueTasks()
            reminderScheduler.restoreAllFutureReminders()
            summaryWorkScheduler.rescheduleAll()
            widgetUpdater.refreshAllWidgets()
            focusTimerManager.restoreFromPersistence()
        }
    }
}
