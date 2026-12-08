package com.enthes.domain.reminder

import com.enthes.data.repository.FakeDiseaseActivityRepository
import com.enthes.data.repository.FakeUserPreferencesRepository
import com.enthes.domain.model.AppLanguage
import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.ReminderConfig
import com.enthes.domain.model.UserPreferences
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private class FixedExecutionClock(private val instant: Instant) : Clock {
    override fun now(): Instant = instant
}

class DailyReminderExecutionTest {

    @Test
    fun postsNotificationAndReschedulesTomorrowWhenTodayHasNoCheckin() = runTest {
        val preferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(
                language = AppLanguage.SPANISH,
                reminder = ReminderConfig(enabled = true, hour = 20, minute = 15),
            ),
        )
        val useCase = ShouldShowDailyReminderUseCase(
            preferencesRepository = preferencesRepository,
            activityRepository = FakeDiseaseActivityRepository(),
            clock = FixedExecutionClock(Instant.parse("2026-12-08T20:15:00Z")),
            timeZoneProvider = { TimeZone.UTC },
        )

        val postedLanguages = mutableListOf<AppLanguage>()
        val scheduledTimes = mutableListOf<Pair<Int, Int>>()

        executeDailyReminderCheck(
            shouldShowDailyReminderUseCase = useCase,
            preferencesRepository = preferencesRepository,
            onPostNotification = { postedLanguages += it },
            onScheduleNext = { hour, minute -> scheduledTimes += hour to minute },
        )

