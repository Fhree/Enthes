package com.enthes.domain.model

const val DEFAULT_REMINDER_HOUR = 20
const val DEFAULT_REMINDER_MINUTE = 0

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AppLanguage {
    SYSTEM,
    ENGLISH,
    SPANISH,
}

data class ReminderConfig(
    val enabled: Boolean = false,
    val hour: Int = DEFAULT_REMINDER_HOUR,
    val minute: Int = DEFAULT_REMINDER_MINUTE,
) {
    init {
        require(hour in (0..23)) {
            "Reminder hour must be between 0 and 23, but was $hour"
        }
        require(minute in (0..59)) {
            "Reminder minute must be between 0 and 59, but was $minute"
        }
    }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val reminder: ReminderConfig = ReminderConfig(),
)
