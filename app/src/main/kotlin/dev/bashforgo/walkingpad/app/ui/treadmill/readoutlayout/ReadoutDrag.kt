package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
import kotlinx.coroutines.flow.first

/**
 * The readout pill being dragged on the readout layout screen, from the long press that starts
 * the drag until it's in its place after the drop: [readout]'s, drawn at [rect], in the drag
 * area's coordinates ([PlacedReadoutPills]), held [grabOffset] from its top left, over
 * [dropTarget].
 */
class ReadoutDrag(
    val readout: Readout,
    rect: Rect,
    private val grabOffset: Offset,
    dropTarget: DropTarget,
) {
    var rect by mutableStateOf(rect)
        private set

    var dropTarget by mutableStateOf(dropTarget)
        private set

    /** The readout layout it was dropped in once let go, kept until its drag ends. */
    private var readoutLayoutAfterDrop by mutableStateOf<ReadoutLayout?>(null)

    /**
     * Gives the readout layout the screen shows during the drag, over the stored [readoutLayout]:
     * as if it were dropped now, but as it is while over the headline, which swaps only once let
     * go; once let go, the readout layout it was dropped in.
     */
    fun shownReadoutLayoutOver(readoutLayout: ReadoutLayout): ReadoutLayout =
        readoutLayoutAfterDrop ?: if (dropTarget == DropTarget.Headline) {
            readoutLayout
        } else {
            dropTarget.dropped(readout, readoutLayout)
        }

    /**
     * Moves it so the finger, at [position], holds it where it was grabbed, over the drop target
     * nearest its center among [placedReadoutPills], placed as the screen shows the stored
     * [readoutLayout].
     */
    fun moveTo(
        position: Offset,
        placedReadoutPills: PlacedReadoutPills,
        readoutLayout: ReadoutLayout,
    ) {
        val shownReadoutLayout = shownReadoutLayoutOver(readoutLayout)
        rect = Rect(position - grabOffset, rect.size)
        dropTarget = placedReadoutPills.dropTargetAt(rect.center, shownReadoutLayout)
    }

    /**
     * Drops it on its drop target over the stored readout layout ([currentReadoutLayout]), as the
     * finger lets go: stores the drop ([onDrop]) unless that changes nothing, then moves it to its
     * readout pill's place among [placedReadoutPills], followed as it's laid out. Returns once it's
     * there and the stored readout layout has changed, so the screen never shows the readout layout
     * from before the drop.
     */
    suspend fun drop(
        placedReadoutPills: PlacedReadoutPills,
        currentReadoutLayout: () -> ReadoutLayout,
        onDrop: (Readout, DropTarget) -> Unit,
    ) {
        val readoutLayout = currentReadoutLayout()
        val droppedReadoutLayout = dropTarget.dropped(readout, readoutLayout)
        readoutLayoutAfterDrop = droppedReadoutLayout
        val isDroppedReadoutLayoutNew = droppedReadoutLayout != readoutLayout
        if (isDroppedReadoutLayoutNew) onDrop(readout, dropTarget)
        val droppedRect = rect
        animate(0f, 1f, animationSpec = DROP_ANIMATION) { fraction, _ ->
            rect = lerp(droppedRect, placedReadoutPills.rectOf(readout), fraction)
        }
        if (isDroppedReadoutLayoutNew) {
            snapshotFlow(currentReadoutLayout).first { stored -> stored != readoutLayout }
        }
    }

    companion object {
        /**
         * Starts the drag of the readout pill under a long press at [position] among
         * [placedReadoutPills], as the stored [readoutLayout] placed them; null where there's
         * none, or it's the headline's, which doesn't drag.
         */
        fun start(
            position: Offset,
            placedReadoutPills: PlacedReadoutPills,
            readoutLayout: ReadoutLayout,
        ): ReadoutDrag? {
            val readout = placedReadoutPills.readoutAt(position, readoutLayout) ?: return null
            val rect = placedReadoutPills.rectOf(readout)
            val dropTarget = placedReadoutPills.dropTargetAt(rect.center, readoutLayout)
            return ReadoutDrag(readout, rect, position - rect.topLeft, dropTarget)
        }
    }
}

/** How a dropped readout pill moves to its place: `animateBounds`' default spring. */
private val DROP_ANIMATION = spring<Float>(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
