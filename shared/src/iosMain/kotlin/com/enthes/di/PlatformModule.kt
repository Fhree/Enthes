package com.enthes.di

import com.enthes.data.preferences.PreferencesDataStoreFactory
import com.enthes.database.DatabaseDriverFactory
import com.enthes.domain.reminder.DailyReminderScheduler
import com.enthes.presentation.locale.AppLocaleController
import com.enthes.presentation.locale.PlatformAppLocaleController
import com.enthes.reminder.IosDailyReminderScheduler
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single { DatabaseDriverFactory() }
    single { PreferencesDataStoreFactory() }
    single<AppLocaleController> { PlatformAppLocaleController() }
    single<DailyReminderScheduler> { IosDailyReminderScheduler() }
}
