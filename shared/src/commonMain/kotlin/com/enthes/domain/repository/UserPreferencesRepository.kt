package com.enthes.domain.repository

import com.enthes.domain.model.AppLanguage
import com.enthes.domain.model.ReminderConfig
import com.enthes.domain.model.ThemeMode
import com.enthes.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setReminder(reminder: ReminderConfig)
}
