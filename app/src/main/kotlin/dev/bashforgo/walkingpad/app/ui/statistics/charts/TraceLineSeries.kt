package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.common.Fill
import dev.bashforgo.walkingpad.app.statistics.SpeedTrace
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * Returns the chart's model of [speedTrace]: a series per trace line, x in seconds since the
 * workout's start and y its speed in [unitSystem]'s unit, keyed by its [TraceLineKey].
 */
fun traceLineModelOf(speedTrace: SpeedTrace, unitSystem: UnitSystem): CartesianChartModel =
    CartesianChartModel(
        LineCartesianLayerModel.build {
            speedTrace.traceLines.forEachIndexed { index, traceLine ->
                series(
                    traceLine.tracePoints.map { tracePoint -> secondsOf(tracePoint.after) },
                    traceLine.tracePoints.map { tracePoint ->
                        unitSystem.speedValueOf(tracePoint.speed)
                    },
                    key = TraceLineKey(index, traceLine.isBestBout),
                )
            }
        },
    )

/**
 * Returns the line provider of a [traceLineModelOf]: each series a step function in [fill],
 * thicker for the best bout's.
 */
fun traceLineProviderOf(fill: Fill): LineCartesianLayer.LineProvider {
    val lineFill = LineCartesianLayer.LineFill.single(fill)
    fun lineOf(thickness: Dp) = LineCartesianLayer.Line(
        lineFill,
        LineCartesianLayer.LineStroke.Continuous(thickness),
        interpolator = StepInterpolator,
    )
    val line = lineOf(TRACE_LINE_THICKNESS)
    val bestBoutLine = lineOf(BEST_BOUT_TRACE_LINE_THICKNESS)
    return LineCartesianLayer.LineProvider { seriesKey, _, _ ->
        if ((seriesKey as TraceLineKey).isBestBout) bestBoutLine else line
    }
}

/**
 * A series' key: its trace line's [index], so each series is its own, and [isBestBout], which
 * picks the series' Vico line. A series can't be matched to its Vico line by index, as the chart
 * may draw an older model's series with a newer line provider.
 */
private data class TraceLineKey(val index: Int, val isBestBout: Boolean)

private val TRACE_LINE_THICKNESS = 2.dp
private val BEST_BOUT_TRACE_LINE_THICKNESS = 4.dp
