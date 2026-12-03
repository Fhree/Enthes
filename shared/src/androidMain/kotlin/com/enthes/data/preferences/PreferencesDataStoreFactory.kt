package com.enthes.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

actual class PreferencesDataStoreFactory(
    private val context: Context,
) {
    actual fun createDataStore(): DataStore<Preferences> = createPreferencesDataStore(
        producePath = { context.filesDir.resolve(PREFERENCES_DATA_STORE_FILE_NAME).absolutePath },
    )
}
