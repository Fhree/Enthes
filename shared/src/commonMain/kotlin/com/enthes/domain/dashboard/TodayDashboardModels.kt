package com.enthes.domain.dashboard

import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.PainZone
import kotlinx.datetime.LocalDate

data class DailyPulsePoint(
    val date: LocalDate,
    val painLevel: Int?,
    val fatigueLevel: Int?,
    val hasActiveFlare: Boolean,
)

data class PainZoneCount(
    val zone: PainZone,
    val daysCount: Int,
)

data class TodayDashboardSummary(
    val todayDate: LocalDate,
    val todayActivity: DiseaseActivity?,
    val last7Days: List<DailyPulsePoint>,
    val recentPainZones: List<PainZoneCount>,
)
