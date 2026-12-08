package com.enthes.domain.reminder

interface DailyReminderScheduler {
    fun scheduleDaily(hour: Int, minute: Int)
    fun cancel()
}

class NoOpDailyReminderScheduler : DailyReminderScheduler {
    override fun scheduleDaily(hour: Int, minute: Int) = Unit
    override fun cancel() = Unit
}
