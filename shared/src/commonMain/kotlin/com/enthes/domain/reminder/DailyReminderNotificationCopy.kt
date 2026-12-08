package com.enthes.domain.reminder

import com.enthes.domain.model.AppLanguage

data class DailyReminderNotificationCopy(
    val title: String,
    val body: String,
    val channelName: String,
    val channelDescription: String,
)

private val ENGLISH_NOTIFICATION_COPY = DailyReminderNotificationCopy(
    title = "Enthes",
    body = "Time for your daily check-in",
    channelName = "Daily reminder",
    channelDescription = "Gentle reminder for your daily check-in",
)

private val SPANISH_NOTIFICATION_COPY = DailyReminderNotificationCopy(
    title = "Enthes",
    body = "Hora de tu registro diario",
    channelName = "Recordatorio diario",
    channelDescription = "Recordatorio suave para tu registro diario",
)

fun resolveDailyReminderNotificationCopy(
    language: AppLanguage,
    systemLanguageTag: String,
): DailyReminderNotificationCopy {
    val useSpanish = when (language) {
        AppLanguage.SPANISH -> true
        AppLanguage.ENGLISH -> false
        AppLanguage.SYSTEM -> systemLanguageTag.startsWith("es", ignoreCase = true)
    }
    return if (useSpanish) SPANISH_NOTIFICATION_COPY else ENGLISH_NOTIFICATION_COPY
}
