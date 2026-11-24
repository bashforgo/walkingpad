package dev.bashforgo.walkingpad.app.ui.statistics.charts

import android.content.res.Resources
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChart
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.Axis
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.decoration.Decoration
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.TextComponent
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.PlacedSegment
import dev.bashforgo.walkingpad.app.statistics.SpeedTrace
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewLongSpeedTrace
import dev.bashforgo.walkingpad.app.ui.preview.previewSpeedTrace
import dev.bashforgo.walkingpad.app.ui.preview.previewSpeedTraceLocalStart
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatTimeOfDay
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * "Speed" over [speedTrace], one workout's: each trace line a step function, thicker for the best
 * bout, over each pause shade, the gap hatching and the dim ceiling line. The speed axis is in
 * [unitSystem]'s unit, the since-start axis runs under the chart and the time-of-day axis from
 * [localStart] over it; then its summary sentence, dim. TalkBack reads the summary sentence, not
 * the chart.
 */
@Composable
fun SpeedTraceChart(
    speedTrace: SpeedTrace,
    localStart: LocalDateTime,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    val model = remember(speedTrace, unitSystem) { traceLineModelOf(speedTrace, unitSystem) }
    Labeled(stringResource(R.string.workout_speed), modifier) {
        ProvideVicoTheme(rememberM3VicoTheme()) {
            CartesianChartHost(
                rememberSpeedTraceChart(speedTrace, localStart, unitSystem),
                model,
                Modifier.clearAndSetSemantics {},
                scrollState = rememberVicoScrollState(scrollEnabled = false),
                zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
                chartAreaHeight = CHART_AREA_HEIGHT,
            )
        }
        Text(
            formatSpeedTrace(LocalResources.current, speedTrace, unitSystem),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/**
 * Remembers the chart of [speedTrace]: its trace lines in [unitSystem]'s unit from 0 to the speed
 * axis's top, over its span, with the speed axis, both time axes and the decorations. A
 * composable for the chart's `remember`s, which live with the caller, and the theme it reads.
 */
@Composable
private fun rememberSpeedTraceChart(
    speedTrace: SpeedTrace,
    localStart: LocalDateTime,
    unitSystem: UnitSystem,
): CartesianChart {
    val rangeProvider = remember(speedTrace, unitSystem) {
        CartesianLayerRangeProvider.fixed(
            minX = 0.0,
            maxX = secondsOf(speedTrace.span),
            minY = 0.0,
            maxY = unitSystem.speedValueOf(speedTrace.speedAxisTop),
        )
    }
    val traceLineColor = MaterialTheme.colorScheme.primary
    val traceLineProvider = remember(traceLineColor) { traceLineProviderOf(Fill(traceLineColor)) }
    val labelTextComponent = rememberTextComponent(
        MaterialTheme.typography.labelSmall.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
    val timeLabelIntervalInSeconds = speedTrace.timeLabelInterval.inWholeSeconds.toInt()
    return rememberCartesianChart(
        rememberLineCartesianLayer(traceLineProvider, rangeProvider = rangeProvider),
        startAxis = VerticalAxis.rememberStart(
            label = labelTextComponent,
            guideline = null,
            itemPlacer = remember { VerticalAxis.ItemPlacer.step(ONE_UNIT_SPEED_AXIS_STEP) },
        ),
        topAxis = rememberTimeOfDayAxis(
            speedTrace.firstTimeOfDayLabelAfter(localStart),
            timeLabelIntervalInSeconds,
            localStart,
            labelTextComponent,
        ),
        bottomAxis = rememberSinceStartAxis(timeLabelIntervalInSeconds, labelTextComponent),
        decorations = rememberDecorations(speedTrace, unitSystem),
        getXStep = ONE_SECOND_X_STEP,
    )
}

/**
 * Remembers the time-of-day axis, over the chart: the times of day from [localStart], a label
 * every [timeLabelIntervalInSeconds] from [firstTimeOfDayLabelAfter], written with
 * [labelTextComponent], each centered on its tick ([CenteredLabelPlacer]). A composable for the
 * axis's `remember`s, which live with the caller, and the context its 12 or 24 hour format is read
 * through.
 */
@Composable
private fun rememberTimeOfDayAxis(
    firstTimeOfDayLabelAfter: Duration,
    timeLabelIntervalInSeconds: Int,
    localStart: LocalDateTime,
    labelTextComponent: TextComponent,
): HorizontalAxis<Axis.Position.Horizontal.Top> {
    val context = LocalContext.current
    val firstTimeOfDayLabelInSeconds = secondsOf(firstTimeOfDayLabelAfter).roundToInt()
    return HorizontalAxis.rememberTop(
        label = labelTextComponent,
        valueFormatter = remember(context, localStart) {
            CartesianValueFormatter { _, value, _ ->
                val time = localStart.plusNanos(value.seconds.inWholeNanoseconds).toLocalTime()
                formatTimeOfDay(context, nearestMinuteOf(time))
            }
        },
        guideline = null,
        itemPlacer = remember(timeLabelIntervalInSeconds, firstTimeOfDayLabelInSeconds) {
            CenteredLabelPlacer(timeLabelIntervalInSeconds, firstTimeOfDayLabelInSeconds)
        },
    )
}

/**
 * Remembers the since-start axis, under the chart: h:mm since the workout's start, a label every
 * [timeLabelIntervalInSeconds] from 0:00, written with [labelTextComponent], each centered on its
 * tick ([CenteredLabelPlacer]). 0:00 itself sits on the chart's start, where it doesn't fit, so
 * the labels start at the first interval. A composable for the axis's `remember`s, which live with
 * the caller, and the resources its labels are read from.
 */
@Composable
private fun rememberSinceStartAxis(
    timeLabelIntervalInSeconds: Int,
    labelTextComponent: TextComponent,
): HorizontalAxis<Axis.Position.Horizontal.Bottom> {
    val resources = LocalResources.current
    return HorizontalAxis.rememberBottom(
        label = labelTextComponent,
        valueFormatter = remember(resources) {
            CartesianValueFormatter { _, value, _ -> formatSinceStart(resources, value) }
        },
        guideline = null,
        itemPlacer = remember(timeLabelIntervalInSeconds) {
            CenteredLabelPlacer(timeLabelIntervalInSeconds)
        },
    )
}

/**
 * Remembers what's drawn under the trace lines: the pause shades, the gap hatching and the
 * ceiling line, the last two in the thin line color. A composable for their `remember`s, which
 * live with the caller, and the theme it reads.
 */
@Composable
private fun rememberDecorations(speedTrace: SpeedTrace, unitSystem: UnitSystem): List<Decoration> {
    val pauseShadeComponent =
        rememberShapeComponent(Fill(MaterialTheme.colorScheme.surfaceContainerHigh))
    val thinLineComponent = rememberLineComponent(
        Fill(MaterialTheme.colorScheme.outlineVariant),
        thickness = THIN_LINE_THICKNESS,
    )
    return remember(speedTrace, unitSystem, pauseShadeComponent, thinLineComponent) {
        listOf(
            PauseShades(speedTrace.pauses.map(::secondsRangeOf), pauseShadeComponent),
            GapHatching(speedTrace.gaps.map(::secondsRangeOf), thinLineComponent),
            CeilingLine(unitSystem.speedValueOf(speedTrace.hourlyCeiling), thinLineComponent),
        )
    }
}

/** Returns where [placedSegment] starts and ends, in seconds since the workout's start. */
private fun secondsRangeOf(placedSegment: PlacedSegment): ClosedFloatingPointRange<Double> =
    secondsOf(placedSegment.startedAfter)..secondsOf(placedSegment.endedAfter)

private val CHART_AREA_HEIGHT = 160.dp

/** The ceiling line's and the gap hatching's thickness: 1 dp, to stay visible on dense screens. */
private val THIN_LINE_THICKNESS = 1.dp

/** Returns [time] to the nearest minute, as a label's time may be off a whole one by a second. */
private fun nearestMinuteOf(time: LocalTime): LocalTime =
    time.plusSeconds(HALF_A_MINUTE_IN_SECONDS).truncatedTo(ChronoUnit.MINUTES)

private const val HALF_A_MINUTE_IN_SECONDS = 30L

/** x is in seconds since the workout's start, one step each, so any span lays out to scale. */
private val ONE_SECOND_X_STEP: (CartesianChartModel, Double, Double) -> Double = { _, _, _ -> 1.0 }

/**
 * The speed axis's labels, one km/h or mph apart; Vico spaces them further where they wouldn't
 * fit.
 */
private val ONE_UNIT_SPEED_AXIS_STEP: (ExtraStore) -> Double = { 1.0 }

/** Returns [seconds] since the workout's start as h:mm, to the nearest minute. */
private fun formatSinceStart(resources: Resources, seconds: Double): String =
    (seconds / SECONDS_PER_MINUTE).roundToLong().minutes.toComponents { hours, minutes, _, _ ->
        resources.getString(R.string.workout_speed_since_start, hours, minutes)
    }

private const val SECONDS_PER_MINUTE = 60.0

/**
 * Returns [speedTrace]'s summary sentence: its speeds, from the slowest to the fastest in
 * [unitSystem], then how many pauses it has.
 */
private fun formatSpeedTrace(
    resources: Resources,
    speedTrace: SpeedTrace,
    unitSystem: UnitSystem,
): String {
    val unitDisplay = UnitDisplay.of(unitSystem)
    val formattedSlowest = formatSpeed(resources, speedTrace.slowestSpeed, unitDisplay)
    val formattedFastest = formatSpeed(resources, speedTrace.fastestSpeed, unitDisplay)
    val formattedSpeeds = if (formattedSlowest == formattedFastest) {
        resources.getString(R.string.workout_speed_held, formattedFastest)
    } else {
        resources.getString(R.string.workout_speed_range, formattedSlowest, formattedFastest)
    }
    val numberOfPauses = speedTrace.pauses.size
    val formattedPauses = if (numberOfPauses == 0) {
        resources.getString(R.string.workout_speed_no_pauses)
    } else {
        resources.getQuantityString(R.plurals.workout_speed_pauses, numberOfPauses, numberOfPauses)
    }
    return "$formattedSpeeds $formattedPauses"
}

@PreviewLightDark
@Composable
private fun SpeedTraceChartPreview() = Theme {
    Surface {
        SpeedTraceChart(previewSpeedTrace, previewSpeedTraceLocalStart, UnitSystem.METRIC)
    }
}

@PreviewLightDark
@Composable
private fun LongSpeedTraceChartPreview() = Theme {
    Surface {
        SpeedTraceChart(previewLongSpeedTrace, previewSpeedTraceLocalStart, UnitSystem.IMPERIAL)
    }
}
