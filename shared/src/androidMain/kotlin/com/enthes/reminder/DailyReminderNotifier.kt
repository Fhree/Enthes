package com.enthes.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.enthes.domain.model.AppLanguage
import com.enthes.domain.reminder.DailyReminderNotificationCopy
import com.enthes.domain.reminder.resolveDailyReminderNotificationCopy
import com.enthes.shared.R
import java.util.Locale

internal const val DAILY_REMINDER_CHANNEL_ID = "enthes_daily_reminder"
private const val DAILY_REMINDER_NOTIFICATION_ID = 1001
private const val LAUNCH_APP_REQUEST_CODE = 1001

internal interface DailyReminderNotifier {
    fun show(language: AppLanguage)
}

internal class AndroidDailyReminderNotifier(
    private val context: Context,
) : DailyReminderNotifier {

    override fun show(language: AppLanguage) {
        val copy = resolveDailyReminderNotificationCopy(
            language = language,
            systemLanguageTag = Locale.getDefault().toLanguageTag(),
        )
        ensureChannelExists(copy)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notificationBuilder = NotificationCompat.Builder(context, DAILY_REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle(copy.title)
            .setContentText(copy.body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)

        createLaunchPendingIntent()?.let { pendingIntent ->
            notificationBuilder.setContentIntent(pendingIntent)
        }

        NotificationManagerCompat.from(context).notify(
            DAILY_REMINDER_NOTIFICATION_ID,
            notificationBuilder.build(),
        )
    }

    private fun ensureChannelExists(copy: DailyReminderNotificationCopy) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            DAILY_REMINDER_CHANNEL_ID,
            copy.channelName,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = copy.channelDescription
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    private fun createLaunchPendingIntent(): PendingIntent? {
        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            } ?: return null

        return PendingIntent.getActivity(
            context,
            LAUNCH_APP_REQUEST_CODE,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
