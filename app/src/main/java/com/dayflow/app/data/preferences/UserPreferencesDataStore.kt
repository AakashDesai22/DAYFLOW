package com.dayflow.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dayflow.app.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dayflow_preferences")

@Serializable
data class UserPreferences(
    val userName: String = "Achiever",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val morningSummaryEnabled: Boolean = true,
    val morningSummaryHour: Int = 8,
    val morningSummaryMinute: Int = 0,
    val eveningSummaryEnabled: Boolean = true,
    val eveningSummaryHour: Int = 20,
    val eveningSummaryMinute: Int = 30,
    val overdueAlertsEnabled: Boolean = true,
    val defaultFocusMinutes: Int = 25,
    val showCompletedTasksOnHome: Boolean = true
)

data class PersistedFocusSession(
    val isActive: Boolean = false,
    val isRunning: Boolean = false,
    val taskId: Long? = null,
    val taskTitle: String = "",
    val targetDurationSeconds: Long = 25 * 60L,
    val sessionStartMillis: Long = 0L,
    val anchorElapsedSeconds: Long = 0L,
    val segmentStartMillis: Long = 0L
)

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MORNING_ENABLED = booleanPreferencesKey("morning_enabled")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val EVENING_ENABLED = booleanPreferencesKey("evening_enabled")
        val EVENING_HOUR = intPreferencesKey("evening_hour")
        val EVENING_MINUTE = intPreferencesKey("evening_minute")
        val OVERDUE_ALERTS = booleanPreferencesKey("overdue_alerts")
        val DEFAULT_FOCUS_MINUTES = intPreferencesKey("default_focus_minutes")
        val SHOW_COMPLETED_HOME = booleanPreferencesKey("show_completed_home")
        val FOCUS_ACTIVE = booleanPreferencesKey("focus_is_active")
        val FOCUS_RUNNING = booleanPreferencesKey("focus_is_running")
        val FOCUS_TASK_ID = longPreferencesKey("focus_task_id")
        val FOCUS_TASK_TITLE = stringPreferencesKey("focus_task_title")
        val FOCUS_TARGET_SECONDS = longPreferencesKey("focus_target_seconds")
        val FOCUS_START_MILLIS = longPreferencesKey("focus_session_start_millis")
        val FOCUS_ANCHOR_ELAPSED = longPreferencesKey("focus_anchor_elapsed_seconds")
        val FOCUS_SEGMENT_START = longPreferencesKey("focus_segment_start_millis")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            userName = prefs[Keys.USER_NAME] ?: "Achiever",
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.SYSTEM)
            } ?: ThemeMode.SYSTEM,
            morningSummaryEnabled = prefs[Keys.MORNING_ENABLED] ?: true,
            morningSummaryHour = prefs[Keys.MORNING_HOUR] ?: 8,
            morningSummaryMinute = prefs[Keys.MORNING_MINUTE] ?: 0,
            eveningSummaryEnabled = prefs[Keys.EVENING_ENABLED] ?: true,
            eveningSummaryHour = prefs[Keys.EVENING_HOUR] ?: 20,
            eveningSummaryMinute = prefs[Keys.EVENING_MINUTE] ?: 30,
            overdueAlertsEnabled = prefs[Keys.OVERDUE_ALERTS] ?: true,
            defaultFocusMinutes = prefs[Keys.DEFAULT_FOCUS_MINUTES] ?: 25,
            showCompletedTasksOnHome = prefs[Keys.SHOW_COMPLETED_HOME] ?: true
        )
    }

    suspend fun getPreferences(): UserPreferences = preferencesFlow.first()

    suspend fun updateUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.ifBlank { "Achiever" }.trim() }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateMorningSummary(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.MORNING_ENABLED] = enabled
            it[Keys.MORNING_HOUR] = hour.coerceIn(0, 23)
            it[Keys.MORNING_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun updateEveningSummary(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.EVENING_ENABLED] = enabled
            it[Keys.EVENING_HOUR] = hour.coerceIn(0, 23)
            it[Keys.EVENING_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun updateOverdueAlerts(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OVERDUE_ALERTS] = enabled }
    }

    suspend fun updateDefaultFocusMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_FOCUS_MINUTES] = minutes.coerceIn(1, 480) }
    }

    suspend fun getFocusSession(): PersistedFocusSession {
        val prefs = context.dataStore.data.first()
        val rawTaskId = prefs[Keys.FOCUS_TASK_ID] ?: -1L
        return PersistedFocusSession(
            isActive = prefs[Keys.FOCUS_ACTIVE] ?: false,
            isRunning = prefs[Keys.FOCUS_RUNNING] ?: false,
            taskId = rawTaskId.takeIf { it > 0L },
            taskTitle = prefs[Keys.FOCUS_TASK_TITLE] ?: "",
            targetDurationSeconds = prefs[Keys.FOCUS_TARGET_SECONDS] ?: (25 * 60L),
            sessionStartMillis = prefs[Keys.FOCUS_START_MILLIS] ?: 0L,
            anchorElapsedSeconds = prefs[Keys.FOCUS_ANCHOR_ELAPSED] ?: 0L,
            segmentStartMillis = prefs[Keys.FOCUS_SEGMENT_START] ?: 0L
        )
    }

    suspend fun saveFocusSession(session: PersistedFocusSession) {
        context.dataStore.edit {
            it[Keys.FOCUS_ACTIVE] = session.isActive
            it[Keys.FOCUS_RUNNING] = session.isRunning
            it[Keys.FOCUS_TASK_ID] = session.taskId ?: -1L
            it[Keys.FOCUS_TASK_TITLE] = session.taskTitle
            it[Keys.FOCUS_TARGET_SECONDS] = session.targetDurationSeconds
            it[Keys.FOCUS_START_MILLIS] = session.sessionStartMillis
            it[Keys.FOCUS_ANCHOR_ELAPSED] = session.anchorElapsedSeconds
            it[Keys.FOCUS_SEGMENT_START] = session.segmentStartMillis
        }
    }

    suspend fun clearFocusSession() {
        context.dataStore.edit {
            it[Keys.FOCUS_ACTIVE] = false
            it[Keys.FOCUS_RUNNING] = false
            it[Keys.FOCUS_TASK_ID] = -1L
            it[Keys.FOCUS_TASK_TITLE] = ""
            it[Keys.FOCUS_TARGET_SECONDS] = 25 * 60L
            it[Keys.FOCUS_START_MILLIS] = 0L
            it[Keys.FOCUS_ANCHOR_ELAPSED] = 0L
            it[Keys.FOCUS_SEGMENT_START] = 0L
        }
    }

    suspend fun updateShowCompletedHome(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_COMPLETED_HOME] = show }
    }

    suspend fun restorePreferences(prefs: UserPreferences) {
        context.dataStore.edit {
            it[Keys.USER_NAME] = prefs.userName.ifBlank { "Achiever" }
            it[Keys.THEME_MODE] = prefs.themeMode.name
            it[Keys.MORNING_ENABLED] = prefs.morningSummaryEnabled
            it[Keys.MORNING_HOUR] = prefs.morningSummaryHour.coerceIn(0, 23)
            it[Keys.MORNING_MINUTE] = prefs.morningSummaryMinute.coerceIn(0, 59)
            it[Keys.EVENING_ENABLED] = prefs.eveningSummaryEnabled
            it[Keys.EVENING_HOUR] = prefs.eveningSummaryHour.coerceIn(0, 23)
            it[Keys.EVENING_MINUTE] = prefs.eveningSummaryMinute.coerceIn(0, 59)
            it[Keys.OVERDUE_ALERTS] = prefs.overdueAlertsEnabled
            it[Keys.DEFAULT_FOCUS_MINUTES] = prefs.defaultFocusMinutes.coerceIn(1, 480)
            it[Keys.SHOW_COMPLETED_HOME] = prefs.showCompletedTasksOnHome
        }
    }
}
