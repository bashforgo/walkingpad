package dev.bashforgo.walkingpad.app.ui.treadmill

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReadoutLayoutTest {
    @Test
    fun `the headline isn't a small readout too`() {
        assertFailsWith<IllegalArgumentException> {
            ReadoutLayout(Readout.SPEED, listOf(Readout.SPEED))
        }
    }

    @Test
    fun `the default shows every readout`() {
        val defaultReadouts = listOf(ReadoutLayout.DEFAULT.headline) +
            ReadoutLayout.DEFAULT.smallReadouts
        assertEquals(Readout.entries.toSet(), defaultReadouts.toSet())
    }

    @Test
    fun `a small readout shows once`() {
        assertFailsWith<IllegalArgumentException> {
            ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.STEPS))
        }
    }
}
