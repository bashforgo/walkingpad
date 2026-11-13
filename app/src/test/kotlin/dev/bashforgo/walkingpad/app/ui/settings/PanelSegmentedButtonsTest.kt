package dev.bashforgo.walkingpad.app.ui.settings

import dev.bashforgo.walkingpad.lib.model.PanelReadout
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PanelSegmentedButtonsTest {
    @Test
    fun `turns off a readout with others in the panel`() {
        val panel = setOf(PanelReadout.SPEED, PanelReadout.DISTANCE)

        assertTrue(canToggle(panel, PanelReadout.SPEED))
    }

    @Test
    fun `turns on a readout missing from the panel`() {
        assertTrue(canToggle(setOf(PanelReadout.SPEED), PanelReadout.STEPS))
    }

    @Test
    fun `keeps the last readout in the panel`() {
        assertFalse(canToggle(setOf(PanelReadout.SPEED), PanelReadout.SPEED))
    }

    @Test
    fun `toggles nothing before the panel is read`() {
        assertFalse(canToggle(null, PanelReadout.SPEED))
    }
}
