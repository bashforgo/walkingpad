package dev.bashforgo.walkingpad.lib.model

import kotlin.test.Test
import kotlin.test.assertEquals

class PanelReadoutTest {
    @Test
    fun decodesPanelReadouts() {
        assertEquals(
            setOf(PanelReadout.TIME, PanelReadout.SPEED, PanelReadout.DISTANCE),
            PanelReadout.fromBitmask(0b00111u)
        )
    }

    @Test
    fun decodesAllPanelReadouts() {
        assertEquals(PanelReadout.entries.toSet(), PanelReadout.fromBitmask(0b11111u))
    }
}
