package com.enthes.presentation.settings

import com.enthes.data.repository.FakeDiseaseActivityRepository
import com.enthes.data.repository.FakeUserPreferencesRepository
import com.enthes.domain.backup.BackupError
import com.enthes.domain.backup.ExportBackupJsonUseCase
import com.enthes.domain.backup.ImportBackupJsonUseCase
import com.enthes.domain.backup.ImportBackupSummary
import com.enthes.domain.model.AppLanguage
import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.PainZone
import com.enthes.domain.model.ReminderConfig
import com.enthes.domain.model.ThemeMode
import com.enthes.domain.model.UserPreferences
import com.enthes.domain.reminder.FakeDailyReminderScheduler
import com.enthes.presentation.backup.BackupFileReadResult
import com.enthes.presentation.backup.BackupFileWriteResult
import com.enthes.presentation.locale.FakeAppLocaleController
import com.enthes.presentation.locale.toLanguageTagOrNull
import com.enthes.presentation.settings.components.formatReminderTime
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private class FixedSettingsClock(private val instant: Instant) : Clock {
    override fun now(): Instant = instant
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedClock = FixedSettingsClock(Instant.parse("2026-12-07T09:00:00Z"))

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
        val viewModel = createViewModel()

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
        val viewModel = createViewModel(
            preferencesRepository = FakeUserPreferencesRepository(initialPreferences = persisted),
        )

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
        val viewModel = createViewModel(preferencesRepository = repository)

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
    fun onSelectLanguagePersistsPreferenceAndInvokesLocaleControllerForAllLanguages() = runTest(testDispatcher) {
        val initial = UserPreferences(
            themeMode = ThemeMode.DARK,
            language = AppLanguage.SYSTEM,
            reminder = ReminderConfig(enabled = true, hour = 21, minute = 15),
        )
        val repository = FakeUserPreferencesRepository(initialPreferences = initial)
        val localeController = FakeAppLocaleController()
        val viewModel = createViewModel(
            preferencesRepository = repository,
            appLocaleController = localeController,
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.onEvent(SettingsEvent.OnSelectLanguage(AppLanguage.ENGLISH))
        advanceUntilIdle()

        assertEquals(initial.copy(language = AppLanguage.ENGLISH), viewModel.uiState.value.preferences)
        assertEquals(AppLanguage.ENGLISH, repository.preferences.first().language)
        assertEquals(listOf(AppLanguage.ENGLISH), localeController.appliedLanguages)

        viewModel.onEvent(SettingsEvent.OnSelectLanguage(AppLanguage.SPANISH))
        advanceUntilIdle()

        assertEquals(initial.copy(language = AppLanguage.SPANISH), viewModel.uiState.value.preferences)
        assertEquals(AppLanguage.SPANISH, repository.preferences.first().language)
        assertEquals(
            listOf(AppLanguage.ENGLISH, AppLanguage.SPANISH),
            localeController.appliedLanguages,
        )

        viewModel.onEvent(SettingsEvent.OnSelectLanguage(AppLanguage.SYSTEM))
        advanceUntilIdle()

        assertEquals(initial.copy(language = AppLanguage.SYSTEM), viewModel.uiState.value.preferences)
        assertEquals(AppLanguage.SYSTEM, repository.preferences.first().language)
        assertEquals(
            listOf(AppLanguage.ENGLISH, AppLanguage.SPANISH, AppLanguage.SYSTEM),
            localeController.appliedLanguages,
        )
    }

    @Test
    fun appLanguageMapsToExpectedLanguageTags() {
        assertNull(AppLanguage.SYSTEM.toLanguageTagOrNull())
        assertEquals("en", AppLanguage.ENGLISH.toLanguageTagOrNull())
        assertEquals("es", AppLanguage.SPANISH.toLanguageTagOrNull())
    }

    @Test
    fun exportFlowEmitsLaunchExportEffectAndShowsSuccessFeedback() = runTest(testDispatcher) {
        val activity = DiseaseActivity(
            id = "a-1",
            entryDate = LocalDate(2026, 12, 1),
            morningStiffnessMinutes = 30,
            globalPainLevel = 4,
            fatigueLevel = 3,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
            painZones = setOf(PainZone.LUMBAR),
        )
        val activityRepo = FakeDiseaseActivityRepository(initialActivities = listOf(activity))
        val viewModel = createViewModel(activityRepository = activityRepo)

        val effects = mutableListOf<SettingsEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }
        advanceUntilIdle()

        viewModel.onEvent(SettingsEvent.OnExportBackupClick)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBackupInProgress)
        assertEquals(1, effects.size)
        val launchExport = assertIs<SettingsEffect.LaunchExport>(effects.first())
        assertEquals("enthes-backup-2026-12-07.json", launchExport.suggestedFileName)
        assertTrue(launchExport.jsonContent.contains("\"schemaVersion\": 1"))
        assertTrue(launchExport.jsonContent.contains("\"2026-12-01\""))

        viewModel.onEvent(SettingsEvent.OnExportWriteResult(BackupFileWriteResult.Success))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBackupInProgress)
        assertEquals(BackupFeedback.ExportSuccess, viewModel.uiState.value.backupFeedback)

        viewModel.onEvent(SettingsEvent.OnDismissBackupFeedback)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.backupFeedback)
    }

    @Test
    fun exportCancelAndFailureResetProgressAndMapFeedback() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect {}
        }
        advanceUntilIdle()

        viewModel.onEvent(SettingsEvent.OnExportBackupClick)
        advanceUntilIdle()
        viewModel.onEvent(SettingsEvent.OnExportWriteResult(BackupFileWriteResult.Cancelled))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBackupInProgress)
        assertNull(viewModel.uiState.value.backupFeedback)

        viewModel.onEvent(SettingsEvent.OnExportBackupClick)
        advanceUntilIdle()
        viewModel.onEvent(SettingsEvent.OnExportWriteResult(BackupFileWriteResult.Failure))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBackupInProgress)
        assertEquals(
            BackupFeedback.Error(BackupError.IoFailure),
            viewModel.uiState.value.backupFeedback,
        )
    }

    @Test
    fun importFlowLaunchesPickerImportsRecordsAndReportsSummary() = runTest(testDispatcher) {
        val existingActivity = DiseaseActivity(
            id = "existing-1",
            entryDate = LocalDate(2026, 12, 1),
            morningStiffnessMinutes = 20,
            globalPainLevel = 3,
            fatigueLevel = 2,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
        )
        val newActivity = DiseaseActivity(
            id = "new-2",
            entryDate = LocalDate(2026, 12, 2),
            morningStiffnessMinutes = 60,
            globalPainLevel = 7,
            fatigueLevel = 6,
            hasActiveFlare = true,
            createdAt = 1710086400000L,
            painZones = setOf(PainZone.KNEES),
        )
        val exportedJson = ExportBackupJsonUseCase(
            repository = FakeDiseaseActivityRepository(listOf(existingActivity, newActivity)),
            clock = fixedClock,
        ).invoke().getOrThrow()

        val targetRepo = FakeDiseaseActivityRepository(listOf(existingActivity))
        val viewModel = createViewModel(activityRepository = targetRepo)
        val effects = mutableListOf<SettingsEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }
        advanceUntilIdle()

        viewModel.onEvent(SettingsEvent.OnImportBackupClick)
        advanceUntilIdle()

        assertEquals(listOf<SettingsEffect>(SettingsEffect.LaunchImport), effects)
        assertTrue(viewModel.uiState.value.isBackupInProgress)

        viewModel.onEvent(SettingsEvent.OnImportReadResult(BackupFileReadResult.Success(exportedJson)))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBackupInProgress)
        assertEquals(
            BackupFeedback.ImportSuccess(
                ImportBackupSummary(importedCount = 1, skippedDuplicatesCount = 1),
            ),
            viewModel.uiState.value.backupFeedback,
        )
        assertEquals(2, targetRepo.getAllActivities().first().size)
    }

    @Test
    fun importMapsErrorsAndCancellationCorrectly() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect {}
        }
        advanceUntilIdle()

        viewModel.onEvent(SettingsEvent.OnImportBackupClick)
        advanceUntilIdle()
        viewModel.onEvent(SettingsEvent.OnImportReadResult(BackupFileReadResult.Cancelled))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBackupInProgress)
        assertNull(viewModel.uiState.value.backupFeedback)

        viewModel.onEvent(SettingsEvent.OnImportReadResult(BackupFileReadResult.Failure))
        advanceUntilIdle()
        assertEquals(
            BackupFeedback.Error(BackupError.IoFailure),
            viewModel.uiState.value.backupFeedback,
        )

        viewModel.onEvent(SettingsEvent.OnImportReadResult(BackupFileReadResult.Success("not-json")))
        advanceUntilIdle()
        assertEquals(
            BackupFeedback.Error(BackupError.InvalidFormat),
            viewModel.uiState.value.backupFeedback,
        )

        val unsupportedVersionJson = """{"schemaVersion": 9, "exportedAtEpochMillis": 1, "activities": []}"""
        viewModel.onEvent(
            SettingsEvent.OnImportReadResult(BackupFileReadResult.Success(unsupportedVersionJson)),
        )
        advanceUntilIdle()
        assertEquals(
            BackupFeedback.Error(BackupError.UnsupportedSchemaVersion(version = 9)),
            viewModel.uiState.value.backupFeedback,
        )
    }

    @Test
    fun onToggleReminderPersistsPreferenceAndInvokesScheduler() = runTest(testDispatcher) {
        val initial = UserPreferences(
            themeMode = ThemeMode.DARK,
            language = AppLanguage.SPANISH,
            reminder = ReminderConfig(enabled = false, hour = 8, minute = 30),
        )
        val repository = FakeUserPreferencesRepository(initialPreferences = initial)
        val scheduler = FakeDailyReminderScheduler()
        val viewModel = createViewModel(
            preferencesRepository = repository,
            dailyReminderScheduler = scheduler,
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.onEvent(SettingsEvent.OnToggleReminder(enabled = true))
        advanceUntilIdle()

        val expectedEnabled = ReminderConfig(enabled = true, hour = 8, minute = 30)
        assertEquals(initial.copy(reminder = expectedEnabled), viewModel.uiState.value.preferences)
        assertEquals(expectedEnabled, repository.preferences.first().reminder)
        assertEquals(
            listOf<FakeDailyReminderScheduler.Call>(
                FakeDailyReminderScheduler.Call.ScheduleDaily(hour = 8, minute = 30),
            ),
            scheduler.calls,
        )

        viewModel.onEvent(SettingsEvent.OnToggleReminder(enabled = false))
        advanceUntilIdle()

        val expectedDisabled = ReminderConfig(enabled = false, hour = 8, minute = 30)
        assertEquals(initial.copy(reminder = expectedDisabled), viewModel.uiState.value.preferences)
        assertEquals(expectedDisabled, repository.preferences.first().reminder)
        assertEquals(
            listOf(
                FakeDailyReminderScheduler.Call.ScheduleDaily(hour = 8, minute = 30),
                FakeDailyReminderScheduler.Call.Cancel,
            ),
            scheduler.calls,
        )
    }

    @Test
    fun onUpdateReminderTimePersistsTimeAndReschedulesOnlyWhenEnabled() = runTest(testDispatcher) {
        val repository = FakeUserPreferencesRepository(
            initialPreferences = UserPreferences(
                reminder = ReminderConfig(enabled = false, hour = 20, minute = 0),
            ),
        )
        val scheduler = FakeDailyReminderScheduler()
        val viewModel = createViewModel(
            preferencesRepository = repository,
            dailyReminderScheduler = scheduler,
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.onEvent(SettingsEvent.OnUpdateReminderTime(hour = 9, minute = 45))
        advanceUntilIdle()

        assertEquals(
            ReminderConfig(enabled = false, hour = 9, minute = 45),
            repository.preferences.first().reminder,
        )
        assertTrue(scheduler.calls.isEmpty())

        viewModel.onEvent(SettingsEvent.OnToggleReminder(enabled = true))
        advanceUntilIdle()
        viewModel.onEvent(SettingsEvent.OnUpdateReminderTime(hour = 21, minute = 15))
        advanceUntilIdle()

        assertEquals(
            ReminderConfig(enabled = true, hour = 21, minute = 15),
            viewModel.uiState.value.preferences.reminder,
        )
        assertEquals(
            ReminderConfig(enabled = true, hour = 21, minute = 15),
            repository.preferences.first().reminder,
        )
        assertEquals(
            listOf<FakeDailyReminderScheduler.Call>(
                FakeDailyReminderScheduler.Call.ScheduleDaily(hour = 9, minute = 45),
                FakeDailyReminderScheduler.Call.ScheduleDaily(hour = 21, minute = 15),
            ),
            scheduler.calls,
        )
    }

    @Test
    fun onReminderPermissionDeniedRevertsToggleCancelsSchedulerAndShowsFeedback() = runTest(testDispatcher) {
        val repository = FakeUserPreferencesRepository(
            initialPreferences = UserPreferences(
                reminder = ReminderConfig(enabled = true, hour = 20, minute = 0),
            ),
        )
        val scheduler = FakeDailyReminderScheduler()
        val viewModel = createViewModel(
            preferencesRepository = repository,
            dailyReminderScheduler = scheduler,
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.onEvent(SettingsEvent.OnReminderPermissionDenied)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.preferences.reminder.enabled)
        assertFalse(repository.preferences.first().reminder.enabled)
        assertTrue(viewModel.uiState.value.showNotificationPermissionDenied)
        assertEquals(
            listOf<FakeDailyReminderScheduler.Call>(FakeDailyReminderScheduler.Call.Cancel),
            scheduler.calls,
        )

        viewModel.onEvent(SettingsEvent.OnDismissReminderPermissionFeedback)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showNotificationPermissionDenied)
    }

    @Test
    fun formatReminderTimePadsSingleDigitHoursAndMinutes() {
        assertEquals("00:00", formatReminderTime(hour = 0, minute = 0))
        assertEquals("08:05", formatReminderTime(hour = 8, minute = 5))
        assertEquals("20:00", formatReminderTime(hour = 20, minute = 0))
        assertEquals("23:59", formatReminderTime(hour = 23, minute = 59))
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

    private fun createViewModel(
        preferencesRepository: FakeUserPreferencesRepository = FakeUserPreferencesRepository(),
        activityRepository: FakeDiseaseActivityRepository = FakeDiseaseActivityRepository(),
        appLocaleController: FakeAppLocaleController = FakeAppLocaleController(),
        dailyReminderScheduler: FakeDailyReminderScheduler = FakeDailyReminderScheduler(),
    ): SettingsViewModel = SettingsViewModel(
        repository = preferencesRepository,
        appLocaleController = appLocaleController,
        dailyReminderScheduler = dailyReminderScheduler,
        exportBackupJsonUseCase = ExportBackupJsonUseCase(
            repository = activityRepository,
            clock = fixedClock,
        ),
        importBackupJsonUseCase = ImportBackupJsonUseCase(
            repository = activityRepository,
        ),
        timeZone = TimeZone.UTC,
    )
}
