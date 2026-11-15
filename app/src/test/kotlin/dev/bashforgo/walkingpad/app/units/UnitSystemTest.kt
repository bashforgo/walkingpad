package dev.bashforgo.walkingpad.app.units

import dev.bashforgo.walkingpad.lib.model.UnitSystem as TreadmillUnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals

class UnitSystemTest {
    @Test
    fun `takes the panel's imperial`() {
        assertEquals(
            UnitSystem.IMPERIAL,
            UnitSystem.fromTreadmillUnitSystem(TreadmillUnitSystem.IMPERIAL),
        )
    }

    @Test
    fun `shows an unknown unit system as metric`() {
        assertEquals(
            UnitSystem.METRIC,
            UnitSystem.fromTreadmillUnitSystem(TreadmillUnitSystem.UNKNOWN),
        )
    }

    @Test
    fun `writes imperial as the panel's imperial`() {
        assertEquals(TreadmillUnitSystem.IMPERIAL, UnitSystem.IMPERIAL.toTreadmillUnitSystem())
    }

    @Test
    fun `writes metric as the panel's metric`() {
        assertEquals(TreadmillUnitSystem.METRIC, UnitSystem.METRIC.toTreadmillUnitSystem())
    }

    @Test
    fun `shows a step in inches in imperial`() {
        assertEquals(25.0, UnitSystem.IMPERIAL.stepLengthValueOf(0.635), absoluteTolerance = 0.0001)
    }

    @Test
    fun `takes a distance typed in miles`() {
        assertEquals(Distance(8047u), UnitSystem.IMPERIAL.distanceOf(5.0))
    }
}
