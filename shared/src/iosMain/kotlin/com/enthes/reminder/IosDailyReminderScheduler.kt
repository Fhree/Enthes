package com.enthes.reminder

import com.enthes.domain.model.AppLanguage
import com.enthes.domain.reminder.DailyReminderScheduler
import com.enthes.domain.reminder.resolveDailyReminderNotificationCopy
import platform.Foundation.NSDateComponents
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter

private const val DAILY_REMINDER_REQUEST_ID = "enthes_daily_reminder"

class IosDailyReminderScheduler : DailyReminderScheduler {

    override fun scheduleDaily(hour: Int, minute: Int) {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.removePendingNotificationRequestsWithIdentifiers(listOf(DAILY_REMINDER_REQUEST_ID))

        val preferredLanguageTag = NSLocale.preferredLanguages.firstOrNull()?.toString().orEmpty()
        val copy = resolveDailyReminderNotificationCopy(
            language = AppLanguage.SYSTEM,
            systemLanguageTag = preferredLanguageTag,
        )

        val dateComponents = NSDateComponents().apply {
            this.hour = hour.toLong()
            this.minute = minute.toLong()
        }
        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
            dateComponents = dateComponents,
            repeats = true,
        )
        val content = UNMutableNotificationContent().apply {
            setTitle(copy.title)
            setBody(copy.body)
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
