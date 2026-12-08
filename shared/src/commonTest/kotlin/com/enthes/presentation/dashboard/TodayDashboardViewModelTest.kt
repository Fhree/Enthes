package com.enthes.presentation.dashboard

import com.enthes.data.repository.FakeDiseaseActivityRepository
import com.enthes.domain.dashboard.BuildTodayDashboardSummaryUseCase
import com.enthes.domain.dashboard.DailyPulsePoint
import com.enthes.domain.dashboard.PainZoneCount
import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.PainZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

private class FixedTodayClock(private val instant: Instant) : Clock {
    override fun now(): Instant = instant
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodayDashboardViewModelTest {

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
    fun initialStateIsLoadingThenTransitionsToReadyWithSevenNullSlots() = runTest(testDispatcher) {
        val repository = FakeDiseaseActivityRepository()
        val viewModel = TodayDashboardViewModel(
            repository = repository,
            buildTodayDashboardSummaryUseCase = BuildTodayDashboardSummaryUseCase(),
            clock = FixedTodayClock(Instant.parse("2026-12-08T10:00:00Z")),
            timeZone = TimeZone.UTC,
        )

        assertEquals(TodayDashboardUiState.Loading, viewModel.uiState.value)

        val states = mutableListOf<TodayDashboardUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { states.add(it) }
        }

        advanceUntilIdle()

        assertEquals(TodayDashboardUiState.Loading, states.first())
        val ready = assertIs<TodayDashboardUiState.Ready>(viewModel.uiState.value)
        assertEquals(LocalDate(2026, 12, 8), ready.summary.todayDate)
        assertNull(ready.summary.todayActivity)
        assertEquals(7, ready.summary.last7Days.size)
        assertEquals(emptyList(), ready.summary.recentPainZones)
    }

    @Test
    fun reactsAutomaticallyWhenTodayActivityIsCreatedAndEdited() = runTest(testDispatcher) {
        val today = LocalDate(2026, 12, 8)
        val repository = FakeDiseaseActivityRepository()
        val viewModel = createViewModel(repository, Instant.parse("2026-12-08T10:00:00Z"))

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val created = activity(
            id = "today-1",
            date = today,
            pain = 6,
            fatigue = 5,
            flare = true,
            painZones = setOf(PainZone.LUMBAR),
        )
        repository.insertActivity(created)
        advanceUntilIdle()

        val afterCreate = assertIs<TodayDashboardUiState.Ready>(viewModel.uiState.value)
        assertEquals(created, afterCreate.summary.todayActivity)
        assertEquals(
            DailyPulsePoint(today, painLevel = 6, fatigueLevel = 5, hasActiveFlare = true),
            afterCreate.summary.last7Days.last(),
        )
        assertEquals(
            listOf(PainZoneCount(zone = PainZone.LUMBAR, daysCount = 1)),
            afterCreate.summary.recentPainZones,
        )

        val edited = created.copy(
            globalPainLevel = 3,
            fatigueLevel = 2,
            hasActiveFlare = false,
            painZones = setOf(PainZone.CERVICAL, PainZone.HANDS),
        )
        repository.updateActivity(edited)
        advanceUntilIdle()

        val afterEdit = assertIs<TodayDashboardUiState.Ready>(viewModel.uiState.value)
        assertEquals(edited, afterEdit.summary.todayActivity)
        assertEquals(
            DailyPulsePoint(today, painLevel = 3, fatigueLevel = 2, hasActiveFlare = false),
            afterEdit.summary.last7Days.last(),
        )
        assertEquals(
            listOf(
                PainZoneCount(zone = PainZone.CERVICAL, daysCount = 1),
                PainZoneCount(zone = PainZone.HANDS, daysCount = 1),
            ),
            afterEdit.summary.recentPainZones,
        )
    }

