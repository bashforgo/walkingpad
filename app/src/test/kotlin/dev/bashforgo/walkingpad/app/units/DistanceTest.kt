package dev.bashforgo.walkingpad.app.units

import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DistanceTest {
    @Test
    fun `takes the treadmill's tens of meters`() {
        assertEquals(Distance(1340u), Distance.fromTreadmillDistance(TreadmillDistance(134u)))
    }

    @Test
    fun `is in km`() {
        assertEquals(1.34, Distance(1340u).kilometers)
    }

    @Test
    fun `is in miles`() {
        assertEquals(1.0, Distance(1609u).miles, absoluteTolerance = 0.001)
    }

    @Test
    fun `builds from km, rounded to whole meters`() {
        assertEquals(Distance(4300u), Distance.fromKilometers(4.3))
    }

    @Test
    fun `builds from miles, rounded to whole meters`() {
        assertEquals(Distance(805u), Distance.fromMiles(0.5))
    }

    @Test
    fun `fails below 0`() {
        assertFailsWith<IllegalArgumentException> { Distance.fromKilometers(-0.1) }
    }
}
