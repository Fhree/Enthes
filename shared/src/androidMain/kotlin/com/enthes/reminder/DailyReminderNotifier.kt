package com.enthes.reminder

import com.enthes.domain.model.AppLanguage

internal interface DailyReminderNotifier {
    fun show(language: AppLanguage)
}

internal class NoOpDailyReminderNotifier : DailyReminderNotifier {
    override fun show(language: AppLanguage) = Unit
}
