package com.enthes.presentation.navigation

import kotlinx.serialization.Serializable

@Serializable
data object TodayDashboardRoute

@Serializable
data object HistoryRoute

@Serializable
data object ReportsRoute

@Serializable
data object SettingsRoute

@Serializable
data class CheckinWizardRoute(
    val activityId: String? = null,
)
