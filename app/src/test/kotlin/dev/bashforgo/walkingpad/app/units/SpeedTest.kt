package dev.bashforgo.walkingpad.app.units

import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SpeedTest {
    @Test
    fun `is in mph`() {
        assertEquals(2.5, Speed(4.0234).mph, absoluteTolerance = 0.0001)
    }

    @Test
    fun `builds from mph`() {
        assertEquals(4.0234, Speed.fromMph(2.5).kmh, absoluteTolerance = 0.0001)
    }

    @Test
    fun `is sent rounded to tenths of a kmh`() {
        assertEquals(TreadmillSpeed(30u), Speed(2.96).toTreadmillSpeed())
    }

    /** 3.0 mph is 4.83 km/h. */
    @Test
    fun `is sent from the mph grid as the nearest tenth of a kmh`() {
        assertEquals(TreadmillSpeed(48u), Speed.fromMph(3.0).toTreadmillSpeed())
    }

    @Test
    fun `can't be sent below 0`() {
        assertFailsWith<IllegalArgumentException> { Speed(-0.1).toTreadmillSpeed() }
    }

    @Test
    fun `takes the treadmill's tenths of a kmh`() {
        assertEquals(Speed(3.5), Speed.fromTreadmillSpeed(TreadmillSpeed(35u)))
    }
}
