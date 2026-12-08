package com.enthes.presentation.dashboard

import com.enthes.domain.dashboard.TodayDashboardSummary

sealed interface TodayDashboardUiState {
    data object Loading : TodayDashboardUiState
    data class Ready(
        val summary: TodayDashboardSummary,
    ) : TodayDashboardUiState
}
