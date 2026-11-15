package dev.bashforgo.walkingpad.app.units

import dev.bashforgo.walkingpad.lib.model.Energy as TreadmillEnergy
import kotlin.test.Test
import kotlin.test.assertEquals

class EnergyTest {
    @Test
    fun `takes the treadmill's hundredths of a kcal`() {
        assertEquals(Energy(2.02), Energy.fromTreadmillEnergy(TreadmillEnergy(202u)))
    }
}
