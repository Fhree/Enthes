package com.enthes.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.enthes.domain.reminder.DEFAULT_REMINDER_MAX_RETRY_ATTEMPTS
import com.enthes.domain.reminder.DailyReminderScheduler
import com.enthes.domain.reminder.DailyReminderWorkOutcome
import com.enthes.domain.reminder.ShouldShowDailyReminderUseCase
import com.enthes.domain.reminder.runDailyReminderAttempt
import com.enthes.domain.repository.UserPreferencesRepository
import kotlin.coroutines.cancellation.CancellationException

class DailyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val dependenciesResult = runCatching { resolveDependencies() }
        val initFailure = dependenciesResult.exceptionOrNull()
        return when {
            initFailure is CancellationException -> throw initFailure
            initFailure != null -> {
                if (runAttemptCount < DEFAULT_REMINDER_MAX_RETRY_ATTEMPTS) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            }
            else -> executeWithDependencies(dependenciesResult.getOrThrow())
        }
    }

    private suspend fun executeWithDependencies(dependencies: WorkerDependencies): Result {
        val outcome = runDailyReminderAttempt(
            runAttemptCount = runAttemptCount,
            shouldShowDailyReminderUseCase = dependencies.shouldShowUseCase,
            preferencesRepository = dependencies.preferencesRepository,
            onPostNotification = { language -> dependencies.notifier.show(language) },
            onScheduleNext = { hour, minute ->
                if (dependencies.scheduler is AndroidDailyReminderScheduler) {
                    dependencies.scheduler.scheduleNextFromWorker(hour = hour, minute = minute)
                } else {
                    dependencies.scheduler.scheduleDaily(hour = hour, minute = minute)
                }
            },
            onFallbackScheduleNext = { hour, minute ->
                dependencies.scheduler.scheduleDaily(hour = hour, minute = minute)
            },
        )
        return when (outcome) {
            DailyReminderWorkOutcome.SUCCESS -> Result.success()
            DailyReminderWorkOutcome.RETRY -> Result.retry()
            DailyReminderWorkOutcome.FAILURE -> Result.failure()
        }
    }

    private fun resolveDependencies(): WorkerDependencies {
        val koin = ensureKoinStarted(applicationContext)
        return WorkerDependencies(
            shouldShowUseCase = koin.get(),
            preferencesRepository = koin.get(),
            notifier = koin.get(),
            scheduler = koin.get(),
        )
    }

    private class WorkerDependencies(
        val shouldShowUseCase: ShouldShowDailyReminderUseCase,
        val preferencesRepository: UserPreferencesRepository,
        val notifier: DailyReminderNotifier,
        val scheduler: DailyReminderScheduler,
    )
}
