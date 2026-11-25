package dev.bashforgo.walkingpad.app.ui.treadmill

import kotlin.test.Test
import kotlin.test.assertContains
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

    @Test
    fun `the hidden readouts are the rest, in the readouts' order`() {
        val readoutLayout = ReadoutLayout(Readout.STEPS, listOf(Readout.SPEED))

        val expected = listOf(
            Readout.PACE,
            Readout.DURATION,
            Readout.CURRENT_BOUT,
            Readout.DISTANCE,
            Readout.CALORIES,
        )
        assertEquals(expected, readoutLayout.hiddenReadouts)
    }

    @Test
    fun `hiding a small readout moves it to the hidden ones`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.PACE))

        val withoutSteps = readoutLayout.hide(Readout.STEPS)

        assertEquals(ReadoutLayout(Readout.SPEED, listOf(Readout.PACE)), withoutSteps)
        assertContains(withoutSteps.hiddenReadouts, Readout.STEPS)
    }

    @Test
    fun `the headline can't be hidden`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS))

        assertEquals(readoutLayout, readoutLayout.hide(Readout.SPEED))
    }

    @Test
    fun `showing a hidden readout puts it at the end of the small ones`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS))

        val withPace = readoutLayout.show(Readout.PACE)

        assertEquals(ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.PACE)), withPace)
    }

    @Test
    fun `showing a readout already shown changes nothing`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS))

        assertEquals(readoutLayout, readoutLayout.show(Readout.STEPS))
        assertEquals(readoutLayout, readoutLayout.show(Readout.SPEED))
    }

    @Test
    fun `moving a small readout puts it at that place`() {
        val readoutLayout = ReadoutLayout(
            Readout.SPEED,
            listOf(Readout.STEPS, Readout.PACE, Readout.DISTANCE),
        )

        val withStepsLast = readoutLayout.move(Readout.STEPS, 2)

        assertEquals(
            ReadoutLayout(Readout.SPEED, listOf(Readout.PACE, Readout.DISTANCE, Readout.STEPS)),
            withStepsLast,
        )
    }

    @Test
    fun `moving a small readout to its own place changes nothing`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.PACE))

        assertEquals(readoutLayout, readoutLayout.move(Readout.PACE, 1))
    }

    @Test
    fun `moving a hidden readout shows it at that place`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.PACE))

        val withDistanceFirst = readoutLayout.move(Readout.DISTANCE, 0)

        assertEquals(
            ReadoutLayout(Readout.SPEED, listOf(Readout.DISTANCE, Readout.STEPS, Readout.PACE)),
            withDistanceFirst,
        )
    }

    @Test
    fun `moving the headline changes nothing`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS))

        assertEquals(readoutLayout, readoutLayout.move(Readout.SPEED, 0))
    }

    @Test
    fun `a small readout can't move past the end of the small readouts`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.PACE))

        assertFailsWith<IllegalArgumentException> { readoutLayout.move(Readout.STEPS, 2) }
    }

    @Test
    fun `a hidden readout can't move past the end of the small readouts`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.PACE))

        assertFailsWith<IllegalArgumentException> { readoutLayout.move(Readout.DISTANCE, 3) }
    }

    @Test
    fun `making a small readout the headline swaps places with it`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.PACE))

        val withPaceHeadline = readoutLayout.withHeadline(Readout.PACE)

        assertEquals(
            ReadoutLayout(Readout.PACE, listOf(Readout.STEPS, Readout.SPEED)),
            withPaceHeadline,
        )
    }

    @Test
    fun `making a hidden readout the headline hides the old headline`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS))

        val withPaceHeadline = readoutLayout.withHeadline(Readout.PACE)

        assertEquals(ReadoutLayout(Readout.PACE, listOf(Readout.STEPS)), withPaceHeadline)
        assertContains(withPaceHeadline.hiddenReadouts, Readout.SPEED)
    }

    @Test
    fun `making the headline the headline changes nothing`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS))

        assertEquals(readoutLayout, readoutLayout.withHeadline(Readout.SPEED))
    }
}
