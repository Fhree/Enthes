package com.enthes.domain.reminder

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class ReminderDelayCalculatorTest {

    @Test
    fun schedulesSameDayWhenTargetTimeIsStillAheadToday() {
        val now = Instant.parse("2026-12-08T18:30:00Z")

        val delayMillis = computeDelayUntilNextReminderMillis(
            now = now,
            timeZone = TimeZone.UTC,
            hour = 20,
            minute = 0,
        )

        assertEquals(90L * 60L * 1_000L, delayMillis)
    }

    @Test
    fun schedulesNextDayWhenNowIsExactTargetMinute() {
        val now = Instant.parse("2026-12-08T20:00:00Z")

        val delayMillis = computeDelayUntilNextReminderMillis(
            now = now,
            timeZone = TimeZone.UTC,
            hour = 20,
            minute = 0,
        )

        assertEquals(24L * 60L * 60L * 1_000L, delayMillis)
    }

    @Test
    fun schedulesNextDayWhenTargetTimeAlreadyPassedToday() {
        val now = Instant.parse("2026-12-08T21:15:30Z")

        val delayMillis = computeDelayUntilNextReminderMillis(
            now = now,
            timeZone = TimeZone.UTC,
            hour = 20,
            minute = 0,
        )

        // 22 hours, 44 minutes, 30 seconds until 2026-12-09T20:00:00Z
        val expectedMillis = ((22L * 60L + 44L) * 60L + 30L) * 1_000L
        assertEquals(expectedMillis, delayMillis)
    }

    @Test
    fun respectsLocalTimezoneAcrossUtcDateBoundary() {
        // 2026-12-08T23:30:00Z is 2026-12-09T00:30:00+01:00 in Europe/Madrid.
        // Targeting 08:00 local means 7h30m later on 2026-12-09.
        val now = Instant.parse("2026-12-08T23:30:00Z")
        val madrid = TimeZone.of("Europe/Madrid")

        val delayMillis = computeDelayUntilNextReminderMillis(
            now = now,
            timeZone = madrid,
            hour = 8,
            minute = 0,
        )

        assertEquals((7L * 60L + 30L) * 60L * 1_000L, delayMillis)
    }

    @Test
    fun handlesDstSpringForwardTransitionCorrectly() {
        // Europe/Madrid springs forward on 2026-03-29 at 02:00 CET -> 03:00 CEST.
        // 2026-03-28 21:00 CET (20:00Z) to 2026-03-29 20:00 CEST (18:00Z) is 22 hours.
        val now = Instant.parse("2026-03-28T20:00:00Z")
        val madrid = TimeZone.of("Europe/Madrid")

        val delayMillis = computeDelayUntilNextReminderMillis(
            now = now,
            timeZone = madrid,
            hour = 20,
            minute = 0,
        )

        assertEquals(22L * 60L * 60L * 1_000L, delayMillis)
    }

    @Test
    fun handlesDstFallBackTransitionCorrectly() {
        // Europe/Madrid falls back on 2026-10-25 at 03:00 CEST -> 02:00 CET.
        // 2026-10-24 21:00 CEST (19:00Z) to 2026-10-25 20:00 CET (19:00Z) is 24 hours.
        val now = Instant.parse("2026-10-24T19:00:00Z")
        val madrid = TimeZone.of("Europe/Madrid")

        val delayMillis = computeDelayUntilNextReminderMillis(
            now = now,
            timeZone = madrid,
            hour = 20,
            minute = 0,
        )

        assertEquals(24L * 60L * 60L * 1_000L, delayMillis)
    }

    @Test
    fun rejectsOutOfRangeHourOrMinute() {
        val now = Instant.parse("2026-12-08T12:00:00Z")

        assertFailsWith<IllegalArgumentException> {
            computeDelayUntilNextReminderMillis(now, TimeZone.UTC, hour = 24, minute = 0)
        }
        assertFailsWith<IllegalArgumentException> {
            computeDelayUntilNextReminderMillis(now, TimeZone.UTC, hour = 12, minute = 60)
        }
    }
}
