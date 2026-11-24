package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import dev.bashforgo.walkingpad.app.generic.consecutive

/**
 * A Vico interpolator that draws a line chart's line as a step function: each point's y holds
 * until the next point's x, where the line rises or falls straight to that point's y, so a change
 * takes one point, never two at one x.
 */
object StepInterpolator : LineCartesianLayer.Interpolator {
    override fun interpolate(
        context: CartesianDrawingContext,
        path: Path,
        points: List<Offset>,
        visibleIndexRange: IntRange,
    ) {
        points.slice(visibleIndexRange).consecutive().forEach { (previous, point) ->
            if (previous == null) {
                path.moveTo(point.x, point.y)
            } else {
                path.lineTo(point.x, previous.y)
                path.lineTo(point.x, point.y)
            }
        }
    }
}