    @Test
    fun reactsAutomaticallyWhenTodayActivityIsDeleted() = runTest(testDispatcher) {
        val today = LocalDate(2026, 12, 8)
        val existing = activity(
            id = "today-1",
            date = today,
            pain = 5,
            fatigue = 4,
            flare = true,
            painZones = setOf(PainZone.LUMBAR),
        )
        val repository = FakeDiseaseActivityRepository(initialActivities = listOf(existing))
        val viewModel = createViewModel(repository, Instant.parse("2026-12-08T10:00:00Z"))

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val beforeDelete = assertIs<TodayDashboardUiState.Ready>(viewModel.uiState.value)
        assertEquals(existing, beforeDelete.summary.todayActivity)

        repository.deleteActivity(existing.id)
        advanceUntilIdle()

        val afterDelete = assertIs<TodayDashboardUiState.Ready>(viewModel.uiState.value)
        assertNull(afterDelete.summary.todayActivity)
        assertEquals(
            DailyPulsePoint(today, painLevel = null, fatigueLevel = null, hasActiveFlare = false),
            afterDelete.summary.last7Days.last(),
        )
        assertEquals(emptyList(), afterDelete.summary.recentPainZones)
    }

    @Test
    fun evaluatesLocalTodayAtUtcMidnightBoundaryInEuropeMadrid() = runTest(testDispatcher) {
        // 23:30 UTC on 2026-12-07 is 00:30 CET on 2026-12-08 in Europe/Madrid.
        val lateUtcInstant = Instant.parse("2026-12-07T23:30:00Z")
        val madridTimeZone = TimeZone.of("Europe/Madrid")
        val utcDateEntry = activity(
            id = "utc-date",
            date = LocalDate(2026, 12, 7),
            pain = 5,
            fatigue = 4,
            flare = false,
            painZones = setOf(PainZone.KNEES),
        )
        val repository = FakeDiseaseActivityRepository(initialActivities = listOf(utcDateEntry))
        val viewModel = TodayDashboardViewModel(
            repository = repository,
            buildTodayDashboardSummaryUseCase = BuildTodayDashboardSummaryUseCase(),
            clock = FixedTodayClock(lateUtcInstant),
            timeZone = madridTimeZone,
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val beforeTodayEntry = assertIs<TodayDashboardUiState.Ready>(viewModel.uiState.value)
        assertEquals(LocalDate(2026, 12, 8), beforeTodayEntry.summary.todayDate)
        assertNull(beforeTodayEntry.summary.todayActivity)
        assertEquals(LocalDate(2026, 12, 2), beforeTodayEntry.summary.last7Days.first().date)
        assertEquals(LocalDate(2026, 12, 8), beforeTodayEntry.summary.last7Days.last().date)
        assertEquals(5, beforeTodayEntry.summary.last7Days[5].painLevel)
        assertNull(beforeTodayEntry.summary.last7Days[6].painLevel)

        val localTodayEntry = activity(
            id = "madrid-today",
            date = LocalDate(2026, 12, 8),
            pain = 2,
            fatigue = 2,
            flare = false,
        )
        repository.insertActivity(localTodayEntry)
        advanceUntilIdle()

        val afterTodayEntry = assertIs<TodayDashboardUiState.Ready>(viewModel.uiState.value)
        assertEquals(localTodayEntry, afterTodayEntry.summary.todayActivity)
        assertEquals(2, afterTodayEntry.summary.last7Days.last().painLevel)
    }

    private fun createViewModel(
        repository: FakeDiseaseActivityRepository,
        instant: Instant,
        timeZone: TimeZone = TimeZone.UTC,
    ): TodayDashboardViewModel = TodayDashboardViewModel(
        repository = repository,
        buildTodayDashboardSummaryUseCase = BuildTodayDashboardSummaryUseCase(),
        clock = FixedTodayClock(instant),
        timeZone = timeZone,
    )

    private fun activity(
        id: String,
        date: LocalDate,
        pain: Int,
        fatigue: Int,
        flare: Boolean,
        painZones: Set<PainZone> = emptySet(),
    ): DiseaseActivity = DiseaseActivity(
        id = id,
        entryDate = date,
        morningStiffnessMinutes = 25,
        globalPainLevel = pain,
        fatigueLevel = fatigue,
        hasActiveFlare = flare,
        createdAt = 1710000000000L,
        painZones = painZones,
    )
}
