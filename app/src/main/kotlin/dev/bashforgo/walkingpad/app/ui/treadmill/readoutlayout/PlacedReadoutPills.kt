package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout

/**
 * Where the last layout pass put the readout layout screen's readout pills and parts, as each
 * reports it once placed, for the drag to read when it needs a place, in the coordinates of the
 * drag area, where the drag's positions are too. A readout pill's place is where its part puts it,
 * not where its own slide has it now; a part's is where the screen puts it, which follows the
 * slides of the parts above it. Each is kept by the first layout pass, before any long press can
 * come.
 */
class PlacedReadoutPills {
    private lateinit var dragArea: LayoutCoordinates

    private val coordinatesOfParts = mutableMapOf<ReadoutLayoutPart, LayoutCoordinates>()

    private val coordinatesOfReadoutPills = mutableMapOf<Readout, LayoutCoordinates>()

    /** Keeps the drag area's [coordinates]: the screen's scrolling content. */
    fun keepDragArea(coordinates: LayoutCoordinates) {
        dragArea = coordinates
    }

    /** Keeps where [part] was placed. */
    fun keepPlaceOf(part: ReadoutLayoutPart, coordinates: LayoutCoordinates) {
        coordinatesOfParts[part] = coordinates
    }

    /** Keeps where [readout]'s readout pill was placed. */
    fun keepPlaceOf(readout: Readout, coordinates: LayoutCoordinates) {
        coordinatesOfReadoutPills[readout] = coordinates
    }

    /** Gives [readout]'s readout pill's place. */
    fun rectOf(readout: Readout): Rect = rectOf(coordinatesOfReadoutPills.getValue(readout))

    private fun rectOf(part: ReadoutLayoutPart) = rectOf(coordinatesOfParts.getValue(part))

    private fun rectOf(coordinates: LayoutCoordinates) =
        dragArea.localBoundingBoxOf(coordinates, clipBounds = false)

    /**
     * Gives the small or hidden readout of [readoutLayout] whose readout pill is at [position];
     * never the headline.
     */
    fun readoutAt(position: Offset, readoutLayout: ReadoutLayout): Readout? =
        (readoutLayout.smallReadouts + readoutLayout.hiddenReadouts).firstOrNull { readout ->
            position in rectOf(readout)
        }

    /**
     * Gives the drop target nearest a dragged readout pill centered at [center], placed as the
     * screen shows [readoutLayout]: each small readout's place is a drop target of its own, and
     * each of the other parts is one, as all of its readout pills mean the same; so is the small
     * readouts' part while it has none, its first place.
     */
    fun dropTargetAt(center: Offset, readoutLayout: ReadoutLayout): DropTarget {
        val smallReadouts = readoutLayout.smallReadouts
        val smallReadoutRects = if (smallReadouts.isEmpty()) {
            mapOf(DropTarget.SmallReadouts(0) to rectOf(ReadoutLayoutPart.SMALL_READOUTS))
        } else {
            smallReadouts.withIndex().associate { (index, readout) ->
                DropTarget.SmallReadouts(index) to rectOf(readout)
            }
        }
        val partRects = mapOf(
            DropTarget.Headline to rectOf(ReadoutLayoutPart.HEADLINE),
            DropTarget.HiddenReadouts to rectOf(ReadoutLayoutPart.HIDDEN_READOUTS),
        )
        return nearestDropTarget(center, smallReadoutRects + partRects)
    }
}
