package dev.bashforgo.walkingpad.lib.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SpeedTest {
    @Test
    fun `prints in kmh`() {
        assertEquals("4.5 km/h", Speed(45u).toString())
    }

    @Test
    fun `compares by its tenths`() {
        assertTrue(Speed(45u) > Speed(40u))
    }
}
