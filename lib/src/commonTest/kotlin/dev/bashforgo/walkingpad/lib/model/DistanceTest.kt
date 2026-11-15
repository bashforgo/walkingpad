package dev.bashforgo.walkingpad.lib.model

import kotlin.test.Test
import kotlin.test.assertEquals

class DistanceTest {
    @Test
    fun `prints in meters`() {
        assertEquals("2100 m", Distance(210u).toString())
    }
}
