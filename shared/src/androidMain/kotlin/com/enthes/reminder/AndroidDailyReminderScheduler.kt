package com.enthes.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.enthes.domain.reminder.DailyReminderScheduler
import com.enthes.domain.reminder.computeDelayUntilNextReminderMillis
import kotlinx.datetime.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.time.Clock

internal const val DAILY_REMINDER_UNIQUE_WORK_NAME = "enthes_daily_reminder"

class AndroidDailyReminderScheduler(
    private val context: Context,
    private val clock: Clock,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : DailyReminderScheduler {

    override fun scheduleDaily(hour: Int, minute: Int) {
        enqueue(
            hour = hour,
            minute = minute,
            policy = ExistingWorkPolicy.REPLACE,
        )
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(DAILY_REMINDER_UNIQUE_WORK_NAME)
    }

    internal fun scheduleNextFromWorker(hour: Int, minute: Int) {
        enqueue(
            hour = hour,
            minute = minute,
            policy = ExistingWorkPolicy.APPEND_OR_REPLACE,
        )
    }

    private fun enqueue(
        hour: Int,
        minute: Int,
        policy: ExistingWorkPolicy,
    ) {
        val delayMillis = computeDelayUntilNextReminderMillis(
            now = clock.now(),
            timeZone = timeZoneProvider(),
            hour = hour,
            minute = minute,
        )
        val request = OneTimeWorkRequestBuilder<DailyReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            DAILY_REMINDER_UNIQUE_WORK_NAME,
            policy,
            request,
        )
    }
}
