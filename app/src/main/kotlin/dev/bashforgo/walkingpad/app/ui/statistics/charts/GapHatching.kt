package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.withSave
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.decoration.Decoration
import com.patrykandpatrick.vico.compose.common.component.LineComponent

/**
 * The gap hatching, a Vico decoration: diagonal stripes in [lineComponent]'s color and thickness
 * over each of [gapRanges], x ranges in the chart's x unit, the chart's full height, under its
 * layers. Stripes mark a gap, with a speed or without, apart from the pause shades.
 */
class GapHatching(
    private val gapRanges: List<ClosedFloatingPointRange<Double>>,
    private val lineComponent: LineComponent,
) : Decoration {
    private val paint = Paint().apply { color = lineComponent.fill.color }

    override fun drawUnderLayers(context: CartesianDrawingContext) {
        with(context) {
            paint.strokeWidth = lineComponent.thickness.pixels
            val stripeSpacing = STRIPE_SPACING.pixels
            val height = layerBounds.height
            gapRanges.map(::canvasXRangeOf).forEach { canvasXRange ->
                val left = canvasXRange.start
                val right = canvasXRange.endInclusive
                canvas.withSave {
                    canvas.clipRect(left, layerBounds.top, right, layerBounds.bottom)
                    generateSequence(left - height) { stripeStart -> stripeStart + stripeSpacing }
                        .takeWhile { stripeStart -> stripeStart < right }
                        .forEach { stripeStart ->
                            canvas.drawLine(
                                Offset(stripeStart, layerBounds.bottom),
                                Offset(stripeStart + height, layerBounds.top),
                                paint,
                            )
                        }
                }
            }
        }
    }
}

/** The distance from one stripe to the next, along the x axis. */
private val STRIPE_SPACING = 6.dp
