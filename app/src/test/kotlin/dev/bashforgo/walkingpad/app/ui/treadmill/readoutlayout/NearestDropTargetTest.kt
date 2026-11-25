package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** A point, and the drop target nearest it. */
data class PointDropTarget(val point: Offset, val dropTarget: DropTarget)

/**
 * The places, in dp: the headline's part 0 to 88, two small readouts side by side 120 to 176, 9
 * apart, and the hidden readouts' part 208 to 296.
 */
@RunWith(Parameterized::class)
class NearestDropTargetTest(pointDropTarget: PointDropTarget) {
    private val point = pointDropTarget.point
    private val dropTarget = pointDropTarget.dropTarget

    private val dropTargetRects = mapOf(
        DropTarget.Headline to Rect(0f, 0f, 361f, 88f),
        DropTarget.SmallReadouts(0) to Rect(0f, 120f, 176f, 176f),
        DropTarget.SmallReadouts(1) to Rect(185f, 120f, 361f, 176f),
        DropTarget.HiddenReadouts to Rect(0f, 208f, 361f, 296f),
    )

    @Test
    fun `gives the drop target whose place the point is in, or whose place's edge is nearest`() {
        assertEquals(dropTarget, nearestDropTarget(point, dropTargetRects))
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun pointDropTargets() = listOf(
            // In a place.
            PointDropTarget(Offset(300f, 150f), DropTarget.SmallReadouts(1)),
            PointDropTarget(Offset(10f, 290f), DropTarget.HiddenReadouts),
            // Between two places, nearer one edge.
            PointDropTarget(Offset(100f, 103f), DropTarget.Headline),
            PointDropTarget(Offset(100f, 105f), DropTarget.SmallReadouts(0)),
            PointDropTarget(Offset(180f, 150f), DropTarget.SmallReadouts(0)),
            PointDropTarget(Offset(181f, 150f), DropTarget.SmallReadouts(1)),
            // Past every place.
            PointDropTarget(Offset(100f, 500f), DropTarget.HiddenReadouts),
        )
    }
}
