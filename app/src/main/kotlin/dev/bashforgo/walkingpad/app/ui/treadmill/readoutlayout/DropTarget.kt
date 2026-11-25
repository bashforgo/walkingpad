package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout

/** Where a dragged readout pill is dropped, and what that does to the readout layout. */
sealed interface DropTarget {
    /**
     * Gives [readoutLayout] with [readout] dropped here. Dropping it again where it already is
     * changes nothing, so the readout layout it gives is the same before and after it's stored.
     */
    fun dropped(readout: Readout, readoutLayout: ReadoutLayout): ReadoutLayout

    /** The headline: the two swap, or a hidden readout takes the headline's place, hiding it. */
    data object Headline : DropTarget {
        override fun dropped(readout: Readout, readoutLayout: ReadoutLayout) =
            readoutLayout.withHeadline(readout)
    }

    /** Among the small readouts, at [index] among them. */
    data class SmallReadouts(val index: Int) : DropTarget {
        override fun dropped(readout: Readout, readoutLayout: ReadoutLayout) =
            readoutLayout.move(readout, index)
    }

    /** Among the hidden readouts, where their fixed order puts it. */
    data object HiddenReadouts : DropTarget {
        override fun dropped(readout: Readout, readoutLayout: ReadoutLayout) =
            readoutLayout.hide(readout)
    }
}
