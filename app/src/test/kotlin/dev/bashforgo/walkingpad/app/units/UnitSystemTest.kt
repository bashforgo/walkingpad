package dev.bashforgo.walkingpad.app.units

import dev.bashforgo.walkingpad.lib.model.UnitSystem as TreadmillUnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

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

    @Test
    fun `gives the pace over a kilometer in metric`() {
        assertEquals(10.minutes, UnitSystem.METRIC.paceOf(Speed(6.0)))
    }

    @Test
    fun `gives the pace over a mile in imperial`() {
        assertEquals(20.minutes, UnitSystem.IMPERIAL.paceOf(Speed.fromMph(3.0)))
    }

    @Test
    fun `gives no pace at a speed of zero`() {
        assertNull(UnitSystem.METRIC.paceOf(Speed(0.0)))
    }
}
