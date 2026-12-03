package com.enthes.di

import com.enthes.data.preferences.PreferencesDataStoreFactory
import com.enthes.database.DatabaseDriverFactory
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single { DatabaseDriverFactory(androidContext()) }
    single { PreferencesDataStoreFactory(androidContext()) }
}
