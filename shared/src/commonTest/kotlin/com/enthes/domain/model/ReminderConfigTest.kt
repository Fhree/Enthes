package com.enthes.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class ReminderConfigTest {

    @Test
    fun defaultValuesAreValid() {
        val reminder = ReminderConfig()
        assertFalse(reminder.enabled)
        assertEquals(20, reminder.hour)
        assertEquals(0, reminder.minute)

        val preferences = UserPreferences()
        assertEquals(ThemeMode.SYSTEM, preferences.themeMode)
        assertEquals(AppLanguage.SYSTEM, preferences.language)
        assertEquals(reminder, preferences.reminder)
    }

    @Test
    fun boundaryHourAndMinuteValuesAreAccepted() {
        val midnight = ReminderConfig(enabled = true, hour = 0, minute = 0)
        assertEquals(0, midnight.hour)
        assertEquals(0, midnight.minute)

        val endOfDay = ReminderConfig(enabled = true, hour = 23, minute = 59)
        assertEquals(23, endOfDay.hour)
        assertEquals(59, endOfDay.minute)
    }

    @Test
    fun negativeHourThrowsIllegalArgumentException() {
        assertFailsWith<IllegalArgumentException> {
            ReminderConfig(hour = -1)
        }
    }

    @Test
    fun hourAbove23ThrowsIllegalArgumentException() {
        assertFailsWith<IllegalArgumentException> {
            ReminderConfig(hour = 24)
        }
    }

    @Test
    fun negativeMinuteThrowsIllegalArgumentException() {
        assertFailsWith<IllegalArgumentException> {
            ReminderConfig(minute = -1)
        }
    }

    @Test
    fun minuteAbove59ThrowsIllegalArgumentException() {
        assertFailsWith<IllegalArgumentException> {
            ReminderConfig(minute = 60)
        }
    }
}
