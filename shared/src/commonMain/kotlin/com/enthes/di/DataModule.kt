package com.enthes.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import app.cash.sqldelight.db.SqlDriver
import com.enthes.data.preferences.PreferencesDataStoreFactory
import com.enthes.data.repository.DataStoreUserPreferencesRepository
import com.enthes.data.repository.SqlDelightDiseaseActivityRepository
import com.enthes.database.DatabaseDriverFactory
import com.enthes.database.EnthesDatabase
import com.enthes.domain.repository.DiseaseActivityRepository
import com.enthes.domain.repository.UserPreferencesRepository
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

val dataModule = module {
    single<Clock> { Clock.System }
    single {
        val driver = getOrNull<DatabaseDriverFactory>()?.createDriver() ?: get<SqlDriver>()
        EnthesDatabase(driver)
    }
    single { SqlDelightDiseaseActivityRepository(get<EnthesDatabase>()) } bind DiseaseActivityRepository::class
    single {
        val dataStore = getOrNull<PreferencesDataStoreFactory>()?.createDataStore()
            ?: get<DataStore<Preferences>>()
        DataStoreUserPreferencesRepository(dataStore)
    } bind UserPreferencesRepository::class
}
