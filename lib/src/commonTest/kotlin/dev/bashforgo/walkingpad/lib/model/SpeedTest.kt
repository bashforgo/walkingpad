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
}
