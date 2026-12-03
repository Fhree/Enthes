package com.enthes.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.enthes.domain.model.AppLanguage
import com.enthes.domain.model.DEFAULT_REMINDER_HOUR
import com.enthes.domain.model.DEFAULT_REMINDER_MINUTE
import com.enthes.domain.model.ReminderConfig
import com.enthes.domain.model.ThemeMode
import com.enthes.domain.model.UserPreferences
import com.enthes.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class DataStoreUserPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesRepository {

    override val preferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs.toUserPreferences() }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = themeMode.name
        }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[KEY_APP_LANGUAGE] = language.name
        }
    }

    override suspend fun setReminder(reminder: ReminderConfig) {
        dataStore.edit { prefs ->
            prefs[KEY_REMINDER_ENABLED] = reminder.enabled
            prefs[KEY_REMINDER_HOUR] = reminder.hour
            prefs[KEY_REMINDER_MINUTE] = reminder.minute
        }
    }

    private fun Preferences.toUserPreferences(): UserPreferences {
        val themeMode = ThemeMode.entries.firstOrNull { it.name == this[KEY_THEME_MODE] }
            ?: ThemeMode.SYSTEM
        val language = AppLanguage.entries.firstOrNull { it.name == this[KEY_APP_LANGUAGE] }
            ?: AppLanguage.SYSTEM
        val reminderEnabled = this[KEY_REMINDER_ENABLED] ?: false
        val reminderHour = this[KEY_REMINDER_HOUR]?.takeIf { it in (0..23) }
            ?: DEFAULT_REMINDER_HOUR
        val reminderMinute = this[KEY_REMINDER_MINUTE]?.takeIf { it in (0..59) }
            ?: DEFAULT_REMINDER_MINUTE

        return UserPreferences(
            themeMode = themeMode,
            language = language,
            reminder = ReminderConfig(
                enabled = reminderEnabled,
                hour = reminderHour,
                minute = reminderMinute,
            ),
        )
    }

    internal companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val KEY_REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val KEY_REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }
}
