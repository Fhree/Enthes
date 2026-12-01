package com.enthes.presentation.checkin.components

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class PastOrPresentSelectableDatesTest {

    private val today = LocalDate(2026, 11, 25)
    private val selectableDates = PastOrPresentSelectableDates(today)

    @Test
    fun allowsTodayAtStartAndEndOfUtcDay() {
        val todayStartMillis = today.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        val todayEndMillis = Instant.parse("2026-11-25T23:59:59.999Z").toEpochMilliseconds()

        assertTrue(selectableDates.isSelectableDate(todayStartMillis))
        assertTrue(selectableDates.isSelectableDate(todayEndMillis))
    }

    @Test
    fun allowsYesterdayAndPastDates() {
        val yesterdayMillis = LocalDate(2026, 11, 24).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        val pastYearMillis = LocalDate(2025, 12, 31).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

        assertTrue(selectableDates.isSelectableDate(yesterdayMillis))
        assertTrue(selectableDates.isSelectableDate(pastYearMillis))
    }

    @Test
    fun rejectsTomorrowAndFutureDates() {
        val tomorrowMillis = LocalDate(2026, 11, 26).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        val futureYearMillis = LocalDate(2027, 1, 1).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

        assertFalse(selectableDates.isSelectableDate(tomorrowMillis))
        assertFalse(selectableDates.isSelectableDate(futureYearMillis))
    }

    @Test
    fun allowsCurrentAndPastYearsAndRejectsFutureYears() {
        assertTrue(selectableDates.isSelectableYear(2025))
        assertTrue(selectableDates.isSelectableYear(2026))
        assertFalse(selectableDates.isSelectableYear(2027))
    }
}
