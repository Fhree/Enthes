package com.enthes.domain.reminder

class FakeDailyReminderScheduler : DailyReminderScheduler {

    sealed interface Call {
        data class ScheduleDaily(val hour: Int, val minute: Int) : Call
        data object Cancel : Call
    }

    private val _calls = mutableListOf<Call>()
    val calls: List<Call> get() = _calls

    override fun scheduleDaily(hour: Int, minute: Int) {
        _calls += Call.ScheduleDaily(hour = hour, minute = minute)
    }

    override fun cancel() {
        _calls += Call.Cancel
    }
}
