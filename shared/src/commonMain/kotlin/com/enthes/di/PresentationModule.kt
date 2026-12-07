package com.enthes.di

import com.enthes.presentation.checkin.CheckinWizardViewModel
import com.enthes.presentation.dashboard.DashboardViewModel
import com.enthes.presentation.settings.SettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val presentationModule = module {
    viewModelOf(::DashboardViewModel)
    viewModelOf(::SettingsViewModel)
    viewModel { params ->
        CheckinWizardViewModel(
            repository = get(),
            clock = get(),
            activityId = params.getOrNull(),
        )
    }
}
