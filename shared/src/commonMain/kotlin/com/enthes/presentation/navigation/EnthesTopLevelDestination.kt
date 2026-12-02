package com.enthes.presentation.navigation

import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.ic_nav_history
import enthes.shared.generated.resources.ic_nav_reports
import enthes.shared.generated.resources.ic_nav_settings
import enthes.shared.generated.resources.ic_nav_today
import enthes.shared.generated.resources.nav_tab_history
import enthes.shared.generated.resources.nav_tab_reports
import enthes.shared.generated.resources.nav_tab_settings
import enthes.shared.generated.resources.nav_tab_today
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

enum class EnthesTopLevelDestination(
    val route: Any,
    val labelRes: StringResource,
    val iconRes: DrawableResource,
) {
    TODAY(
        route = TodayDashboardRoute,
        labelRes = Res.string.nav_tab_today,
        iconRes = Res.drawable.ic_nav_today,
    ),
    HISTORY(
        route = HistoryRoute,
        labelRes = Res.string.nav_tab_history,
        iconRes = Res.drawable.ic_nav_history,
    ),
    REPORTS(
        route = ReportsRoute,
        labelRes = Res.string.nav_tab_reports,
        iconRes = Res.drawable.ic_nav_reports,
    ),
    SETTINGS(
        route = SettingsRoute,
        labelRes = Res.string.nav_tab_settings,
        iconRes = Res.drawable.ic_nav_settings,
    ),
}
