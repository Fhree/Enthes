package com.enthes.presentation.reminder

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun rememberNotificationPermissionRequester(
    onResult: (granted: Boolean) -> Unit,
): NotificationPermissionRequester {
    val currentOnResult by rememberUpdatedState(onResult)

    return remember {
        object : NotificationPermissionRequester {
            override fun requestPermission() {
                val options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound
                UNUserNotificationCenter.currentNotificationCenter()
                    .requestAuthorizationWithOptions(options) { granted, _ ->
                        dispatch_async(dispatch_get_main_queue()) {
                            currentOnResult(granted)
                        }
                    }
            }
        }
    }
}
