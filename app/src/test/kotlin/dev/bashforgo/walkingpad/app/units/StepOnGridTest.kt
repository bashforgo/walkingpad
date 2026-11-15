package dev.bashforgo.walkingpad.app.units

import kotlin.test.Test
import kotlin.test.assertEquals

class StepOnGridTest {
    @Test
    fun `steps by tenths of a kmh`() {
        assertEquals(Speed(3.8), stepOnGrid(Speed(3.5), 3, 1, UnitSystem.METRIC))
    }

    @Test
    fun `steps from a speed off the grid`() {
        val offTheGrid = Speed(2.1000000000000005)

        assertEquals(Speed(2.2), stepOnGrid(offTheGrid, 1, 1, UnitSystem.METRIC))
    }

    @Test
    fun `taps up to the next half kmh`() {
        assertEquals(Speed(3.5), stepOnGrid(Speed(3.3), 1, 5, UnitSystem.METRIC))
    }

    @Test
    fun `taps down to the next half kmh`() {
        assertEquals(Speed(3.0), stepOnGrid(Speed(3.3), -1, 5, UnitSystem.METRIC))
    }

    @Test
    fun `taps a full step from a half kmh`() {
        assertEquals(Speed(4.0), stepOnGrid(Speed(3.5), 1, 5, UnitSystem.METRIC))
    }

    /** 4.0 km/h is 2.49 mph. */
    @Test
    fun `taps onto a half mph in imperial`() {
        assertEquals(Speed.fromMph(3.0), stepOnGrid(Speed(4.0), 1, 5, UnitSystem.IMPERIAL))
    }

    /** 4.0 km/h, sent for 2.5 mph, is 2.49 mph: floored, it would step back onto 2.5. */
    @Test
    fun `steps by tenths of a mph from a speed on the mph grid`() {
        assertEquals(Speed.fromMph(2.6), stepOnGrid(Speed(4.0), 1, 1, UnitSystem.IMPERIAL))
    }

    @Test
    fun `never steps below 0`() {
        assertEquals(Speed(0.0), stepOnGrid(Speed(0.0), -1, 5, UnitSystem.METRIC))
    }
}
