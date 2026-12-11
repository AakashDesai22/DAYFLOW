package com.dayflow.app.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.dayflow.app.data.preferences.UserPreferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SummaryWorkScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: UserPreferencesDataStore
) {
    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    suspend fun rescheduleAll() {
        val prefs = preferencesDataStore.getPreferences()
        scheduleMorningSummary(prefs.morningSummaryEnabled, prefs.morningSummaryHour, prefs.morningSummaryMinute)
        scheduleEveningSummary(prefs.eveningSummaryEnabled, prefs.eveningSummaryHour, prefs.eveningSummaryMinute)
        schedulePeriodicMaintenance()
    }

    fun scheduleMorningSummary(enabled: Boolean, hour: Int, minute: Int) {
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_MORNING)
            return
        }
        val delayMillis = computeDelayUntilNext(hour, minute)
        val request = OneTimeWorkRequestBuilder<DailySummaryWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(DailySummaryWorker.KEY_SUMMARY_TYPE to DailySummaryWorker.TYPE_MORNING))
            .build()
        workManager.enqueueUniqueWork(WORK_MORNING, ExistingWorkPolicy.REPLACE, request)
    }

    fun scheduleEveningSummary(enabled: Boolean, hour: Int, minute: Int) {
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_EVENING)
            return
        }
        val delayMillis = computeDelayUntilNext(hour, minute)
        val request = OneTimeWorkRequestBuilder<DailySummaryWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(DailySummaryWorker.KEY_SUMMARY_TYPE to DailySummaryWorker.TYPE_EVENING))
            .build()
        workManager.enqueueUniqueWork(WORK_EVENING, ExistingWorkPolicy.REPLACE, request)
    }

    fun schedulePeriodicMaintenance() {
        val request = PeriodicWorkRequestBuilder<DailySummaryWorker>(6, TimeUnit.HOURS)
            .setInputData(workDataOf(DailySummaryWorker.KEY_SUMMARY_TYPE to DailySummaryWorker.TYPE_MAINTENANCE))
            .build()
        workManager.enqueueUniquePeriodicWork(
            WORK_MAINTENANCE,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun computeDelayUntilNext(hour: Int, minute: Int): Long {
        val now = ZonedDateTime.now()
        var target = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(1000L)
    }

    companion object {
        private const val WORK_MORNING = "dayflow_morning_summary"
        private const val WORK_EVENING = "dayflow_evening_summary"
        private const val WORK_MAINTENANCE = "dayflow_periodic_maintenance"
    }
}
