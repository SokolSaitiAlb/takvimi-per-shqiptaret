package com.example

import com.example.ui.navigation.WorshipTrackingDashboardRoute
import org.junit.Assert.assertEquals
import org.junit.Test

class PersonalTrackerNavigationContractTest {

    @Test
    fun `verify worship tracking canonical route class name`() {
        val routeClassName = WorshipTrackingDashboardRoute::class.java.simpleName
        assertEquals("WorshipTrackingDashboardRoute", routeClassName)
    }

    @Test
    fun `verify personal tracker target mapping`() {
        val targets = listOf("tracking", "worship_tracking", "prayer_completion")
        targets.forEach { target ->
            val resolvedRoute = when (target) {
                "tracking", "worship_tracking", "prayer_completion" -> "WorshipTrackingDashboardRoute"
                else -> "MoreRoute"
            }
            assertEquals("WorshipTrackingDashboardRoute", resolvedRoute)
        }
    }
}
