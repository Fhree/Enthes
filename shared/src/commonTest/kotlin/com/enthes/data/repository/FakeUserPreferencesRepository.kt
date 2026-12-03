package com.enthes.data.repository

import com.enthes.domain.model.AppLanguage
import com.enthes.domain.model.ReminderConfig
import com.enthes.domain.model.ThemeMode
import com.enthes.domain.model.UserPreferences
import com.enthes.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeUserPreferencesRepository(
    initialPreferences: UserPreferences = UserPreferences(),
) : UserPreferencesRepository {

    private val preferencesFlow = MutableStateFlow(initialPreferences)

    override val preferences: Flow<UserPreferences> = preferencesFlow.asStateFlow()

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        preferencesFlow.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        preferencesFlow.update { it.copy(language = language) }
    }

    override suspend fun setReminder(reminder: ReminderConfig) {
        preferencesFlow.update { it.copy(reminder = reminder) }
    }
}
