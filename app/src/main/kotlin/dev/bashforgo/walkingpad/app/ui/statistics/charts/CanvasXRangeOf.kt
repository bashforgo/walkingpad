package dev.bashforgo.walkingpad.app.ui.statistics.charts

import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext

/**
 * Returns where [xRange], in the chart's x unit, sits on the canvas, left to right whatever the
 * layout direction, as the chart's own layers place their entries.
 */
fun CartesianDrawingContext.canvasXRangeOf(
    xRange: ClosedFloatingPointRange<Double>,
): ClosedFloatingPointRange<Float> {
    val start = canvasXOf(xRange.start)
    val end = canvasXOf(xRange.endInclusive)
    return minOf(start, end)..maxOf(start, end)
}

/**
 * Returns where [x], in the chart's x unit, sits on the canvas, as the chart's own layers place
 * their entries: from the layer's start edge, past its start padding, [x]'s steps from the
 * minimum apart.
 */
private fun CartesianDrawingContext.canvasXOf(x: Double): Float {
    val startEdge = if (isLtr) layerBounds.left else layerBounds.right
    val stepsFromMinimum = ((x - ranges.minX) / ranges.xStep).toFloat()
    val distance = layerDimensions.startPadding + layerDimensions.xSpacing * stepsFromMinimum
    return startEdge + layoutDirectionMultiplier * distance - scroll
}
