package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/**
 * Gives the drop target among [dropTargetRects] whose place is nearest [center]: one it's in, or
 * the one whose edge is closest. Each place takes every point nearer to it than to any other, so
 * the gaps between them split down the middle and no two overlap.
 */
fun nearestDropTarget(center: Offset, dropTargetRects: Map<DropTarget, Rect>): DropTarget =
    dropTargetRects.minBy { (_, rect) ->
        val horizontalDistance = maxOf(rect.left - center.x, 0f, center.x - rect.right)
        val verticalDistance = maxOf(rect.top - center.y, 0f, center.y - rect.bottom)
        Offset(horizontalDistance, verticalDistance).getDistanceSquared()
    }.key
