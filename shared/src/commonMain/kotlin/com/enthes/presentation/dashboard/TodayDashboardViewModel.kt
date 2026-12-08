package com.enthes.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.enthes.domain.dashboard.BuildTodayDashboardSummaryUseCase
import com.enthes.domain.repository.DiseaseActivityRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class TodayDashboardViewModel(
    repository: DiseaseActivityRepository,
    private val buildTodayDashboardSummaryUseCase: BuildTodayDashboardSummaryUseCase,
    private val clock: Clock,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {

    val uiState: StateFlow<TodayDashboardUiState> = repository.getAllActivities()
        .map { activities ->
            val today = clock.todayIn(timeZone)
            TodayDashboardUiState.Ready(
                summary = buildTodayDashboardSummaryUseCase(
                    activities = activities,
                    today = today,
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TodayDashboardUiState.Loading,
        )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
