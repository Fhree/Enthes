package com.enthes.reminder

import android.content.Context
import com.enthes.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.GlobalContext

private val koinBootstrapLock = Any()

internal fun ensureKoinStarted(context: Context): Koin {
    GlobalContext.getOrNull()?.let { return it }
    return synchronized(koinBootstrapLock) {
        GlobalContext.getOrNull() ?: initKoin {
            androidContext(context.applicationContext)
        }.koin
    }
}
