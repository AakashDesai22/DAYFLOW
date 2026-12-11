package com.dayflow.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
        context.dataStore.edit { it[Keys.DEFAULT_FOCUS_MINUTES] = minutes.coerceIn(5, 180) }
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
            it[Keys.DEFAULT_FOCUS_MINUTES] = prefs.defaultFocusMinutes.coerceIn(5, 180)
            it[Keys.SHOW_COMPLETED_HOME] = prefs.showCompletedTasksOnHome
        }
    }
}
