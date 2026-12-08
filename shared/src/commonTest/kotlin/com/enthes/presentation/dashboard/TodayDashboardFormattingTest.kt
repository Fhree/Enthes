package com.enthes.presentation.dashboard

import com.enthes.presentation.checkin.StiffnessOption
import kotlin.test.Test
import kotlin.test.assertEquals

class TodayDashboardFormattingTest {

    @Test
    fun mapsRepresentativeAndBoundaryMinutesToClinicalStiffnessRanges() {
        assertEquals(StiffnessOption.NONE, stiffnessOptionForMinutes(0))
        assertEquals(StiffnessOption.UNDER_30_MIN, stiffnessOptionForMinutes(1))
        assertEquals(StiffnessOption.UNDER_30_MIN, stiffnessOptionForMinutes(15))
        assertEquals(StiffnessOption.UNDER_30_MIN, stiffnessOptionForMinutes(29))
        assertEquals(StiffnessOption.THIRTY_TO_SIXTY_MIN, stiffnessOptionForMinutes(30))
        assertEquals(StiffnessOption.THIRTY_TO_SIXTY_MIN, stiffnessOptionForMinutes(45))
        assertEquals(StiffnessOption.THIRTY_TO_SIXTY_MIN, stiffnessOptionForMinutes(60))
        assertEquals(StiffnessOption.ONE_TO_TWO_HOURS, stiffnessOptionForMinutes(61))
        assertEquals(StiffnessOption.ONE_TO_TWO_HOURS, stiffnessOptionForMinutes(90))
        assertEquals(StiffnessOption.ONE_TO_TWO_HOURS, stiffnessOptionForMinutes(120))
        assertEquals(StiffnessOption.OVER_TWO_HOURS, stiffnessOptionForMinutes(121))
        assertEquals(StiffnessOption.OVER_TWO_HOURS, stiffnessOptionForMinutes(150))
    }
}
