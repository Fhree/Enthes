package com.enthes.domain.dashboard

import com.enthes.domain.model.DiseaseActivity
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

class BuildTodayDashboardSummaryUseCase {

    operator fun invoke(
        activities: List<DiseaseActivity>,
        today: LocalDate,
    ): TodayDashboardSummary {
        val windowStart = today.minus(WINDOW_START_OFFSET_DAYS, DateTimeUnit.DAY)
        val activitiesInWindowByDate = activities
            .asSequence()
            .filter { it.entryDate in windowStart..today }
            .associateBy { it.entryDate }

        val last7Days = (0 until PULSE_WINDOW_DAYS).map { dayOffset ->
            val date = windowStart.plus(dayOffset, DateTimeUnit.DAY)
            val activity = activitiesInWindowByDate[date]
            DailyPulsePoint(
                date = date,
                painLevel = activity?.globalPainLevel,
                fatigueLevel = activity?.fatigueLevel,
                hasActiveFlare = activity?.hasActiveFlare ?: false,
            )
        }

        val recentPainZones = activitiesInWindowByDate.values
            .asSequence()
            .flatMap { it.painZones.asSequence() }
            .groupingBy { it }
            .eachCount()
            .map { (zone, daysCount) ->
                PainZoneCount(
                    zone = zone,
                    daysCount = daysCount,
                )
            }
            .sortedWith(
                compareByDescending<PainZoneCount> { it.daysCount }
                    .thenBy { it.zone.ordinal },
            )

        return TodayDashboardSummary(
            todayDate = today,
            todayActivity = activitiesInWindowByDate[today],
            last7Days = last7Days,
            recentPainZones = recentPainZones,
        )
    }

    private companion object {
        const val PULSE_WINDOW_DAYS = 7
        const val WINDOW_START_OFFSET_DAYS = PULSE_WINDOW_DAYS - 1
    }
}
