package dev.bashforgo.walkingpad.lib.model

import kotlin.test.Test
import kotlin.test.assertEquals

class PanelReadoutTest {
    @Test
    fun `decodes panel readouts`() {
        assertEquals(
            setOf(PanelReadout.DURATION, PanelReadout.SPEED, PanelReadout.DISTANCE),
            PanelReadout.fromBitmask(0b00111u),
        )
    }

    @Test
    fun `steps come before calories`() {
        assertEquals(
            setOf(PanelReadout.DURATION, PanelReadout.DISTANCE, PanelReadout.STEPS),
            PanelReadout.fromBitmask(0b01011u),
        )
    }

    @Test
    fun `decodes all panel readouts`() {
        assertEquals(PanelReadout.entries.toSet(), PanelReadout.fromBitmask(0b11111u))
    }
}
