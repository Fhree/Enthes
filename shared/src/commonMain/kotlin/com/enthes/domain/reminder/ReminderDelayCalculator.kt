package com.enthes.domain.reminder

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

fun computeDelayUntilNextReminderMillis(
    now: Instant,
    timeZone: TimeZone,
    hour: Int,
    minute: Int,
): Long {
    require(hour in 0..23) {
        "Reminder hour must be between 0 and 23, but was $hour"
    }
    require(minute in 0..59) {
        "Reminder minute must be between 0 and 59, but was $minute"
    }

    val localNow = now.toLocalDateTime(timeZone)
    val todayTarget = localNow.date.atTime(hour = hour, minute = minute).toInstant(timeZone)
    val nextTarget = if (todayTarget > now) {
        todayTarget
    } else {
        localNow.date.plus(1, DateTimeUnit.DAY)
            .atTime(hour = hour, minute = minute)
            .toInstant(timeZone)
    }

    return (nextTarget - now).inWholeMilliseconds
}
