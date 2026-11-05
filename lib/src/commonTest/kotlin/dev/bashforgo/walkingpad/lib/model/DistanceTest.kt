package dev.bashforgo.walkingpad.lib.model

import kotlin.test.Test
import kotlin.test.assertEquals

class DistanceTest {
    @Test
    fun isInMilesInImperial() {
        assertEquals(1.0, Distance(1609u).valueIn(UnitSystem.IMPERIAL), absoluteTolerance = 0.001)
    }

    @Test
    fun isInKmInMetric() {
        assertEquals(1.34, Distance(1340u).valueIn(UnitSystem.METRIC))
    }
}
