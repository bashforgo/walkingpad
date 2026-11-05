package dev.bashforgo.walkingpad.lib.model

import kotlin.test.Test
import kotlin.test.assertEquals

class SpeedTest {
    @Test
    fun roundsToTenths() {
        assertEquals(21, Speed(2.1000000000000005).tenths)
    }

    @Test
    fun buildsFromTenths() {
        assertEquals(Speed(3.5), Speed.ofTenths(35))
    }

    @Test
    fun negativeTenthsStayNegative() {
        assertEquals(Speed(-0.5), Speed.ofTenths(-5))
    }

    @Test
    fun isInMphInImperial() {
        assertEquals(2.5, Speed(4.0234).valueIn(UnitSystem.IMPERIAL), absoluteTolerance = 0.0001)
    }

    @Test
    fun isInKmhInMetric() {
        assertEquals(4.0, Speed(4.0).valueIn(UnitSystem.METRIC))
    }

    @Test
    fun isInTenthsOfAMphInImperial() {
        assertEquals(25, Speed(4.0).tenthsIn(UnitSystem.IMPERIAL))
    }

    @Test
    fun buildsFromTenthsOfAMphRoundedToTenthsOfAKmh() {
        assertEquals(Speed(4.0), Speed.ofTenths(25, UnitSystem.IMPERIAL))
    }
}
