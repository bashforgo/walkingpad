package dev.bashforgo.walkingpad.lib.model

import kotlin.test.Test
import kotlin.test.assertEquals

class SpeedTest {
    @Test
    fun `rounds to tenths`() {
        assertEquals(21, Speed(2.1000000000000005).tenths)
    }

    @Test
    fun `builds from tenths`() {
        assertEquals(Speed(3.5), Speed.ofTenths(35))
    }

    @Test
    fun `negative tenths stay negative`() {
        assertEquals(Speed(-0.5), Speed.ofTenths(-5))
    }

    @Test
    fun `is in mph in imperial`() {
        assertEquals(2.5, Speed(4.0234).valueIn(UnitSystem.IMPERIAL), absoluteTolerance = 0.0001)
    }

    @Test
    fun `is in kmh in metric`() {
        assertEquals(4.0, Speed(4.0).valueIn(UnitSystem.METRIC))
    }

    @Test
    fun `is in tenths of a mph in imperial`() {
        assertEquals(25, Speed(4.0).tenthsIn(UnitSystem.IMPERIAL))
    }

    @Test
    fun `builds from tenths of a mph rounded to tenths of a kmh`() {
        assertEquals(Speed(4.0), Speed.ofTenths(25, UnitSystem.IMPERIAL))
    }
}
