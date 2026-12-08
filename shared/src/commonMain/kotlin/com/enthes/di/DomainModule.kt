package com.enthes.di

import com.enthes.domain.backup.ExportBackupJsonUseCase
import com.enthes.domain.backup.ImportBackupJsonUseCase
import com.enthes.domain.reminder.DailyReminderScheduler
import com.enthes.domain.reminder.NoOpDailyReminderScheduler
import com.enthes.domain.reminder.ShouldShowDailyReminderUseCase
import org.koin.dsl.module

val domainModule = module {
    factory { ExportBackupJsonUseCase(repository = get(), clock = get()) }
    factory { ImportBackupJsonUseCase(repository = get()) }
    single<DailyReminderScheduler> { NoOpDailyReminderScheduler() }
    factory {
        ShouldShowDailyReminderUseCase(
            preferencesRepository = get(),
            activityRepository = get(),
            clock = get(),
        )
    }
}
