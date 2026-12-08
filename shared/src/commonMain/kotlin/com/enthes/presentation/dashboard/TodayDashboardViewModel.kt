package com.enthes.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.enthes.domain.dashboard.BuildTodayDashboardSummaryUseCase
import com.enthes.domain.repository.DiseaseActivityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class TodayDashboardViewModel(
    repository: DiseaseActivityRepository,
    private val buildTodayDashboardSummaryUseCase: BuildTodayDashboardSummaryUseCase,
    private val clock: Clock,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0L)

    val uiState: StateFlow<TodayDashboardUiState> = combine(
        repository.getAllActivities(),
        refreshTrigger,
    ) { activities, _ ->
        val today = clock.todayIn(timeZoneProvider())
        TodayDashboardUiState.Ready(
            summary = buildTodayDashboardSummaryUseCase(
                activities = activities,
                today = today,
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TodayDashboardUiState.Loading,
    )

    fun refreshToday() {
        refreshTrigger.update { it + 1L }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
