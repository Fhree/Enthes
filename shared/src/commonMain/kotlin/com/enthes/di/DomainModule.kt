package com.enthes.di

import com.enthes.domain.backup.ExportBackupJsonUseCase
import com.enthes.domain.backup.ImportBackupJsonUseCase
import com.enthes.domain.dashboard.BuildTodayDashboardSummaryUseCase
import com.enthes.domain.reminder.ShouldShowDailyReminderUseCase
import org.koin.dsl.module

val domainModule = module {
    factory { BuildTodayDashboardSummaryUseCase() }
    factory { ExportBackupJsonUseCase(repository = get(), clock = get()) }
    factory { ImportBackupJsonUseCase(repository = get()) }
    factory {
        ShouldShowDailyReminderUseCase(
            preferencesRepository = get(),
            activityRepository = get(),
            clock = get(),
        )
    }
}
