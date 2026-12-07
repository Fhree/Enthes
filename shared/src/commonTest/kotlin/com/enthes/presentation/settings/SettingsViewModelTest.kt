package com.enthes.presentation.settings

import com.enthes.data.repository.FakeUserPreferencesRepository
import com.enthes.domain.model.AppLanguage
import com.enthes.domain.model.ReminderConfig
import com.enthes.domain.model.ThemeMode
import com.enthes.domain.model.UserPreferences
import com.enthes.presentation.theme.isDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateIsLoadingThenEmitsDefaultPreferences() = runTest(testDispatcher) {
        val repository = FakeUserPreferencesRepository()
        val viewModel = SettingsViewModel(repository)

        assertEquals(SettingsUiState(isLoading = true), viewModel.uiState.value)

        val states = mutableListOf<SettingsUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { states.add(it) }
        }

        advanceUntilIdle()

        assertEquals(
            listOf(
                SettingsUiState(isLoading = true),
                SettingsUiState(preferences = UserPreferences(), isLoading = false),
            ),
            states,
        )
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(ThemeMode.SYSTEM, viewModel.uiState.value.preferences.themeMode)
    }

    @Test
    fun initialStateEmitsPersistedPreferences() = runTest(testDispatcher) {
        val persisted = UserPreferences(
            themeMode = ThemeMode.DARK,
            language = AppLanguage.SPANISH,
            reminder = ReminderConfig(enabled = true, hour = 8, minute = 30),
        )
        val repository = FakeUserPreferencesRepository(initialPreferences = persisted)
        val viewModel = SettingsViewModel(repository)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        advanceUntilIdle()

        assertEquals(
            SettingsUiState(preferences = persisted, isLoading = false),
            viewModel.uiState.value,
        )
    }

    @Test
    fun onSelectThemeModeUpdatesUiStateAndRepositoryWhilePreservingOtherPreferences() = runTest(testDispatcher) {
        val initial = UserPreferences(
            themeMode = ThemeMode.SYSTEM,
            language = AppLanguage.ENGLISH,
            reminder = ReminderConfig(enabled = true, hour = 21, minute = 15),
        )
        val repository = FakeUserPreferencesRepository(initialPreferences = initial)
        val viewModel = SettingsViewModel(repository)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.onEvent(SettingsEvent.OnSelectThemeMode(ThemeMode.LIGHT))
        advanceUntilIdle()

        assertEquals(initial.copy(themeMode = ThemeMode.LIGHT), viewModel.uiState.value.preferences)
        assertEquals(ThemeMode.LIGHT, repository.preferences.first().themeMode)

        viewModel.onEvent(SettingsEvent.OnSelectThemeMode(ThemeMode.DARK))
        advanceUntilIdle()

        assertEquals(initial.copy(themeMode = ThemeMode.DARK), viewModel.uiState.value.preferences)
        assertEquals(ThemeMode.DARK, repository.preferences.first().themeMode)

        viewModel.onEvent(SettingsEvent.OnSelectThemeMode(ThemeMode.SYSTEM))
        advanceUntilIdle()

        assertEquals(initial.copy(themeMode = ThemeMode.SYSTEM), viewModel.uiState.value.preferences)
        assertEquals(ThemeMode.SYSTEM, repository.preferences.first().themeMode)
    }

    @Test
    fun themeModeResolvesDarkThemeAcrossSystemLightAndDarkModes() {
        assertFalse(ThemeMode.SYSTEM.isDarkTheme(systemInDarkTheme = false))
        assertTrue(ThemeMode.SYSTEM.isDarkTheme(systemInDarkTheme = true))

        assertFalse(ThemeMode.LIGHT.isDarkTheme(systemInDarkTheme = false))
        assertFalse(ThemeMode.LIGHT.isDarkTheme(systemInDarkTheme = true))

        assertTrue(ThemeMode.DARK.isDarkTheme(systemInDarkTheme = false))
        assertTrue(ThemeMode.DARK.isDarkTheme(systemInDarkTheme = true))
    }
}
