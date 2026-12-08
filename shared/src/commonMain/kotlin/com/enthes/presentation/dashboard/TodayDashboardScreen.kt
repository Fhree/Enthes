package com.enthes.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enthes.domain.dashboard.DailyPulsePoint
import com.enthes.domain.dashboard.PainZoneCount
import com.enthes.domain.dashboard.TodayDashboardSummary
import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.PainZone
import com.enthes.presentation.dashboard.components.Last7DaysPulseCard
import com.enthes.presentation.dashboard.components.RecentPainZonesCard
import com.enthes.presentation.dashboard.components.TodayHeroCard
import com.enthes.presentation.theme.EnthesTheme
import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.nav_tab_today
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TodayDashboardScreen(
    onAddCheckin: () -> Unit,
    onEditActivity: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayDashboardViewModel = koinViewModel(),
) {
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TodayDashboardContent(
        state = uiState,
        onAddCheckin = onAddCheckin,
        onEditActivity = onEditActivity,
        modifier = modifier,
    )
}

@Composable
fun TodayDashboardContent(
    state: TodayDashboardUiState,
    onAddCheckin: () -> Unit,
    onEditActivity: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.nav_tab_today)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { paddingValues ->
        when (state) {
            TodayDashboardUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is TodayDashboardUiState.Ready -> {
                TodayDashboardReadyBody(
                    summary = state.summary,
                    onAddCheckin = onAddCheckin,
                    onEditActivity = onEditActivity,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                )
            }
        }
    }
}

@Composable
private fun TodayDashboardReadyBody(
    summary: TodayDashboardSummary,
    onAddCheckin: () -> Unit,
    onEditActivity: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = formatTodayHeaderDate(summary.todayDate),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth(),
        )

        TodayHeroCard(
            todayActivity = summary.todayActivity,
            onAddCheckin = onAddCheckin,
            onEditActivity = onEditActivity,
        )

        Last7DaysPulseCard(
            last7Days = summary.last7Days,
            todayDate = summary.todayDate,
        )

        RecentPainZonesCard(
            recentPainZones = summary.recentPainZones,
        )
    }
}

private val PREVIEW_TODAY_DATE = LocalDate(2026, 12, 8)

private val PREVIEW_PENDING_SUMMARY = TodayDashboardSummary(
    todayDate = PREVIEW_TODAY_DATE,
    todayActivity = null,
    last7Days = listOf(
        DailyPulsePoint(LocalDate(2026, 12, 2), painLevel = 3, fatigueLevel = 2, hasActiveFlare = false),
        DailyPulsePoint(LocalDate(2026, 12, 3), painLevel = 5, fatigueLevel = 4, hasActiveFlare = false),
        DailyPulsePoint(LocalDate(2026, 12, 4), painLevel = null, fatigueLevel = null, hasActiveFlare = false),
        DailyPulsePoint(LocalDate(2026, 12, 5), painLevel = 8, fatigueLevel = 7, hasActiveFlare = true),
        DailyPulsePoint(LocalDate(2026, 12, 6), painLevel = 0, fatigueLevel = 1, hasActiveFlare = false),
        DailyPulsePoint(LocalDate(2026, 12, 7), painLevel = 4, fatigueLevel = 4, hasActiveFlare = false),
        DailyPulsePoint(LocalDate(2026, 12, 8), painLevel = null, fatigueLevel = null, hasActiveFlare = false),
    ),
    recentPainZones = listOf(
        PainZoneCount(PainZone.LUMBAR, daysCount = 3),
        PainZoneCount(PainZone.FEET_HEELS, daysCount = 2),
        PainZoneCount(PainZone.KNEES, daysCount = 1),
    ),
)

private val PREVIEW_COMPLETED_SUMMARY = TodayDashboardSummary(
    todayDate = PREVIEW_TODAY_DATE,
    todayActivity = DiseaseActivity(
        id = "preview-today",
        entryDate = PREVIEW_TODAY_DATE,
        morningStiffnessMinutes = 45,
        globalPainLevel = 6,
        fatigueLevel = 4,
        hasActiveFlare = true,
        createdAt = 1710000000000L,
        painZones = setOf(PainZone.LUMBAR, PainZone.CERVICAL),
    ),
    last7Days = listOf(
        DailyPulsePoint(LocalDate(2026, 12, 2), painLevel = 2, fatigueLevel = 2, hasActiveFlare = false),
        DailyPulsePoint(LocalDate(2026, 12, 3), painLevel = null, fatigueLevel = null, hasActiveFlare = false),
        DailyPulsePoint(LocalDate(2026, 12, 4), painLevel = 4, fatigueLevel = 3, hasActiveFlare = false),
        DailyPulsePoint(LocalDate(2026, 12, 5), painLevel = 7, fatigueLevel = 6, hasActiveFlare = true),
        DailyPulsePoint(LocalDate(2026, 12, 6), painLevel = 3, fatigueLevel = 3, hasActiveFlare = false),
        DailyPulsePoint(LocalDate(2026, 12, 7), painLevel = 5, fatigueLevel = 4, hasActiveFlare = false),
        DailyPulsePoint(LocalDate(2026, 12, 8), painLevel = 6, fatigueLevel = 4, hasActiveFlare = true),
    ),
    recentPainZones = listOf(
        PainZoneCount(PainZone.LUMBAR, daysCount = 4),
        PainZoneCount(PainZone.CERVICAL, daysCount = 2),
        PainZoneCount(PainZone.HANDS, daysCount = 1),
    ),
)

@Preview
@Composable
private fun TodayDashboardPendingLightPreview() {
    EnthesTheme(darkTheme = false) {
        TodayDashboardContent(
            state = TodayDashboardUiState.Ready(PREVIEW_PENDING_SUMMARY),
            onAddCheckin = {},
            onEditActivity = {},
        )
    }
}

@Preview
@Composable
private fun TodayDashboardPendingDarkPreview() {
    EnthesTheme(darkTheme = true) {
        TodayDashboardContent(
            state = TodayDashboardUiState.Ready(PREVIEW_PENDING_SUMMARY),
            onAddCheckin = {},
            onEditActivity = {},
        )
    }
}

@Preview
@Composable
private fun TodayDashboardCompletedLightPreview() {
    EnthesTheme(darkTheme = false) {
        TodayDashboardContent(
            state = TodayDashboardUiState.Ready(PREVIEW_COMPLETED_SUMMARY),
            onAddCheckin = {},
            onEditActivity = {},
        )
    }
}

@Preview
@Composable
private fun TodayDashboardCompletedDarkPreview() {
    EnthesTheme(darkTheme = true) {
        TodayDashboardContent(
            state = TodayDashboardUiState.Ready(PREVIEW_COMPLETED_SUMMARY),
            onAddCheckin = {},
            onEditActivity = {},
        )
    }
}
