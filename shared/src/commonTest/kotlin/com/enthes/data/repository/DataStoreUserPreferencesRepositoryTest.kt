package com.enthes.data.repository

import androidx.datastore.preferences.core.edit
import com.enthes.data.preferences.createTestPreferencesDataStore
import com.enthes.domain.model.AppLanguage
import com.enthes.domain.model.DEFAULT_REMINDER_HOUR
import com.enthes.domain.model.DEFAULT_REMINDER_MINUTE
import com.enthes.domain.model.ReminderConfig
import com.enthes.domain.model.ThemeMode
import com.enthes.domain.model.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreUserPreferencesRepositoryTest {

    @Test
    fun emitsDefaultsWhenStoreIsEmpty() = runTest {
        val dataStore = createTestPreferencesDataStore(backgroundScope)
        val repository = DataStoreUserPreferencesRepository(dataStore)

        val actual = repository.preferences.first()
        assertEquals(UserPreferences(), actual)
    }

    @Test
    fun setThemeModePersistsAndEmitsReactively() = runTest {
        val dataStore = createTestPreferencesDataStore(backgroundScope)
        val repository = DataStoreUserPreferencesRepository(dataStore)

        repository.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, repository.preferences.first().themeMode)

        repository.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, repository.preferences.first().themeMode)
    }

    @Test
    fun setLanguagePersistsAndEmitsReactively() = runTest {
        val dataStore = createTestPreferencesDataStore(backgroundScope)
        val repository = DataStoreUserPreferencesRepository(dataStore)

        repository.setLanguage(AppLanguage.SPANISH)
        assertEquals(AppLanguage.SPANISH, repository.preferences.first().language)

        repository.setLanguage(AppLanguage.ENGLISH)
        assertEquals(AppLanguage.ENGLISH, repository.preferences.first().language)
    }

    @Test
    fun setReminderPersistsAndPreservesOtherPreferences() = runTest {
        val dataStore = createTestPreferencesDataStore(backgroundScope)
        val repository = DataStoreUserPreferencesRepository(dataStore)

        repository.setThemeMode(ThemeMode.DARK)
        repository.setLanguage(AppLanguage.SPANISH)
        val expectedReminder = ReminderConfig(enabled = true, hour = 8, minute = 30)
        repository.setReminder(expectedReminder)

        val actual = repository.preferences.first()
        assertEquals(
            UserPreferences(
                themeMode = ThemeMode.DARK,
                language = AppLanguage.SPANISH,
                reminder = expectedReminder,
            ),
            actual,
        )
    }

    @Test
    fun corruptEnumAndReminderValuesFallbackSafelyToDefaults() = runTest {
        val dataStore = createTestPreferencesDataStore(backgroundScope)
        val repository = DataStoreUserPreferencesRepository(dataStore)

        dataStore.edit { prefs ->
            prefs[DataStoreUserPreferencesRepository.KEY_THEME_MODE] = "CORRUPT_THEME"
            prefs[DataStoreUserPreferencesRepository.KEY_APP_LANGUAGE] = "CORRUPT_LANG"
            prefs[DataStoreUserPreferencesRepository.KEY_REMINDER_ENABLED] = true
            prefs[DataStoreUserPreferencesRepository.KEY_REMINDER_HOUR] = 99
            prefs[DataStoreUserPreferencesRepository.KEY_REMINDER_MINUTE] = -5
        }

        val actual = repository.preferences.first()
        assertEquals(ThemeMode.SYSTEM, actual.themeMode)
        assertEquals(AppLanguage.SYSTEM, actual.language)
        assertEquals(
            ReminderConfig(
                enabled = true,
                hour = DEFAULT_REMINDER_HOUR,
                minute = DEFAULT_REMINDER_MINUTE,
            ),
            actual.reminder,
        )
    }

    @Test
    fun reminderPreferencesPersistAcrossDataStoreRestarts() = runTest {
        val fileSystem = FakeFileSystem()
        val fileName = "enthes_restart_test.preferences_pb"
        val expectedReminder = ReminderConfig(enabled = true, hour = 7, minute = 45)

        val firstScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
        try {
            val firstStore = createTestPreferencesDataStore(
                scope = firstScope,
                name = fileName,
                fileSystem = fileSystem,
            )
            val firstRepository = DataStoreUserPreferencesRepository(firstStore)
            firstRepository.setReminder(expectedReminder)
            assertEquals(expectedReminder, firstRepository.preferences.first().reminder)
        } finally {
            firstScope.cancel()
        }

        val restartedScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
        try {
            val restartedStore = createTestPreferencesDataStore(
                scope = restartedScope,
                name = fileName,
                fileSystem = fileSystem,
            )
            val restartedRepository = DataStoreUserPreferencesRepository(restartedStore)
            assertEquals(expectedReminder, restartedRepository.preferences.first().reminder)
        } finally {
            restartedScope.cancel()
        }
    }
}
