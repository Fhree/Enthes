package com.enthes.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.enthes.presentation.checkin.CheckinWizardScreen
import com.enthes.presentation.dashboard.TodayDashboardScreen
import com.enthes.presentation.history.HistoryScreen
import com.enthes.presentation.settings.SettingsScreen

internal val ENTHES_START_DESTINATION: Any = TodayDashboardRoute

@Composable
fun EnthesNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = ENTHES_START_DESTINATION,
        modifier = modifier,
    ) {
        composable<TodayDashboardRoute> {
            TodayDashboardScreen(
                onAddCheckin = { navController.navigate(CheckinWizardRoute()) },
                onEditActivity = { activityId ->
                    navController.navigate(CheckinWizardRoute(activityId = activityId))
                },
            )
        }
        composable<HistoryRoute> {
            HistoryScreen(
                onAddCheckin = { navController.navigate(CheckinWizardRoute()) },
                onEditActivity = { activityId ->
                    navController.navigate(CheckinWizardRoute(activityId = activityId))
                },
            )
        }
        composable<ReportsRoute> {
            ReportsPlaceholderScreen()
        }
        composable<SettingsRoute> {
            SettingsScreen()
        }
        composable<CheckinWizardRoute> { backStackEntry ->
            val (activityId) = backStackEntry.toRoute<CheckinWizardRoute>()
            CheckinWizardScreen(
                activityId = activityId,
                onNavigateBack = { navController.navigateUp() },
            )
        }
    }
}
