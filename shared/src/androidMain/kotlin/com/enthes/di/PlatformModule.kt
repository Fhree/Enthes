package com.enthes.di

import com.enthes.data.preferences.PreferencesDataStoreFactory
import com.enthes.database.DatabaseDriverFactory
import com.enthes.presentation.locale.AppLocaleController
import com.enthes.presentation.locale.PlatformAppLocaleController
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single { DatabaseDriverFactory(androidContext()) }
    single { PreferencesDataStoreFactory(androidContext()) }
    single<AppLocaleController> { PlatformAppLocaleController(androidContext()) }
}
