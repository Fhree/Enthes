package com.enthes.domain.reminder

import com.enthes.domain.model.AppLanguage
import com.enthes.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlin.coroutines.cancellation.CancellationException

const val DEFAULT_REMINDER_MAX_RETRY_ATTEMPTS = 3

const val REMINDER_ACTION_BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED"
const val REMINDER_ACTION_TIMEZONE_CHANGED = "android.intent.action.TIMEZONE_CHANGED"
const val REMINDER_ACTION_TIME_CHANGED = "android.intent.action.TIME_SET"
const val REMINDER_ACTION_MY_PACKAGE_REPLACED = "android.intent.action.MY_PACKAGE_REPLACED"

val REMINDER_RESCHEDULE_ACTIONS: Set<String> = setOf(
    REMINDER_ACTION_BOOT_COMPLETED,
    REMINDER_ACTION_TIMEZONE_CHANGED,
    REMINDER_ACTION_TIME_CHANGED,
    REMINDER_ACTION_MY_PACKAGE_REPLACED,
)

fun shouldRescheduleReminderForAction(action: String?): Boolean =
    action != null && action in REMINDER_RESCHEDULE_ACTIONS

enum class DailyReminderWorkOutcome {
    SUCCESS,
    RETRY,
    FAILURE,
}

suspend fun runDailyReminderAttempt(
    runAttemptCount: Int,
    shouldShowDailyReminderUseCase: ShouldShowDailyReminderUseCase,
    preferencesRepository: UserPreferencesRepository,
    onPostNotification: (AppLanguage) -> Unit,
    onScheduleNext: (hour: Int, minute: Int) -> Unit,
    onFallbackScheduleNext: (hour: Int, minute: Int) -> Unit = onScheduleNext,
    maxRetryAttempts: Int = DEFAULT_REMINDER_MAX_RETRY_ATTEMPTS,
): DailyReminderWorkOutcome {
    val result = runCatching {
        executeDailyReminderCheck(
            shouldShowDailyReminderUseCase = shouldShowDailyReminderUseCase,
            preferencesRepository = preferencesRepository,
            onPostNotification = onPostNotification,
            onScheduleNext = onScheduleNext,
        )
    }
    val failure = result.exceptionOrNull()
    return when {
        failure == null -> DailyReminderWorkOutcome.SUCCESS
        failure is CancellationException -> throw failure
        runAttemptCount < maxRetryAttempts -> DailyReminderWorkOutcome.RETRY
        else -> {
            bestEffortRescheduleAfterFailure(
                preferencesRepository = preferencesRepository,
                onFallbackScheduleNext = onFallbackScheduleNext,
            )
            DailyReminderWorkOutcome.FAILURE
        }
    }
}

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

suspend fun rescheduleDailyReminderIfEnabled(
    preferencesRepository: UserPreferencesRepository,
    scheduler: DailyReminderScheduler,
) {
    val reminder = preferencesRepository.preferences.first().reminder
    if (reminder.enabled) {
        scheduler.scheduleDaily(hour = reminder.hour, minute = reminder.minute)
    }
}

private suspend fun bestEffortRescheduleAfterFailure(
    preferencesRepository: UserPreferencesRepository,
    onFallbackScheduleNext: (hour: Int, minute: Int) -> Unit,
) {
    val rescheduleResult = runCatching {
        val reminder = preferencesRepository.preferences.first().reminder
        if (reminder.enabled) {
            onFallbackScheduleNext(reminder.hour, reminder.minute)
        }
    }
    val failure = rescheduleResult.exceptionOrNull()
    if (failure is CancellationException) {
        throw failure
    }
}
