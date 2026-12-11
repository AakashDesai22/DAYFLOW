package com.dayflow.app.ui.profile

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.data.preferences.UserPreferences
import com.dayflow.app.data.preferences.UserPreferencesDataStore
import com.dayflow.app.data.repository.BackupPayload
import com.dayflow.app.data.repository.BackupRepository
import com.dayflow.app.data.repository.TaskRepository
import com.dayflow.app.domain.model.ThemeMode
import com.dayflow.app.notifications.NotificationHelper
import com.dayflow.app.notifications.SummaryWorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ProfileUiState(
    val preferences: UserPreferences = UserPreferences(),
    val pendingReminderCount: Int = 0,
    val pendingRestorePayload: BackupPayload? = null,
    val statusMessage: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val summaryWorkScheduler: SummaryWorkScheduler,
    private val backupRepository: BackupRepository,
    private val taskRepository: TaskRepository,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    private val pendingRestoreFlow = MutableStateFlow<BackupPayload?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        preferencesDataStore.preferencesFlow,
        taskRepository.observePendingReminderCount(),
        pendingRestoreFlow,
        statusMessageFlow
    ) { prefs, pendingReminders, pendingRestore, status ->
        ProfileUiState(
            preferences = prefs,
            pendingReminderCount = pendingReminders,
            pendingRestorePayload = pendingRestore,
            statusMessage = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ProfileUiState()
    )

    fun updateUserName(name: String) {
        viewModelScope.launch { preferencesDataStore.updateUserName(name) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesDataStore.updateThemeMode(mode) }
    }

    fun updateMorningSummary(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesDataStore.updateMorningSummary(enabled, hour, minute)
            summaryWorkScheduler.scheduleMorningSummary(enabled, hour, minute)
        }
    }

    fun updateEveningSummary(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesDataStore.updateEveningSummary(enabled, hour, minute)
            summaryWorkScheduler.scheduleEveningSummary(enabled, hour, minute)
        }
    }

    fun updateOverdueAlerts(enabled: Boolean) {
        viewModelScope.launch { preferencesDataStore.updateOverdueAlerts(enabled) }
    }

    fun updateDefaultFocusMinutes(minutes: Int) {
        viewModelScope.launch { preferencesDataStore.updateDefaultFocusMinutes(minutes) }
    }

    fun updateShowCompletedOnHome(show: Boolean) {
        viewModelScope.launch { preferencesDataStore.updateShowCompletedHome(show) }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = backupRepository.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file.")
                }
            }
            statusMessageFlow.value = result.fold(
                onSuccess = { "Backup exported successfully." },
                onFailure = { "Export failed: ${it.localizedMessage}" }
            )
        }
    }

    fun inspectBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val rawResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read selected file.")
                }
            }
            rawResult.onFailure {
                statusMessageFlow.value = "Could not read file: ${it.localizedMessage}"
                return@launch
            }
            val parsed = backupRepository.validateBackupJson(rawResult.getOrThrow())
            parsed.onSuccess { payload ->
                pendingRestoreFlow.value = payload
            }.onFailure { err ->
                statusMessageFlow.value = err.localizedMessage ?: "Invalid backup file."
            }
        }
    }

    fun confirmRestore(replaceExisting: Boolean) {
        val payload = pendingRestoreFlow.value ?: return
        pendingRestoreFlow.value = null
        viewModelScope.launch {
            val summary = withContext(Dispatchers.IO) {
                backupRepository.restoreFromBackup(payload, replaceExisting)
            }
            summaryWorkScheduler.rescheduleAll()
            statusMessageFlow.value = buildString {
                append("Restored ${summary.tasksImported} tasks, ${summary.notesImported} notes, ${summary.focusSessionsImported} focus sessions")
                if (summary.duplicatesSkipped > 0) {
                    append(" (${summary.duplicatesSkipped} duplicates skipped)")
                }
            }
        }
    }

    fun dismissRestoreDialog() {
        pendingRestoreFlow.value = null
    }

    fun sendTestNotificationNow() {
        val sent = notificationHelper.showTestNotificationNow()
        statusMessageFlow.value = if (sent) {
            "Test notification sent."
        } else {
            "Notification permission is not granted."
        }
    }

    fun scheduleTestReminderInOneMinute() {
        viewModelScope.launch {
            val triggerAt = taskRepository.scheduleTestReminderInOneMinute()
            statusMessageFlow.value = "Scheduled 1-min test alarm for ${DateTimeUtils.formatTimestamp(triggerAt)}"
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }
}
