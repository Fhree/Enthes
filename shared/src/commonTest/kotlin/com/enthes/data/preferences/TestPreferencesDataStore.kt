package com.enthes.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import kotlinx.coroutines.CoroutineScope
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.random.Random

fun createTestPreferencesDataStore(
    scope: CoroutineScope,
    name: String = "enthes_test_${Random.nextLong().toULong()}.preferences_pb",
    fileSystem: FileSystem = FakeFileSystem(),
): DataStore<Preferences> = PreferenceDataStoreFactory.create(
    storage = OkioStorage(
        fileSystem = fileSystem,
        serializer = PreferencesSerializer,
        producePath = { "/$name".toPath() },
    ),
    scope = scope,
)
