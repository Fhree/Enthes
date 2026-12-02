package com.enthes.presentation.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.enthes.presentation.dashboard.DashboardScreen
import com.enthes.presentation.dashboard.DashboardViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HistoryScreen(
    onAddCheckin: () -> Unit,
    onEditActivity: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = koinViewModel(),
) {
    DashboardScreen(
        onAddCheckin = onAddCheckin,
        onEditActivity = onEditActivity,
        modifier = modifier,
        viewModel = viewModel,
    )
}
