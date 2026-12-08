package com.enthes.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.enthes.domain.reminder.DailyReminderScheduler
import com.enthes.domain.reminder.rescheduleDailyReminderIfEnabled
import com.enthes.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootCompletedReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
        CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler).launch {
            try {
                val koin = ensureKoinStarted(appContext)
                rescheduleDailyReminderIfEnabled(
                    preferencesRepository = koin.get<UserPreferencesRepository>(),
                    scheduler = koin.get<DailyReminderScheduler>(),
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
