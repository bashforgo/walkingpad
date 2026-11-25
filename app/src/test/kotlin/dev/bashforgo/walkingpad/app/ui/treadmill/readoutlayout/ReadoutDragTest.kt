package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadoutDragTest {
    private val readoutLayout = ReadoutLayout(Readout.SPEED, listOf(Readout.STEPS, Readout.PACE))

    private fun paceDragOver(dropTarget: DropTarget) =
        ReadoutDrag(Readout.PACE, Rect.Zero, Offset.Zero, dropTarget)

    @Test
    fun `the screen shows the readout layout as if dropped now`() {
        assertEquals(
            ReadoutLayout(Readout.SPEED, listOf(Readout.PACE, Readout.STEPS)),
            paceDragOver(DropTarget.SmallReadouts(0)).shownReadoutLayoutOver(readoutLayout),
        )
    }

    @Test
    fun `over the headline, the screen shows the readout layout as it is`() {
        assertEquals(
            readoutLayout,
            paceDragOver(DropTarget.Headline).shownReadoutLayoutOver(readoutLayout),
        )
    }
}
