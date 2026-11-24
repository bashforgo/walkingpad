package dev.bashforgo.walkingpad.app.ui.statistics.charts

import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayerDimensions

/**
 * A horizontal axis's labels every [spacingInXSteps] from [offsetInXSteps], each centered on its
 * tick, with no padding for them: a label too near either end of the chart to fit is left out,
 * its tick too.
 *
 * Vico's own padding for the first and last labels is worked out from the x spacing before the
 * zoom, so under `Zoom.Content` it cuts a label near the end instead of making room for it. This
 * decides while drawing, when the spacing is the zoomed one, against the widest of the labels. It
 * takes the chart's ends for the screen's, so it's for a chart that doesn't scroll.
 */
class CenteredLabelPlacer private constructor(
    private val spacingInXSteps: Int,
    private val offsetInXSteps: Int,
    private val aligned: HorizontalAxis.ItemPlacer,
) : HorizontalAxis.ItemPlacer by aligned {
    constructor(spacingInXSteps: Int, offsetInXSteps: Int = 0) : this(
        spacingInXSteps,
        offsetInXSteps,
        HorizontalAxis.ItemPlacer.aligned(
            spacing = { spacingInXSteps },
            offset = { offsetInXSteps },
            addExtremeLabelPadding = false,
        ),
    )

    override fun getLabelValues(
        context: CartesianDrawingContext,
        visibleXRange: ClosedFloatingPointRange<Double>,
        fullXRange: ClosedFloatingPointRange<Double>,
        maxLabelWidth: Float,
    ): List<Double> = aligned
        .getLabelValues(context, visibleXRange, fullXRange, maxLabelWidth)
        .filter { x -> context.fitsCentered(x, maxLabelWidth) }

    /** Returns every label's x, so the axis measures the widest of them. */
    override fun getWidthMeasurementLabelValues(
        context: CartesianMeasuringContext,
        layerDimensions: CartesianLayerDimensions,
        fullXRange: ClosedFloatingPointRange<Double>,
    ): List<Double> = with(context.ranges) {
        generateSequence(minX + offsetInXSteps * xStep) { x -> x + spacingInXSteps * xStep }
            .takeWhile { x -> x <= maxX }
            .toList()
    }

    /**
     * Returns whether a label [labelWidth] wide, centered at [x], fits between the chart's ends.
     */
    private fun CartesianDrawingContext.fitsCentered(x: Double, labelWidth: Float): Boolean {
        val roomBefore = layerDimensions.startPadding +
            ((x - ranges.minX) / ranges.xStep).toFloat() * layerDimensions.xSpacing
        val roomAfter = layerDimensions.endPadding +
            ((ranges.maxX - x) / ranges.xStep).toFloat() * layerDimensions.xSpacing
        return labelWidth / 2 <= minOf(roomBefore, roomAfter)
    }
}
