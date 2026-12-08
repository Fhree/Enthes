package com.enthes.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import app.cash.sqldelight.db.SqlDriver
import com.enthes.data.preferences.createTestPreferencesDataStore
import com.enthes.database.createInMemorySqlDriver
import com.enthes.domain.backup.ExportBackupJsonUseCase
import com.enthes.domain.backup.ImportBackupJsonUseCase
import com.enthes.domain.dashboard.BuildTodayDashboardSummaryUseCase
import com.enthes.domain.model.AppLanguage
import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.ReminderConfig
import com.enthes.domain.model.ThemeMode
import com.enthes.domain.model.UserPreferences
import com.enthes.domain.reminder.DailyReminderScheduler
import com.enthes.domain.reminder.FakeDailyReminderScheduler
import com.enthes.domain.reminder.ShouldShowDailyReminderUseCase
import com.enthes.domain.repository.DiseaseActivityRepository
import com.enthes.domain.repository.UserPreferencesRepository
import com.enthes.presentation.checkin.CheckinWizardViewModel
import com.enthes.presentation.dashboard.DashboardViewModel
import com.enthes.presentation.dashboard.TodayDashboardUiState
import com.enthes.presentation.dashboard.TodayDashboardViewModel
import com.enthes.presentation.locale.AppLocaleController
import com.enthes.presentation.locale.FakeAppLocaleController
import com.enthes.presentation.settings.SettingsEvent
import com.enthes.presentation.settings.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.get
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class KoinModuleTest : KoinTest {

    private lateinit var mainDispatcher: TestDispatcher
    private lateinit var sqlDriver: SqlDriver
    private lateinit var preferencesScope: CoroutineScope
    private lateinit var fakeAppLocaleController: FakeAppLocaleController
    private lateinit var fakeDailyReminderScheduler: FakeDailyReminderScheduler

    @BeforeTest
    fun setUp() {
        mainDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(mainDispatcher)
        sqlDriver = createInMemorySqlDriver()
        preferencesScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(mainDispatcher.scheduler))
        fakeAppLocaleController = FakeAppLocaleController()
        fakeDailyReminderScheduler = FakeDailyReminderScheduler()
        startKoin {
            modules(
                dataModule,
                domainModule,
                presentationModule,
                module {
                    single<SqlDriver> { sqlDriver }
                    single<DataStore<Preferences>> {
                        createTestPreferencesDataStore(preferencesScope)
                    }
                    single<AppLocaleController> { fakeAppLocaleController }
                    single<DailyReminderScheduler> { fakeDailyReminderScheduler }
                },
            )
        }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        preferencesScope.cancel()
        sqlDriver.close()
        Dispatchers.resetMain()
    }

    @Test
    fun testKoinResolvesDiseaseActivityRepositoryWithInMemoryDriver() = runBlocking {
        val repository = get<DiseaseActivityRepository>()
        assertNotNull(repository)

        val activity = DiseaseActivity(
            id = "di-test-1",
            entryDate = LocalDate(2026, 11, 17),
            morningStiffnessMinutes = 20,
            globalPainLevel = 4,
            fatigueLevel = 3,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
        )

        val result = repository.insertActivity(activity)
        assertTrue(result.isSuccess)

        val activities = repository.getAllActivities().first()
        assertEquals(1, activities.size)
        assertEquals(activity, activities[0])
    }

    @Test
    fun testKoinResolvesUserPreferencesRepository() = runBlocking {
        val repository = get<UserPreferencesRepository>()
        assertNotNull(repository)
        assertEquals(UserPreferences(), repository.preferences.first())

        val reminder = ReminderConfig(enabled = true, hour = 9, minute = 15)
        repository.setThemeMode(ThemeMode.DARK)
        repository.setLanguage(AppLanguage.SPANISH)
        repository.setReminder(reminder)

        assertEquals(
            UserPreferences(
                themeMode = ThemeMode.DARK,
                language = AppLanguage.SPANISH,
                reminder = reminder,
            ),
            repository.preferences.first(),
        )
    }

    @Test
    fun testKoinResolvesDashboardViewModel() {
        val viewModel = get<DashboardViewModel>()
        assertNotNull(viewModel)
    }

    @Test
    fun testKoinResolvesAndWiresTodayDashboardViewModel() = runTest(mainDispatcher) {
        val useCase = get<BuildTodayDashboardSummaryUseCase>()
        val repository = get<DiseaseActivityRepository>()
        val clock = get<Clock>()

        val today = clock.todayIn(TimeZone.currentSystemDefault())
        val todayActivity = DiseaseActivity(
            id = "today-di-1",
            entryDate = today,
            morningStiffnessMinutes = 15,
            globalPainLevel = 3,
            fatigueLevel = 2,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
        )
        assertTrue(repository.insertActivity(todayActivity).isSuccess)

        val viewModel = get<TodayDashboardViewModel>()
        assertNotNull(useCase)
        assertNotNull(viewModel)

        val ready = viewModel.uiState
            .filterIsInstance<TodayDashboardUiState.Ready>()
            .first()

        assertEquals(today, ready.summary.todayDate)
        assertEquals(todayActivity, ready.summary.todayActivity)
        assertEquals(7, ready.summary.last7Days.size)

        viewModel.refreshToday()
        advanceUntilIdle()
        val refreshed = viewModel.uiState
            .filterIsInstance<TodayDashboardUiState.Ready>()
            .first()
        assertEquals(today, refreshed.summary.todayDate)
        assertEquals(todayActivity, refreshed.summary.todayActivity)
    }

    @Test
    fun testKoinResolvesClockAndCheckinWizardViewModel() {
        val clock = get<Clock>()
        assertNotNull(clock)

        val createViewModel = get<CheckinWizardViewModel>()
        assertNotNull(createViewModel)
        assertFalse(createViewModel.uiState.value.isEditMode)

        val editViewModel = get<CheckinWizardViewModel> { parametersOf("di-test-1") }
        assertNotNull(editViewModel)
        assertTrue(editViewModel.uiState.value.isEditMode)
    }

    @Test
    fun testKoinResolvesSettingsViewModelAndBackupUseCases() {
        val exportUseCase = get<ExportBackupJsonUseCase>()
        val importUseCase = get<ImportBackupJsonUseCase>()
        val localeController = get<AppLocaleController>()
        val viewModel = get<SettingsViewModel>()

        assertNotNull(exportUseCase)
        assertNotNull(importUseCase)
        assertSame(fakeAppLocaleController, localeController)
        assertNotNull(viewModel)
    }

    @Test
    fun testKoinWiresAppLocaleControllerIntoSettingsViewModel() = runTest(mainDispatcher) {
        val repository = get<UserPreferencesRepository>()
        val viewModel = get<SettingsViewModel>()

        viewModel.onEvent(SettingsEvent.OnSelectLanguage(AppLanguage.SPANISH))
        advanceUntilIdle()

        assertEquals(AppLanguage.SPANISH, repository.preferences.first().language)
        assertEquals(listOf(AppLanguage.SPANISH), fakeAppLocaleController.appliedLanguages)
    }

    @Test
    fun testKoinResolvesReminderUseCaseAndScheduler() {
        val useCase = get<ShouldShowDailyReminderUseCase>()
        val scheduler = get<DailyReminderScheduler>()

        assertNotNull(useCase)
        assertSame(fakeDailyReminderScheduler, scheduler)
    }

    @Test
    fun testKoinWiresDailyReminderSchedulerIntoSettingsViewModel() = runTest(mainDispatcher) {
        val repository = get<UserPreferencesRepository>()
        val viewModel = get<SettingsViewModel>()

        viewModel.onEvent(SettingsEvent.OnToggleReminder(enabled = true))
        advanceUntilIdle()
        viewModel.onEvent(SettingsEvent.OnUpdateReminderTime(hour = 19, minute = 30))
        advanceUntilIdle()

        assertEquals(
            ReminderConfig(enabled = true, hour = 19, minute = 30),
            repository.preferences.first().reminder,
        )
        assertEquals(
            listOf<FakeDailyReminderScheduler.Call>(
                FakeDailyReminderScheduler.Call.ScheduleDaily(hour = 20, minute = 0),
                FakeDailyReminderScheduler.Call.ScheduleDaily(hour = 19, minute = 30),
            ),
            fakeDailyReminderScheduler.calls,
        )
    }
}
