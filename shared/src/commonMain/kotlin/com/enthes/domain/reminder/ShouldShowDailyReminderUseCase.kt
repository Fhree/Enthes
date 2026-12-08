package com.enthes.domain.reminder

import com.enthes.domain.repository.DiseaseActivityRepository
import com.enthes.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class ShouldShowDailyReminderUseCase(
    private val preferencesRepository: UserPreferencesRepository,
    private val activityRepository: DiseaseActivityRepository,
    private val clock: Clock,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    suspend operator fun invoke(): Boolean {
        val reminder = preferencesRepository.preferences.first().reminder
        if (!reminder.enabled) return false

        val today = clock.todayIn(timeZoneProvider())
        return !activityRepository.hasActivityForDate(today)
    }
}
