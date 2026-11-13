package dev.bashforgo.walkingpad.lib.model

import kotlin.test.Test
import kotlin.test.assertEquals

class DistanceTest {
    @Test
    fun `is in miles in imperial`() {
        assertEquals(1.0, Distance(1609u).valueIn(UnitSystem.IMPERIAL), absoluteTolerance = 0.001)
    }

    @Test
    fun `is in km in metric`() {
        assertEquals(1.34, Distance(1340u).valueIn(UnitSystem.METRIC))
    }
}
