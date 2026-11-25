package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

class DropTargetTest {
    private val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.PACE))

    @Test
    fun `a small readout dropped on the headline swaps with it`() {
        assertEquals(
            ReadoutLayout(Readout.PACE, listOf(Readout.STEPS, Readout.SPEED)),
            DropTarget.Headline.dropped(Readout.PACE, readoutLayout),
        )
    }

    @Test
    fun `a hidden readout dropped on the headline hides the old headline`() {
        assertEquals(
            ReadoutLayout(Readout.DISTANCE, listOf(Readout.STEPS, Readout.PACE)),
            DropTarget.Headline.dropped(Readout.DISTANCE, readoutLayout),
        )
    }

    @Test
    fun `a small readout dropped among the small readouts moves there`() {
        assertEquals(
            ReadoutLayout(Readout.SPEED, listOf(Readout.PACE, Readout.STEPS)),
            DropTarget.SmallReadouts(0).dropped(Readout.PACE, readoutLayout),
        )
    }

    @Test
    fun `a hidden readout dropped among the small readouts is shown there`() {
        assertEquals(
            ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.DISTANCE, Readout.PACE)),
            DropTarget.SmallReadouts(1).dropped(Readout.DISTANCE, readoutLayout),
        )
    }

    @Test
    fun `a small readout dropped among the hidden readouts is hidden`() {
        assertEquals(
            ReadoutLayout(Readout.SPEED, listOf(Readout.PACE)),
            DropTarget.HiddenReadouts.dropped(Readout.STEPS, readoutLayout),
        )
    }
}

@RunWith(Parameterized::class)
class DropTargetAgainTest(private val dropTarget: DropTarget) {
    @Test
    fun `dropping again where it was dropped changes nothing`() {
        val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.PACE))

        val droppedReadoutLayout = dropTarget.dropped(Readout.STEPS, readoutLayout)

        assertEquals(droppedReadoutLayout, dropTarget.dropped(Readout.STEPS, droppedReadoutLayout))
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun dropTargets() =
            listOf(DropTarget.Headline, DropTarget.SmallReadouts(1), DropTarget.HiddenReadouts)
    }
}
