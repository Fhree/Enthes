package com.enthes.domain.reminder

import com.enthes.data.repository.FakeDiseaseActivityRepository
import com.enthes.data.repository.FakeUserPreferencesRepository
import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.ReminderConfig
import com.enthes.domain.model.UserPreferences
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private class FixedReminderClock(private val instant: Instant) : Clock {
    override fun now(): Instant = instant
}

class ShouldShowDailyReminderUseCaseTest {

    @Test
    fun returnsFalseWhenReminderIsDisabledEvenIfTodayHasNoActivity() = runTest {
        val useCase = ShouldShowDailyReminderUseCase(
            preferencesRepository = FakeUserPreferencesRepository(
                UserPreferences(reminder = ReminderConfig(enabled = false, hour = 20, minute = 0)),
            ),
            activityRepository = FakeDiseaseActivityRepository(),
            clock = FixedReminderClock(Instant.parse("2026-12-08T19:00:00Z")),
            timeZoneProvider = { TimeZone.UTC },
        )

        assertFalse(useCase())
    }

    @Test
    fun returnsTrueWhenReminderIsEnabledAndTodayHasNoActivity() = runTest {
        val useCase = ShouldShowDailyReminderUseCase(
            preferencesRepository = FakeUserPreferencesRepository(
                UserPreferences(reminder = ReminderConfig(enabled = true, hour = 20, minute = 0)),
            ),
            activityRepository = FakeDiseaseActivityRepository(
                initialActivities = listOf(activityForDate(LocalDate(2026, 12, 7))),
            ),
            clock = FixedReminderClock(Instant.parse("2026-12-08T19:00:00Z")),
            timeZoneProvider = { TimeZone.UTC },
        )

        assertTrue(useCase())
    }

    @Test
    fun returnsFalseWhenReminderIsEnabledAndTodayAlreadyHasActivity() = runTest {
        val useCase = ShouldShowDailyReminderUseCase(
            preferencesRepository = FakeUserPreferencesRepository(
                UserPreferences(reminder = ReminderConfig(enabled = true, hour = 20, minute = 0)),
            ),
            activityRepository = FakeDiseaseActivityRepository(
                initialActivities = listOf(activityForDate(LocalDate(2026, 12, 8))),
            ),
            clock = FixedReminderClock(Instant.parse("2026-12-08T19:00:00Z")),
            timeZoneProvider = { TimeZone.UTC },
        )

        assertFalse(useCase())
    }

    @Test
    fun evaluatesLocalTodayAcrossUtcMidnightBoundaryInEuropeMadrid() = runTest {
        // 23:30 UTC on 2026-12-07 is 00:30 CET on 2026-12-08 in Europe/Madrid.
        val lateUtcInstant = Instant.parse("2026-12-07T23:30:00Z")
        val madridTimeZone = TimeZone.of("Europe/Madrid")
        val enabledPreferences = FakeUserPreferencesRepository(
            UserPreferences(reminder = ReminderConfig(enabled = true, hour = 20, minute = 0)),
        )

        val onlyUtcDateLogged = ShouldShowDailyReminderUseCase(
            preferencesRepository = enabledPreferences,
            activityRepository = FakeDiseaseActivityRepository(
                initialActivities = listOf(activityForDate(LocalDate(2026, 12, 7))),
            ),
            clock = FixedReminderClock(lateUtcInstant),
            timeZoneProvider = { madridTimeZone },
        )
        assertTrue(onlyUtcDateLogged())

        val localDateLogged = ShouldShowDailyReminderUseCase(
            preferencesRepository = enabledPreferences,
            activityRepository = FakeDiseaseActivityRepository(
                initialActivities = listOf(activityForDate(LocalDate(2026, 12, 8))),
            ),
            clock = FixedReminderClock(lateUtcInstant),
            timeZoneProvider = { madridTimeZone },
        )
        assertFalse(localDateLogged())
    }

    private fun activityForDate(date: LocalDate): DiseaseActivity = DiseaseActivity(
        id = "activity-$date",
        entryDate = date,
        morningStiffnessMinutes = 20,
        globalPainLevel = 4,
        fatigueLevel = 3,
        hasActiveFlare = false,
        createdAt = 1710000000000L,
    )
}
