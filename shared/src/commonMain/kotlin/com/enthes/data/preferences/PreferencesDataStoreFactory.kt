package com.enthes.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

internal const val PREFERENCES_DATA_STORE_FILE_NAME = "enthes_preferences.preferences_pb"

expect class PreferencesDataStoreFactory {
    fun createDataStore(): DataStore<Preferences>
}

internal fun createPreferencesDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() },
    )
