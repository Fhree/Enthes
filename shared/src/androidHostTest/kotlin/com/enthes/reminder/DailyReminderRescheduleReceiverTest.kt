package com.enthes.reminder

import android.content.Intent
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyReminderRescheduleReceiverTest {

    @Test
    fun acceptsAllConfiguredSystemRescheduleBroadcasts() {
        assertTrue(DailyReminderRescheduleReceiver.isAcceptedAction(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(DailyReminderRescheduleReceiver.isAcceptedAction(Intent.ACTION_TIMEZONE_CHANGED))
        assertTrue(DailyReminderRescheduleReceiver.isAcceptedAction(Intent.ACTION_TIME_CHANGED))
        assertTrue(DailyReminderRescheduleReceiver.isAcceptedAction(Intent.ACTION_MY_PACKAGE_REPLACED))
    }

    @Test
    fun ignoresNullEmptyAndUnrecognizedBroadcastActions() {
        assertFalse(DailyReminderRescheduleReceiver.isAcceptedAction(null))
        assertFalse(DailyReminderRescheduleReceiver.isAcceptedAction(""))
        assertFalse(DailyReminderRescheduleReceiver.isAcceptedAction(Intent.ACTION_AIRPLANE_MODE_CHANGED))
        assertFalse(DailyReminderRescheduleReceiver.isAcceptedAction("com.enthes.action.UNRECOGNIZED"))
    }
}
