package dev.bashforgo.walkingpad.lib.model

import kotlin.test.Test
import kotlin.test.assertEquals

class EnergyTest {
    @Test
    fun `prints in kcal`() {
        assertEquals("2.02 kcal", Energy(202u).toString())
    }
}
