package com.enthes.domain.reminder

import com.enthes.domain.model.AppLanguage
import com.enthes.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first

suspend fun executeDailyReminderCheck(
    shouldShowDailyReminderUseCase: ShouldShowDailyReminderUseCase,
    preferencesRepository: UserPreferencesRepository,
    onPostNotification: (AppLanguage) -> Unit,
    onScheduleNext: (hour: Int, minute: Int) -> Unit,
) {
    val shouldShow = shouldShowDailyReminderUseCase()
    val preferences = preferencesRepository.preferences.first()
    if (shouldShow) {
        onPostNotification(preferences.language)
    }
    if (preferences.reminder.enabled) {
        onScheduleNext(preferences.reminder.hour, preferences.reminder.minute)
    }
}
