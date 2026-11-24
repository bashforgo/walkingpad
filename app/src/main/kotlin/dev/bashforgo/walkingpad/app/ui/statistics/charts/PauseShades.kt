package dev.bashforgo.walkingpad.app.ui.statistics.charts

import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.decoration.Decoration
import com.patrykandpatrick.vico.compose.common.component.ShapeComponent

/**
 * The pause shades, a Vico decoration: [shapeComponent] over each of [pauseRanges], x ranges in
 * the chart's x unit, the chart's full height, under its layers.
 */
class PauseShades(
    private val pauseRanges: List<ClosedFloatingPointRange<Double>>,
    private val shapeComponent: ShapeComponent,
) : Decoration {
    override fun drawUnderLayers(context: CartesianDrawingContext) {
        with(context) {
            pauseRanges.map(::canvasXRangeOf).forEach { canvasXRange ->
                shapeComponent.draw(
                    context,
                    canvasXRange.start,
                    layerBounds.top,
                    canvasXRange.endInclusive,
                    layerBounds.bottom,
                )
            }
        }
    }
}
