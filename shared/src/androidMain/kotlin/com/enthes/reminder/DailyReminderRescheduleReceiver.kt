package com.enthes.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.enthes.domain.reminder.DailyReminderScheduler
import com.enthes.domain.reminder.rescheduleDailyReminderIfEnabled
import com.enthes.domain.reminder.shouldRescheduleReminderForAction
import com.enthes.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DailyReminderRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (!isAcceptedAction(intent?.action)) return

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

    internal companion object {
        private val ACCEPTED_ACTIONS: Set<String> = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )

        internal fun isAcceptedAction(action: String?): Boolean =
            action in ACCEPTED_ACTIONS && shouldRescheduleReminderForAction(action)
    }
}
