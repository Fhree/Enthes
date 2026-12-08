package com.enthes.presentation.checkin

import com.enthes.data.repository.FakeDiseaseActivityRepository
import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.PainZone
import com.enthes.domain.repository.DiseaseActivityRepository
import com.enthes.presentation.checkin.components.PastOrPresentSelectableDates
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private class FixedClock(private val instant: Instant) : Clock {
    override fun now(): Instant = instant
}

private class MutableClock(var currentInstant: Instant) : Clock {
    override fun now(): Instant = currentInstant
}

private class SuspendingSaveRepository(
    private val delegate: FakeDiseaseActivityRepository = FakeDiseaseActivityRepository(),
) : DiseaseActivityRepository by delegate {
    val saveGate = CompletableDeferred<Unit>()
    var insertCallCount: Int = 0
        private set
    var updateCallCount: Int = 0
        private set

    override suspend fun insertActivity(activity: DiseaseActivity): Result<Unit> {
        insertCallCount++
        saveGate.await()
        return delegate.insertActivity(activity)
    }

    override suspend fun updateActivity(activity: DiseaseActivity): Result<Unit> {
        updateCallCount++
        saveGate.await()
        return delegate.updateActivity(activity)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CheckinWizardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedInstant = Instant.parse("2026-11-25T09:00:00Z")
    private val fixedDate = LocalDate(2026, 11, 25)
    private val fixedClock = FixedClock(fixedInstant)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun createModeAutoAdvancesThroughAllFiveStepsAndRecordsValues() = runTest(testDispatcher) {
        val repository = FakeDiseaseActivityRepository()
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            timeZoneProvider = { TimeZone.UTC },
            idGenerator = { "generated-id-1" },
        )

        assertEquals(CheckinWizardStep.PAIN, viewModel.uiState.value.currentStep)
        assertEquals(fixedDate, viewModel.uiState.value.entryDate)
        assertFalse(viewModel.uiState.value.isEditMode)
        assertFalse(viewModel.uiState.value.hasActiveFlare)
        assertEquals(emptySet(), viewModel.uiState.value.painZones)

        viewModel.onEvent(CheckinWizardEvent.OnSelectPain(7))
        assertEquals(7, viewModel.uiState.value.globalPainLevel)
        assertEquals(CheckinWizardStep.FATIGUE, viewModel.uiState.value.currentStep)

        viewModel.onEvent(CheckinWizardEvent.OnSelectFatigue(5))
        assertEquals(5, viewModel.uiState.value.fatigueLevel)
        assertEquals(CheckinWizardStep.STIFFNESS, viewModel.uiState.value.currentStep)

        viewModel.onEvent(CheckinWizardEvent.OnSelectStiffness(45))
        assertEquals(45, viewModel.uiState.value.morningStiffnessMinutes)
        assertEquals(CheckinWizardStep.FLARE_AND_ZONES, viewModel.uiState.value.currentStep)

        viewModel.onEvent(CheckinWizardEvent.OnSetActiveFlare(true))
        viewModel.onEvent(CheckinWizardEvent.OnTogglePainZone(PainZone.LUMBAR))
        viewModel.onEvent(CheckinWizardEvent.OnTogglePainZone(PainZone.KNEES))
        viewModel.onEvent(CheckinWizardEvent.OnTogglePainZone(PainZone.KNEES))
        viewModel.onEvent(CheckinWizardEvent.OnTogglePainZone(PainZone.FEET_HEELS))
        assertTrue(viewModel.uiState.value.hasActiveFlare)
        assertEquals(setOf(PainZone.LUMBAR, PainZone.FEET_HEELS), viewModel.uiState.value.painZones)

        viewModel.onEvent(CheckinWizardEvent.OnProceedToSummary)
        assertEquals(CheckinWizardStep.SUMMARY, viewModel.uiState.value.currentStep)
        assertTrue(viewModel.uiState.value.canSave)
    }

    @Test
    fun createModeBackNavigationStepsBackwardsAndEmitsNavigateBackOnFirstStep() = runTest(testDispatcher) {
        val repository = FakeDiseaseActivityRepository()
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            timeZoneProvider = { TimeZone.UTC },
        )
        val effects = mutableListOf<CheckinWizardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }

        viewModel.onEvent(CheckinWizardEvent.OnSelectPain(3))
        viewModel.onEvent(CheckinWizardEvent.OnSelectFatigue(4))
        viewModel.onEvent(CheckinWizardEvent.OnSelectStiffness(15))
        viewModel.onEvent(CheckinWizardEvent.OnProceedToSummary)
        assertEquals(CheckinWizardStep.SUMMARY, viewModel.uiState.value.currentStep)

        viewModel.onEvent(CheckinWizardEvent.OnBack)
        assertEquals(CheckinWizardStep.FLARE_AND_ZONES, viewModel.uiState.value.currentStep)

        viewModel.onEvent(CheckinWizardEvent.OnBack)
        assertEquals(CheckinWizardStep.STIFFNESS, viewModel.uiState.value.currentStep)

        viewModel.onEvent(CheckinWizardEvent.OnBack)
        assertEquals(CheckinWizardStep.FATIGUE, viewModel.uiState.value.currentStep)

        viewModel.onEvent(CheckinWizardEvent.OnBack)
        assertEquals(CheckinWizardStep.PAIN, viewModel.uiState.value.currentStep)
        assertTrue(effects.isEmpty())

        viewModel.onEvent(CheckinWizardEvent.OnBack)
        advanceUntilIdle()
        assertEquals(listOf<CheckinWizardEffect>(CheckinWizardEffect.NavigateBack), effects)
    }

    @Test
    fun jumpingFromSummaryReturnsToSummaryOnSelectionOrBack() = runTest(testDispatcher) {
        val repository = FakeDiseaseActivityRepository()
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            timeZoneProvider = { TimeZone.UTC },
        )

        viewModel.onEvent(CheckinWizardEvent.OnSelectPain(3))
        viewModel.onEvent(CheckinWizardEvent.OnSelectFatigue(4))
        viewModel.onEvent(CheckinWizardEvent.OnSelectStiffness(15))
        viewModel.onEvent(CheckinWizardEvent.OnProceedToSummary)

        viewModel.onEvent(CheckinWizardEvent.OnJumpToStep(CheckinWizardStep.PAIN))
        assertEquals(CheckinWizardStep.PAIN, viewModel.uiState.value.currentStep)
        viewModel.onEvent(CheckinWizardEvent.OnSelectPain(8))
        assertEquals(8, viewModel.uiState.value.globalPainLevel)
        assertEquals(CheckinWizardStep.SUMMARY, viewModel.uiState.value.currentStep)

        viewModel.onEvent(CheckinWizardEvent.OnJumpToStep(CheckinWizardStep.STIFFNESS))
        assertEquals(CheckinWizardStep.STIFFNESS, viewModel.uiState.value.currentStep)
        viewModel.onEvent(CheckinWizardEvent.OnBack)
        assertEquals(15, viewModel.uiState.value.morningStiffnessMinutes)
        assertEquals(CheckinWizardStep.SUMMARY, viewModel.uiState.value.currentStep)
    }

    @Test
    fun createModeSavePersistsActivityWithClockAndUuidAndEmitsNavigateBack() = runTest(testDispatcher) {
        val repository = FakeDiseaseActivityRepository()
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            timeZoneProvider = { TimeZone.UTC },
            idGenerator = { "uuid-42" },
        )
        val effects = mutableListOf<CheckinWizardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }

        viewModel.onEvent(CheckinWizardEvent.OnSelectPain(6))
        viewModel.onEvent(CheckinWizardEvent.OnSelectFatigue(7))
        viewModel.onEvent(CheckinWizardEvent.OnSelectStiffness(90))
        viewModel.onEvent(CheckinWizardEvent.OnSetActiveFlare(true))
        viewModel.onEvent(CheckinWizardEvent.OnTogglePainZone(PainZone.CERVICAL))
        viewModel.onEvent(CheckinWizardEvent.OnProceedToSummary)
        viewModel.onEvent(CheckinWizardEvent.OnSave)
        advanceUntilIdle()

        val savedActivities = repository.getAllActivities().first()
        assertEquals(
            listOf(
                DiseaseActivity(
                    id = "uuid-42",
                    entryDate = fixedDate,
                    morningStiffnessMinutes = 90,
                    globalPainLevel = 6,
                    fatigueLevel = 7,
                    hasActiveFlare = true,
                    createdAt = fixedInstant.toEpochMilliseconds(),
                    painZones = setOf(PainZone.CERVICAL),
                ),
            ),
            savedActivities,
        )
        assertEquals(listOf<CheckinWizardEffect>(CheckinWizardEffect.NavigateBack), effects)
    }

    @Test
    fun duplicateDateOnSaveRetainsFormStateAndAllowsRetryWithNewDate() = runTest(testDispatcher) {
        val existing = DiseaseActivity(
            id = "existing-1",
            entryDate = fixedDate,
            morningStiffnessMinutes = 15,
            globalPainLevel = 2,
            fatigueLevel = 3,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
        )
        val repository = FakeDiseaseActivityRepository(listOf(existing))
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            timeZoneProvider = { TimeZone.UTC },
            idGenerator = { "new-2" },
        )
        val effects = mutableListOf<CheckinWizardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }

        viewModel.onEvent(CheckinWizardEvent.OnSelectPain(9))
        viewModel.onEvent(CheckinWizardEvent.OnSelectFatigue(8))
        viewModel.onEvent(CheckinWizardEvent.OnSelectStiffness(150))
        viewModel.onEvent(CheckinWizardEvent.OnTogglePainZone(PainZone.HANDS))
        viewModel.onEvent(CheckinWizardEvent.OnProceedToSummary)
        viewModel.onEvent(CheckinWizardEvent.OnSave)
        advanceUntilIdle()

        val errorState = viewModel.uiState.value
        assertEquals(CheckinWizardError.DuplicateDate(fixedDate), errorState.error)
        assertFalse(errorState.isSaving)
        assertEquals(9, errorState.globalPainLevel)
        assertEquals(8, errorState.fatigueLevel)
        assertEquals(150, errorState.morningStiffnessMinutes)
        assertEquals(setOf(PainZone.HANDS), errorState.painZones)
        assertTrue(effects.isEmpty())

        val yesterday = LocalDate(2026, 11, 24)
        viewModel.onEvent(CheckinWizardEvent.OnSelectDate(yesterday))
        assertNull(viewModel.uiState.value.error)

        viewModel.onEvent(CheckinWizardEvent.OnSave)
        advanceUntilIdle()

        assertEquals(2, repository.getAllActivities().first().size)
        assertEquals(yesterday, repository.getActivityById("new-2")?.entryDate)
        assertEquals(listOf<CheckinWizardEffect>(CheckinWizardEffect.NavigateBack), effects)
    }

    @Test
    fun editModeLoadsExistingRecordLandsOnSummaryAndPreservesIdAndCreatedAt() = runTest(testDispatcher) {
        val original = DiseaseActivity(
            id = "edit-1",
            entryDate = LocalDate(2026, 11, 20),
            morningStiffnessMinutes = 45,
            globalPainLevel = 5,
            fatigueLevel = 6,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
            painZones = setOf(PainZone.LUMBAR),
        )
        val repository = FakeDiseaseActivityRepository(listOf(original))
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            activityId = original.id,
            timeZoneProvider = { TimeZone.UTC },
        )
        val effects = mutableListOf<CheckinWizardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }

        advanceUntilIdle()

        val loadedState = viewModel.uiState.value
        assertTrue(loadedState.isEditMode)
        assertFalse(loadedState.isLoading)
        assertEquals(CheckinWizardStep.SUMMARY, loadedState.currentStep)
        assertEquals(original.entryDate, loadedState.entryDate)
        assertEquals(original.globalPainLevel, loadedState.globalPainLevel)
        assertEquals(original.fatigueLevel, loadedState.fatigueLevel)
        assertEquals(original.morningStiffnessMinutes, loadedState.morningStiffnessMinutes)
        assertEquals(original.hasActiveFlare, loadedState.hasActiveFlare)
        assertEquals(original.painZones, loadedState.painZones)

        viewModel.onEvent(CheckinWizardEvent.OnJumpToStep(CheckinWizardStep.FATIGUE))
        viewModel.onEvent(CheckinWizardEvent.OnSelectFatigue(2))
        assertEquals(CheckinWizardStep.SUMMARY, viewModel.uiState.value.currentStep)

        viewModel.onEvent(CheckinWizardEvent.OnSave)
        advanceUntilIdle()

        val updated = repository.getActivityById(original.id)
        assertEquals(original.copy(fatigueLevel = 2), updated)
        assertEquals(listOf<CheckinWizardEffect>(CheckinWizardEffect.NavigateBack), effects)
    }

    @Test
    fun editModeBackOnSummaryEmitsNavigateBack() = runTest(testDispatcher) {
        val original = DiseaseActivity(
            id = "edit-2",
            entryDate = LocalDate(2026, 11, 20),
            morningStiffnessMinutes = 15,
            globalPainLevel = 2,
            fatigueLevel = 2,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
        )
        val repository = FakeDiseaseActivityRepository(listOf(original))
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            activityId = original.id,
            timeZoneProvider = { TimeZone.UTC },
        )
        val effects = mutableListOf<CheckinWizardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }

        advanceUntilIdle()
        viewModel.onEvent(CheckinWizardEvent.OnBack)
        advanceUntilIdle()

        assertEquals(listOf<CheckinWizardEffect>(CheckinWizardEffect.NavigateBack), effects)
    }

    @Test
    fun editModeBackFromJumpedStepReturnsToSummaryBeforeExiting() = runTest(testDispatcher) {
        val original = DiseaseActivity(
            id = "edit-3",
            entryDate = LocalDate(2026, 11, 20),
            morningStiffnessMinutes = 45,
            globalPainLevel = 5,
            fatigueLevel = 6,
            hasActiveFlare = true,
            createdAt = 1710000000000L,
            painZones = setOf(PainZone.LUMBAR),
        )
        val repository = FakeDiseaseActivityRepository(listOf(original))
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            activityId = original.id,
            timeZoneProvider = { TimeZone.UTC },
        )
        val effects = mutableListOf<CheckinWizardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }

        advanceUntilIdle()

        viewModel.onEvent(CheckinWizardEvent.OnJumpToStep(CheckinWizardStep.PAIN))
        assertEquals(CheckinWizardStep.PAIN, viewModel.uiState.value.currentStep)
        viewModel.onEvent(CheckinWizardEvent.OnBack)
        assertEquals(CheckinWizardStep.SUMMARY, viewModel.uiState.value.currentStep)
        assertEquals(5, viewModel.uiState.value.globalPainLevel)
        assertTrue(effects.isEmpty())

        viewModel.onEvent(CheckinWizardEvent.OnJumpToStep(CheckinWizardStep.FLARE_AND_ZONES))
        assertEquals(CheckinWizardStep.FLARE_AND_ZONES, viewModel.uiState.value.currentStep)
        viewModel.onEvent(CheckinWizardEvent.OnBack)
        assertEquals(CheckinWizardStep.SUMMARY, viewModel.uiState.value.currentStep)
        assertTrue(effects.isEmpty())

        viewModel.onEvent(CheckinWizardEvent.OnBack)
        advanceUntilIdle()
        assertEquals(listOf<CheckinWizardEffect>(CheckinWizardEffect.NavigateBack), effects)
    }

    @Test
    fun editModeSurfacesLoadFailedWhenRecordDoesNotExist() = runTest(testDispatcher) {
        val repository = FakeDiseaseActivityRepository()
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            activityId = "missing-id",
            timeZoneProvider = { TimeZone.UTC },
        )

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(CheckinWizardError.LoadFailed, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun unexpectedSaveFailureSurfacesTypedErrorAndOnDismissClearsIt() = runTest(testDispatcher) {
        val repository = FakeDiseaseActivityRepository().apply {
            shouldFailOnInsert = true
            failureException = IllegalStateException("Disk full")
        }
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            timeZoneProvider = { TimeZone.UTC },
        )
        val effects = mutableListOf<CheckinWizardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }

        viewModel.onEvent(CheckinWizardEvent.OnSelectPain(4))
        viewModel.onEvent(CheckinWizardEvent.OnSelectFatigue(4))
        viewModel.onEvent(CheckinWizardEvent.OnSelectStiffness(0))
        viewModel.onEvent(CheckinWizardEvent.OnProceedToSummary)
        viewModel.onEvent(CheckinWizardEvent.OnSave)
        advanceUntilIdle()

        assertEquals(CheckinWizardError.SaveFailed, viewModel.uiState.value.error)
        assertTrue(effects.isEmpty())

        viewModel.onEvent(CheckinWizardEvent.OnDismissError)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun onSelectDateRejectsFutureDateAndRefreshesTodayFromClock() = runTest(testDispatcher) {
        val mutableClock = MutableClock(Instant.parse("2026-11-25T23:55:00Z"))
        val repository = FakeDiseaseActivityRepository()
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = mutableClock,
            timeZoneProvider = { TimeZone.UTC },
        )

        val tomorrow = LocalDate(2026, 11, 26)
        viewModel.onEvent(CheckinWizardEvent.OnSelectDate(tomorrow))

        assertEquals(LocalDate(2026, 11, 25), viewModel.uiState.value.entryDate)
        assertEquals(LocalDate(2026, 11, 25), viewModel.uiState.value.today)
        assertEquals(CheckinWizardError.FutureDate, viewModel.uiState.value.error)

        // After midnight, the same date becomes today and is allowed.
        mutableClock.currentInstant = Instant.parse("2026-11-26T00:05:00Z")
        viewModel.onEvent(CheckinWizardEvent.OnSelectDate(tomorrow))

        assertEquals(tomorrow, viewModel.uiState.value.entryDate)
        assertEquals(tomorrow, viewModel.uiState.value.today)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun onSaveDefensivelyRejectsFutureDateReEvaluatedFromClock() = runTest(testDispatcher) {
        val mutableClock = MutableClock(Instant.parse("2026-11-26T09:00:00Z"))
        val repository = FakeDiseaseActivityRepository()
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = mutableClock,
            timeZoneProvider = { TimeZone.UTC },
            idGenerator = { "future-guard-id" },
        )
        val effects = mutableListOf<CheckinWizardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }

        viewModel.onEvent(CheckinWizardEvent.OnSelectPain(5))
        viewModel.onEvent(CheckinWizardEvent.OnSelectFatigue(5))
        viewModel.onEvent(CheckinWizardEvent.OnSelectStiffness(15))
        viewModel.onEvent(CheckinWizardEvent.OnProceedToSummary)

        // Simulate system clock moving backward before save.
        mutableClock.currentInstant = Instant.parse("2026-11-25T22:00:00Z")
        viewModel.onEvent(CheckinWizardEvent.OnSave)
        advanceUntilIdle()

        assertEquals(LocalDate(2026, 11, 25), viewModel.uiState.value.today)
        assertEquals(CheckinWizardError.FutureDate, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isSaving)
        assertTrue(repository.getAllActivities().first().isEmpty())
        assertTrue(effects.isEmpty())
    }

    @Test
    fun utcBoundary2330InEuropeMadridResolvesToLocalNextDayAndIsSelectable() = runTest(testDispatcher) {
        val madridZone = TimeZone.of("Europe/Madrid")

        // Winter (CET, UTC+1): 23:30 UTC is 00:30 next day in Europe/Madrid.
        val winterViewModel = CheckinWizardViewModel(
            repository = FakeDiseaseActivityRepository(),
            clock = FixedClock(Instant.parse("2026-11-25T23:30:00Z")),
            timeZoneProvider = { madridZone },
        )
        val expectedWinterLocalDate = LocalDate(2026, 11, 26)
        assertEquals(expectedWinterLocalDate, winterViewModel.uiState.value.today)
        assertEquals(expectedWinterLocalDate, winterViewModel.uiState.value.entryDate)

        val winterSelectableDates = PastOrPresentSelectableDates(winterViewModel.uiState.value.today)
        assertTrue(
            winterSelectableDates.isSelectableDate(
                expectedWinterLocalDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            ),
        )
        assertFalse(
            winterSelectableDates.isSelectableDate(
                LocalDate(2026, 11, 27).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            ),
        )

        // Summer (CEST, UTC+2): 23:30 UTC is 01:30 next day in Europe/Madrid.
        val summerViewModel = CheckinWizardViewModel(
            repository = FakeDiseaseActivityRepository(),
            clock = FixedClock(Instant.parse("2026-07-15T23:30:00Z")),
            timeZoneProvider = { madridZone },
        )
        val expectedSummerLocalDate = LocalDate(2026, 7, 16)
        assertEquals(expectedSummerLocalDate, summerViewModel.uiState.value.today)
        assertEquals(expectedSummerLocalDate, summerViewModel.uiState.value.entryDate)

        val summerSelectableDates = PastOrPresentSelectableDates(summerViewModel.uiState.value.today)
        assertTrue(
            summerSelectableDates.isSelectableDate(
                expectedSummerLocalDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            ),
        )
        assertFalse(
            summerSelectableDates.isSelectableDate(
                LocalDate(2026, 7, 17).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            ),
        )
    }

    @Test
    fun duplicateOnSaveAndOnBackAreIgnoredWhileSavingInCreateMode() = runTest(testDispatcher) {
        val repository = SuspendingSaveRepository()
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            timeZoneProvider = { TimeZone.UTC },
            idGenerator = { "single-save-id" },
        )
        val effects = mutableListOf<CheckinWizardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }

        viewModel.onEvent(CheckinWizardEvent.OnSelectPain(6))
        viewModel.onEvent(CheckinWizardEvent.OnSelectFatigue(5))
        viewModel.onEvent(CheckinWizardEvent.OnSelectStiffness(45))
        viewModel.onEvent(CheckinWizardEvent.OnProceedToSummary)

        viewModel.onEvent(CheckinWizardEvent.OnSave)
        runCurrent()

        assertTrue(viewModel.uiState.value.isSaving)
        assertEquals(1, repository.insertCallCount)

        // Duplicate save and back navigation while saving must be ignored.
        viewModel.onEvent(CheckinWizardEvent.OnSave)
        viewModel.onEvent(CheckinWizardEvent.OnBack)
        runCurrent()

        assertTrue(viewModel.uiState.value.isSaving)
        assertEquals(CheckinWizardStep.SUMMARY, viewModel.uiState.value.currentStep)
        assertEquals(1, repository.insertCallCount)
        assertTrue(effects.isEmpty())

        repository.saveGate.complete(Unit)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSaving)
        assertEquals(1, repository.insertCallCount)
        assertEquals(listOf<CheckinWizardEffect>(CheckinWizardEffect.NavigateBack), effects)
    }

    @Test
    fun onBackAndDuplicateOnSaveAreIgnoredWhileSavingInEditMode() = runTest(testDispatcher) {
        val original = DiseaseActivity(
            id = "edit-saving-1",
            entryDate = LocalDate(2026, 11, 20),
            morningStiffnessMinutes = 30,
            globalPainLevel = 4,
            fatigueLevel = 5,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
        )
        val repository = SuspendingSaveRepository(FakeDiseaseActivityRepository(listOf(original)))
        val viewModel = CheckinWizardViewModel(
            repository = repository,
            clock = fixedClock,
            activityId = original.id,
            timeZoneProvider = { TimeZone.UTC },
        )
        val effects = mutableListOf<CheckinWizardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects.add(it) }
        }

        advanceUntilIdle()

        viewModel.onEvent(CheckinWizardEvent.OnSave)
        runCurrent()

        assertTrue(viewModel.uiState.value.isSaving)
        assertEquals(1, repository.updateCallCount)

        viewModel.onEvent(CheckinWizardEvent.OnSave)
        viewModel.onEvent(CheckinWizardEvent.OnBack)
        runCurrent()

        assertTrue(viewModel.uiState.value.isSaving)
        assertEquals(1, repository.updateCallCount)
        assertTrue(effects.isEmpty())

        repository.saveGate.complete(Unit)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSaving)
        assertEquals(1, repository.updateCallCount)
        assertEquals(listOf<CheckinWizardEffect>(CheckinWizardEffect.NavigateBack), effects)
    }

    @Test
    fun shouldInterceptBackIsFalseOnlyOnRootExitSteps() {
        val base = CheckinWizardUiState(today = fixedDate)

        // Create mode: PAIN is the root exit step; steps 2..5 intercept back.
        assertFalse(base.copy(currentStep = CheckinWizardStep.PAIN).shouldInterceptBack)
        assertTrue(base.copy(currentStep = CheckinWizardStep.FATIGUE).shouldInterceptBack)
        assertTrue(base.copy(currentStep = CheckinWizardStep.STIFFNESS).shouldInterceptBack)
        assertTrue(base.copy(currentStep = CheckinWizardStep.FLARE_AND_ZONES).shouldInterceptBack)
        assertTrue(base.copy(currentStep = CheckinWizardStep.SUMMARY).shouldInterceptBack)

        // Jumping from summary to PAIN must still intercept back to return to SUMMARY.
        assertTrue(
            base.copy(
                currentStep = CheckinWizardStep.PAIN,
                returnToSummaryOnSelect = true,
            ).shouldInterceptBack,
        )

        // Edit mode: SUMMARY is the root exit step; jumped steps intercept back.
        val editBase = base.copy(isEditMode = true, currentStep = CheckinWizardStep.SUMMARY)
        assertFalse(editBase.shouldInterceptBack)
        assertTrue(
            editBase.copy(
                currentStep = CheckinWizardStep.PAIN,
                returnToSummaryOnSelect = true,
            ).shouldInterceptBack,
        )
    }

    @Test
    fun dynamicTimeZoneChangeUpdatesTodayWhenSelectingDate() = runTest(testDispatcher) {
        // 23:30 UTC on Nov 25 is Nov 25 in UTC, but Nov 26 in Europe/Madrid.
        var currentTimeZone: TimeZone = TimeZone.UTC
        val viewModel = CheckinWizardViewModel(
            repository = FakeDiseaseActivityRepository(),
            clock = FixedClock(Instant.parse("2026-11-25T23:30:00Z")),
            timeZoneProvider = { currentTimeZone },
        )

        assertEquals(LocalDate(2026, 11, 25), viewModel.uiState.value.today)

        viewModel.onEvent(CheckinWizardEvent.OnSelectDate(LocalDate(2026, 11, 26)))
        assertEquals(CheckinWizardError.FutureDate, viewModel.uiState.value.error)

        currentTimeZone = TimeZone.of("Europe/Madrid")
        viewModel.onEvent(CheckinWizardEvent.OnSelectDate(LocalDate(2026, 11, 26)))

        assertEquals(LocalDate(2026, 11, 26), viewModel.uiState.value.today)
        assertEquals(LocalDate(2026, 11, 26), viewModel.uiState.value.entryDate)
        assertNull(viewModel.uiState.value.error)
    }
}
