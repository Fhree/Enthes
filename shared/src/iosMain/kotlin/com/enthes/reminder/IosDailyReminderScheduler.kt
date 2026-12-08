package com.enthes.reminder

import com.enthes.domain.reminder.DailyReminderScheduler
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter

private const val DAILY_REMINDER_REQUEST_ID = "enthes_daily_reminder"
private const val DEFAULT_TITLE = "Enthes"
private const val DEFAULT_BODY = "Time for your daily check-in"

class IosDailyReminderScheduler : DailyReminderScheduler {

    override fun scheduleDaily(hour: Int, minute: Int) {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.removePendingNotificationRequestsWithIdentifiers(listOf(DAILY_REMINDER_REQUEST_ID))

        val dateComponents = NSDateComponents().apply {
            this.hour = hour.toLong()
            this.minute = minute.toLong()
        }
        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
            dateComponents = dateComponents,
            repeats = true,
        )
        val content = UNMutableNotificationContent().apply {
            setTitle(DEFAULT_TITLE)
            setBody(DEFAULT_BODY)
            setSound(UNNotificationSound.defaultSound)
        }
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = DAILY_REMINDER_REQUEST_ID,
            content = content,
            trigger = trigger,
        )
        center.addNotificationRequest(request, withCompletionHandler = null)
    }

    override fun cancel() {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.removePendingNotificationRequestsWithIdentifiers(listOf(DAILY_REMINDER_REQUEST_ID))
        center.removeDeliveredNotificationsWithIdentifiers(listOf(DAILY_REMINDER_REQUEST_ID))
    }
}
