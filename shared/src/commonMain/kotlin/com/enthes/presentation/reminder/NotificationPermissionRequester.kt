package com.enthes.presentation.reminder

import androidx.compose.runtime.Composable

interface NotificationPermissionRequester {
    fun requestPermission()
}

@Composable
expect fun rememberNotificationPermissionRequester(
    onResult: (granted: Boolean) -> Unit,
): NotificationPermissionRequester
