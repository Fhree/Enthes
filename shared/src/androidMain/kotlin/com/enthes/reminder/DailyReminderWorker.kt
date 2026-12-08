package com.enthes.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.enthes.domain.reminder.DailyReminderScheduler
import com.enthes.domain.reminder.ShouldShowDailyReminderUseCase
import com.enthes.domain.reminder.executeDailyReminderCheck
import com.enthes.domain.repository.UserPreferencesRepository

class DailyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val koin = ensureKoinStarted(applicationContext)
        val shouldShowUseCase = koin.get<ShouldShowDailyReminderUseCase>()
        val preferencesRepository = koin.get<UserPreferencesRepository>()
        val notifier = koin.get<DailyReminderNotifier>()
        val scheduler = koin.get<DailyReminderScheduler>()

        executeDailyReminderCheck(
            shouldShowDailyReminderUseCase = shouldShowUseCase,
            preferencesRepository = preferencesRepository,
            onPostNotification = { language -> notifier.show(language) },
            onScheduleNext = { hour, minute ->
                if (scheduler is AndroidDailyReminderScheduler) {
                    scheduler.scheduleNextFromWorker(hour = hour, minute = minute)
                } else {
                    scheduler.scheduleDaily(hour = hour, minute = minute)
                }
            },
        )

        return Result.success()
    }
}
