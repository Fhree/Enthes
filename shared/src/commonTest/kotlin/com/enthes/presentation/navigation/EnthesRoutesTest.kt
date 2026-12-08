package com.enthes.presentation.navigation

import androidx.navigation.NavDestination
import androidx.navigation.NavDestinationBuilder
import androidx.navigation.Navigator
import kotlinx.serialization.json.Json
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class TestNavigator : Navigator<NavDestination>("test") {
    override fun createDestination(): NavDestination = NavDestination("test")
}

class EnthesRoutesTest {

    private val testNavigator = TestNavigator()

    @Test
    fun todayDashboardRouteSerializesAndDeserializes() {
        val encoded = Json.encodeToString(TodayDashboardRoute)
        val decoded = Json.decodeFromString<TodayDashboardRoute>(encoded)

        assertEquals(TodayDashboardRoute, decoded)
    }

    @Test
    fun historyRouteSerializesAndDeserializes() {
        val encoded = Json.encodeToString(HistoryRoute)
        val decoded = Json.decodeFromString<HistoryRoute>(encoded)

        assertEquals(HistoryRoute, decoded)
    }

    @Test
    fun reportsRouteSerializesAndDeserializes() {
        val encoded = Json.encodeToString(ReportsRoute)
        val decoded = Json.decodeFromString<ReportsRoute>(encoded)

        assertEquals(ReportsRoute, decoded)
    }

    @Test
    fun settingsRouteSerializesAndDeserializes() {
        val encoded = Json.encodeToString(SettingsRoute)
        val decoded = Json.decodeFromString<SettingsRoute>(encoded)

        assertEquals(SettingsRoute, decoded)
    }

    @Test
    fun checkinWizardRouteDefaultsToNullActivityId() {
        val route = CheckinWizardRoute()

        assertNull(route.activityId)

        val encoded = Json.encodeToString(route)
        val decoded = Json.decodeFromString<CheckinWizardRoute>(encoded)

        assertEquals(route, decoded)
    }

    @Test
    fun checkinWizardRoutePreservesActivityIdAcrossSerialization() {
        val route = CheckinWizardRoute(activityId = "activity-123")

        val encoded = Json.encodeToString(route)
        val decoded = Json.decodeFromString<CheckinWizardRoute>(encoded)

        assertEquals(route, decoded)
        assertEquals("activity-123", decoded.activityId)
    }

    @Test
    fun topLevelDestinationsExposeAllFourTabsInExpectedOrder() {
        val routes = EnthesTopLevelDestination.entries.map { it.route }

        assertEquals(
            listOf<Any>(
                TodayDashboardRoute,
                HistoryRoute,
                ReportsRoute,
                SettingsRoute,
            ),
            routes,
        )
    }

    @Test
    fun startDestinationIsTodayDashboardRoute() {
        assertEquals(TodayDashboardRoute, ENTHES_START_DESTINATION)
    }

    @Test
    fun bottomBarVisibilityShowsOnTopLevelTabsAndHidesOnCheckinWizard() {
        assertTrue(shouldShowBottomBar(null))
        assertTrue(shouldShowBottomBar(destinationFor(TodayDashboardRoute::class)))
        assertTrue(shouldShowBottomBar(destinationFor(HistoryRoute::class)))
        assertTrue(shouldShowBottomBar(destinationFor(ReportsRoute::class)))
        assertTrue(shouldShowBottomBar(destinationFor(SettingsRoute::class)))
        assertFalse(shouldShowBottomBar(destinationFor(CheckinWizardRoute::class)))
    }

    private fun destinationFor(routeClass: KClass<*>): NavDestination =
        NavDestinationBuilder(
            navigator = testNavigator,
            route = routeClass,
            typeMap = emptyMap(),
        ).build()
}
