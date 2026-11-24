package dev.bashforgo.walkingpad.app.ui.statistics.charts

import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.decoration.Decoration
import com.patrykandpatrick.vico.compose.common.component.LineComponent

/**
 * The ceiling line, a Vico decoration: [lineComponent] across the chart at [y], in the chart's y
 * unit, under its layers, so a trace line held at the ceiling covers it instead of being cut by it.
 */
class CeilingLine(private val y: Double, private val lineComponent: LineComponent) : Decoration {
    override fun drawUnderLayers(context: CartesianDrawingContext) {
        with(context) {
            val yRange = ranges.getYRange(axisPosition = null)
            val canvasY = layerBounds.bottom -
                ((y - yRange.minY) / yRange.length).toFloat() * layerBounds.height
            lineComponent.drawHorizontal(context, layerBounds.left, layerBounds.right, canvasY)
        }
    }
}
