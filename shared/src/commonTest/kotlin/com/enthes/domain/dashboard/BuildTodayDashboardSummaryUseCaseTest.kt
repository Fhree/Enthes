package com.enthes.domain.dashboard

import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.PainZone
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BuildTodayDashboardSummaryUseCaseTest {

    private val useCase = BuildTodayDashboardSummaryUseCase()

    @Test
    fun emptyHistoryBuildsSevenChronologicalNullSlots() {
        val today = LocalDate(2026, 12, 8)

        val summary = useCase(activities = emptyList(), today = today)

        assertEquals(today, summary.todayDate)
        assertNull(summary.todayActivity)
        assertEquals(emptyList(), summary.recentPainZones)
        assertEquals(
            listOf(
                DailyPulsePoint(LocalDate(2026, 12, 2), null, null, false),
                DailyPulsePoint(LocalDate(2026, 12, 3), null, null, false),
                DailyPulsePoint(LocalDate(2026, 12, 4), null, null, false),
                DailyPulsePoint(LocalDate(2026, 12, 5), null, null, false),
                DailyPulsePoint(LocalDate(2026, 12, 6), null, null, false),
                DailyPulsePoint(LocalDate(2026, 12, 7), null, null, false),
                DailyPulsePoint(LocalDate(2026, 12, 8), null, null, false),
            ),
            summary.last7Days,
        )
    }

    @Test
    fun distinguishesTodayCompletedVsPending() {
        val today = LocalDate(2026, 12, 8)
        val yesterdayActivity = activity(
            id = "yesterday",
            date = LocalDate(2026, 12, 7),
            pain = 6,
            fatigue = 5,
            flare = true,
            painZones = setOf(PainZone.LUMBAR),
        )
        val todayActivity = activity(
            id = "today",
            date = today,
            pain = 3,
            fatigue = 2,
            flare = false,
            painZones = setOf(PainZone.CERVICAL),
        )

        val pendingSummary = useCase(activities = listOf(yesterdayActivity), today = today)
        assertNull(pendingSummary.todayActivity)
        assertEquals(
            DailyPulsePoint(today, null, null, false),
            pendingSummary.last7Days.last(),
        )

        val completedSummary = useCase(
            activities = listOf(yesterdayActivity, todayActivity),
            today = today,
        )
        assertEquals(todayActivity, completedSummary.todayActivity)
        assertEquals(
            DailyPulsePoint(today, painLevel = 3, fatigueLevel = 2, hasActiveFlare = false),
            completedSummary.last7Days.last(),
        )
    }

    @Test
    fun representsGapsHonestlyAcrossMonthBoundaryInChronologicalOrder() {
        val today = LocalDate(2026, 3, 2)
        val activities = listOf(
            activity(
                id = "day-today",
                date = LocalDate(2026, 3, 2),
                pain = 2,
                fatigue = 3,
                flare = false,
            ),
            activity(
                id = "day-start",
                date = LocalDate(2026, 2, 24),
                pain = 8,
                fatigue = 7,
                flare = true,
            ),
            activity(
                id = "day-mid",
                date = LocalDate(2026, 2, 27),
                pain = 5,
                fatigue = 4,
                flare = false,
            ),
        )

        val summary = useCase(activities = activities, today = today)

        assertEquals(
            listOf(
                DailyPulsePoint(LocalDate(2026, 2, 24), painLevel = 8, fatigueLevel = 7, hasActiveFlare = true),
                DailyPulsePoint(LocalDate(2026, 2, 25), painLevel = null, fatigueLevel = null, hasActiveFlare = false),
                DailyPulsePoint(LocalDate(2026, 2, 26), painLevel = null, fatigueLevel = null, hasActiveFlare = false),
                DailyPulsePoint(LocalDate(2026, 2, 27), painLevel = 5, fatigueLevel = 4, hasActiveFlare = false),
                DailyPulsePoint(LocalDate(2026, 2, 28), painLevel = null, fatigueLevel = null, hasActiveFlare = false),
                DailyPulsePoint(LocalDate(2026, 3, 1), painLevel = null, fatigueLevel = null, hasActiveFlare = false),
                DailyPulsePoint(LocalDate(2026, 3, 2), painLevel = 2, fatigueLevel = 3, hasActiveFlare = false),
            ),
            summary.last7Days,
        )
    }

    @Test
    fun excludesEntriesOlderThanSevenDaysAndFutureEntriesFromPulseAndZones() {
        val today = LocalDate(2026, 12, 8)
        val tooOld = activity(
            id = "too-old",
            date = LocalDate(2026, 12, 1),
            pain = 9,
            fatigue = 9,
            flare = true,
            painZones = setOf(PainZone.HANDS, PainZone.FEET_HEELS),
        )
        val oldestIncluded = activity(
            id = "oldest-included",
            date = LocalDate(2026, 12, 2),
            pain = 4,
            fatigue = 5,
            flare = false,
            painZones = setOf(PainZone.KNEES),
        )
        val future = activity(
            id = "future",
            date = LocalDate(2026, 12, 9),
            pain = 10,
            fatigue = 10,
            flare = true,
            painZones = setOf(PainZone.SHOULDERS_ELBOWS),
        )

        val summary = useCase(activities = listOf(tooOld, oldestIncluded, future), today = today)

        assertEquals(7, summary.last7Days.size)
        assertEquals(LocalDate(2026, 12, 2), summary.last7Days.first().date)
        assertEquals(4, summary.last7Days.first().painLevel)
        assertEquals(LocalDate(2026, 12, 8), summary.last7Days.last().date)
        assertNull(summary.last7Days.last().painLevel)
        assertEquals(
            listOf(PainZoneCount(zone = PainZone.KNEES, daysCount = 1)),
            summary.recentPainZones,
        )
    }

    @Test
    fun recentPainZonesSortsByDaysCountDescThenZoneOrdinalAsc() {
        val today = LocalDate(2026, 12, 8)
        val activities = listOf(
            activity(
                id = "d1",
                date = LocalDate(2026, 12, 2),
                pain = 6,
                fatigue = 5,
                flare = true,
                painZones = setOf(PainZone.SHOULDERS_ELBOWS, PainZone.HANDS, PainZone.KNEES),
            ),
            activity(
                id = "d2",
                date = LocalDate(2026, 12, 4),
                pain = 5,
                fatigue = 4,
                flare = false,
                painZones = setOf(PainZone.SHOULDERS_ELBOWS, PainZone.LUMBAR, PainZone.KNEES),
            ),
            activity(
                id = "d3",
                date = LocalDate(2026, 12, 6),
                pain = 7,
                fatigue = 6,
                flare = true,
                painZones = setOf(PainZone.KNEES, PainZone.LUMBAR, PainZone.CERVICAL),
            ),
            activity(
                id = "d4",
                date = LocalDate(2026, 12, 8),
                pain = 4,
                fatigue = 3,
                flare = false,
                painZones = setOf(PainZone.FEET_HEELS),
            ),
        )

        val summary = useCase(activities = activities, today = today)

        assertEquals(
            listOf(
                PainZoneCount(zone = PainZone.KNEES, daysCount = 3),
                PainZoneCount(zone = PainZone.LUMBAR, daysCount = 2),
                PainZoneCount(zone = PainZone.SHOULDERS_ELBOWS, daysCount = 2),
                PainZoneCount(zone = PainZone.CERVICAL, daysCount = 1),
                PainZoneCount(zone = PainZone.HANDS, daysCount = 1),
                PainZoneCount(zone = PainZone.FEET_HEELS, daysCount = 1),
            ),
            summary.recentPainZones,
        )
    }

    private fun activity(
        id: String,
        date: LocalDate,
        pain: Int,
        fatigue: Int,
        flare: Boolean,
        painZones: Set<PainZone> = emptySet(),
    ): DiseaseActivity = DiseaseActivity(
        id = id,
        entryDate = date,
        morningStiffnessMinutes = 30,
        globalPainLevel = pain,
        fatigueLevel = fatigue,
        hasActiveFlare = flare,
        createdAt = 1710000000000L,
        painZones = painZones,
    )
}