        assertEquals(listOf(AppLanguage.SPANISH), postedLanguages)
        assertEquals(listOf(20 to 15), scheduledTimes)
    }

    @Test
    fun skipsNotificationWhenTodayCheckinExistsButStillReschedulesTomorrow() = runTest {
        val preferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(
                language = AppLanguage.ENGLISH,
                reminder = ReminderConfig(enabled = true, hour = 21, minute = 0),
            ),
        )
        val todayActivity = DiseaseActivity(
            id = "today-1",
            entryDate = LocalDate(2026, 12, 8),
            morningStiffnessMinutes = 15,
            globalPainLevel = 3,
            fatigueLevel = 2,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
        )
        val useCase = ShouldShowDailyReminderUseCase(
            preferencesRepository = preferencesRepository,
            activityRepository = FakeDiseaseActivityRepository(initialActivities = listOf(todayActivity)),
            clock = FixedExecutionClock(Instant.parse("2026-12-08T21:00:00Z")),
            timeZoneProvider = { TimeZone.UTC },
        )

        val postedLanguages = mutableListOf<AppLanguage>()
        val scheduledTimes = mutableListOf<Pair<Int, Int>>()

        executeDailyReminderCheck(
            shouldShowDailyReminderUseCase = useCase,
            preferencesRepository = preferencesRepository,
            onPostNotification = { postedLanguages += it },
            onScheduleNext = { hour, minute -> scheduledTimes += hour to minute },
        )

        assertTrue(postedLanguages.isEmpty())
        assertEquals(listOf(21 to 0), scheduledTimes)
    }

    @Test
    fun skipsNotificationAndDoesNotRescheduleWhenReminderIsDisabled() = runTest {
        val preferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(
                reminder = ReminderConfig(enabled = false, hour = 20, minute = 0),
            ),
        )
        val useCase = ShouldShowDailyReminderUseCase(
            preferencesRepository = preferencesRepository,
            activityRepository = FakeDiseaseActivityRepository(),
            clock = FixedExecutionClock(Instant.parse("2026-12-08T20:00:00Z")),
            timeZoneProvider = { TimeZone.UTC },
        )

        val postedLanguages = mutableListOf<AppLanguage>()
        val scheduledTimes = mutableListOf<Pair<Int, Int>>()

        executeDailyReminderCheck(
            shouldShowDailyReminderUseCase = useCase,
            preferencesRepository = preferencesRepository,
            onPostNotification = { postedLanguages += it },
            onScheduleNext = { hour, minute -> scheduledTimes += hour to minute },
        )

        assertTrue(postedLanguages.isEmpty())
        assertTrue(scheduledTimes.isEmpty())
    }

    @Test
    fun rescheduleAfterBootEnqueuesReminderWhenEnabled() = runTest {
        val preferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(
                reminder = ReminderConfig(enabled = true, hour = 9, minute = 45),
            ),
        )
        val scheduler = FakeDailyReminderScheduler()

        rescheduleDailyReminderIfEnabled(
            preferencesRepository = preferencesRepository,
            scheduler = scheduler,
        )

        assertEquals(
            listOf<FakeDailyReminderScheduler.Call>(
                FakeDailyReminderScheduler.Call.ScheduleDaily(hour = 9, minute = 45),
            ),
            scheduler.calls,
        )
    }

    @Test
    fun rescheduleAfterBootDoesNothingWhenReminderIsDisabled() = runTest {
        val preferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(
                reminder = ReminderConfig(enabled = false, hour = 9, minute = 45),
            ),
        )
        val scheduler = FakeDailyReminderScheduler()

        rescheduleDailyReminderIfEnabled(
            preferencesRepository = preferencesRepository,
            scheduler = scheduler,
        )

        assertTrue(scheduler.calls.isEmpty())
    }

    @Test
    fun transientFailureReturnsRetryWhileAttemptsRemain() = runTest {
        val preferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(
                reminder = ReminderConfig(enabled = true, hour = 20, minute = 30),
            ),
        )
        val useCase = ShouldShowDailyReminderUseCase(
            preferencesRepository = preferencesRepository,
            activityRepository = FakeDiseaseActivityRepository(),
            clock = FixedExecutionClock(Instant.parse("2026-12-08T20:30:00Z")),
            timeZoneProvider = { TimeZone.UTC },
        )
        val fallbackScheduled = mutableListOf<Pair<Int, Int>>()

        val outcome = runDailyReminderAttempt(
            runAttemptCount = 0,
            maxRetryAttempts = 3,
            shouldShowDailyReminderUseCase = useCase,
            preferencesRepository = preferencesRepository,
            onPostNotification = { error("Simulated transient notification error") },
            onScheduleNext = { _, _ -> },
            onFallbackScheduleNext = { hour, minute -> fallbackScheduled += hour to minute },
        )

        assertEquals(DailyReminderWorkOutcome.RETRY, outcome)
        assertTrue(fallbackScheduled.isEmpty())
    }

    @Test
    fun exhaustedRetriesReturnFailureAndPreservesNextDayScheduleWhenEnabled() = runTest {
        val preferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(
                reminder = ReminderConfig(enabled = true, hour = 20, minute = 30),
            ),
        )
        val useCase = ShouldShowDailyReminderUseCase(
            preferencesRepository = preferencesRepository,
            activityRepository = FakeDiseaseActivityRepository(),
            clock = FixedExecutionClock(Instant.parse("2026-12-08T20:30:00Z")),
            timeZoneProvider = { TimeZone.UTC },
        )
        val fallbackScheduled = mutableListOf<Pair<Int, Int>>()

        val outcome = runDailyReminderAttempt(
            runAttemptCount = 3,
            maxRetryAttempts = 3,
            shouldShowDailyReminderUseCase = useCase,
            preferencesRepository = preferencesRepository,
            onPostNotification = { error("Persistent notification error") },
            onScheduleNext = { _, _ -> },
            onFallbackScheduleNext = { hour, minute -> fallbackScheduled += hour to minute },
        )

        assertEquals(DailyReminderWorkOutcome.FAILURE, outcome)
        assertEquals(listOf(20 to 30), fallbackScheduled)
    }

    @Test
    fun exhaustedRetriesReturnFailureGracefullyWhenFallbackRescheduleAlsoFails() = runTest {
        val preferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(
                reminder = ReminderConfig(enabled = true, hour = 20, minute = 30),
            ),
        )
        val useCase = ShouldShowDailyReminderUseCase(
            preferencesRepository = preferencesRepository,
            activityRepository = FakeDiseaseActivityRepository(),
            clock = FixedExecutionClock(Instant.parse("2026-12-08T20:30:00Z")),
            timeZoneProvider = { TimeZone.UTC },
        )

        val outcome = runDailyReminderAttempt(
            runAttemptCount = 3,
            maxRetryAttempts = 3,
            shouldShowDailyReminderUseCase = useCase,
            preferencesRepository = preferencesRepository,
            onPostNotification = { error("Persistent notification error") },
            onScheduleNext = { _, _ -> },
            onFallbackScheduleNext = { _, _ -> error("Scheduler temporarily unavailable") },
        )

        assertEquals(DailyReminderWorkOutcome.FAILURE, outcome)
    }

    @Test
    fun cancellationExceptionIsRethrownDirectly() = runTest {
        val preferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(
                reminder = ReminderConfig(enabled = true, hour = 20, minute = 30),
            ),
        )
        val useCase = ShouldShowDailyReminderUseCase(
            preferencesRepository = preferencesRepository,
            activityRepository = FakeDiseaseActivityRepository(),
            clock = FixedExecutionClock(Instant.parse("2026-12-08T20:30:00Z")),
            timeZoneProvider = { TimeZone.UTC },
        )

        assertFailsWith<CancellationException> {
            runDailyReminderAttempt(
                runAttemptCount = 0,
                shouldShowDailyReminderUseCase = useCase,
                preferencesRepository = preferencesRepository,
                onPostNotification = { throw CancellationException("cancelled") },
                onScheduleNext = { _, _ -> },
            )
        }
    }

    @Test
    fun acceptedBroadcastActionsMatchSystemRescheduleEvents() {
        val accepted = listOf(
            REMINDER_ACTION_BOOT_COMPLETED,
            REMINDER_ACTION_TIMEZONE_CHANGED,
            REMINDER_ACTION_TIME_CHANGED,
            REMINDER_ACTION_MY_PACKAGE_REPLACED,
        )

        accepted.forEach { action ->
            assertTrue(shouldRescheduleReminderForAction(action))
        }
    }

    @Test
    fun unrecognizedOrNullBroadcastActionsAreIgnored() {
        val ignored = listOf(
            null,
            "",
            "android.intent.action.AIRPLANE_MODE",
            "android.intent.action.DATE_CHANGED",
            "com.enthes.UNRECOGNIZED",
        )

        ignored.forEach { action ->
            assertTrue(!shouldRescheduleReminderForAction(action))
        }
    }
}
