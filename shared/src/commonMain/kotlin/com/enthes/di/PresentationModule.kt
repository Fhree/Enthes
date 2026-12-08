package com.enthes.di

import com.enthes.presentation.checkin.CheckinWizardViewModel
import com.enthes.presentation.dashboard.DashboardViewModel
import com.enthes.presentation.dashboard.TodayDashboardViewModel
import com.enthes.presentation.settings.SettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val presentationModule = module {
    viewModelOf(::DashboardViewModel)
    viewModel {
        TodayDashboardViewModel(
            repository = get(),
            buildTodayDashboardSummaryUseCase = get(),
            clock = get(),
        )
    }
    viewModel {
        SettingsViewModel(
            repository = get(),
            appLocaleController = get(),
            dailyReminderScheduler = get(),
            exportBackupJsonUseCase = get(),
            importBackupJsonUseCase = get(),
        )
    }
    viewModel { params ->
        CheckinWizardViewModel(
            repository = get(),
            clock = get(),
            activityId = params.getOrNull(),
        )
    }
}
