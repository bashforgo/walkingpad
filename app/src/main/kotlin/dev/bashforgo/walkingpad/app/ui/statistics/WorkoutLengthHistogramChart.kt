package dev.bashforgo.walkingpad.app.ui.statistics

import android.content.res.Resources
import android.icu.text.CompactDecimalFormat
import android.icu.text.NumberFormat
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.WorkoutLengthHistogram
import dev.bashforgo.walkingpad.app.statistics.WorkoutLengthHistogram.Bin
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewWorkouts
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlin.time.Duration.Companion.seconds

/**
 * "Workout length" over [workoutLengthHistogram] as bars rounded on top, each with its number
 * of workouts above it and, below, where its bin starts in [unitSystem], then what it says, dim.
 * The y axis tops out at the tallest bin of any period, so heights compare across periods.
 * TalkBack reads the text, not the bars.
 */
@Composable
fun WorkoutLengthHistogramChart(
    workoutLengthHistogram: WorkoutLengthHistogram,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val bins = workoutLengthHistogram.bins
    val measure = workoutLengthHistogram.measure
    val model = remember(workoutLengthHistogram) {
        CartesianChartModel(
            ColumnCartesianLayerModel.build { series(bins.map(Bin::numberOfWorkouts)) },
        )
    }
    val labelStyle = MaterialTheme.typography.labelSmall
        .copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val numberOfWorkoutsFormatter = remember(resources) {
        CartesianValueFormatter { _, value, _ ->
            if (value == 0.0) "" else resources.getString(R.string.summary_count, value.toLong())
        }
    }
    val binStartFormatter = remember(resources, bins, measure, unitSystem) {
        CartesianValueFormatter { _, value, _ ->
            binStartText(resources, measure, bins[value.toInt()].start, unitSystem)
        }
    }
    val rangeProvider = remember(workoutLengthHistogram.tallestBinOfAnyPeriod) {
        roomForCountsUpTo(workoutLengthHistogram.tallestBinOfAnyPeriod.numberOfWorkouts)
    }
    val bar = rememberLineComponent(
        Fill(MaterialTheme.colorScheme.primary),
        thickness = BAR_WIDTH,
        shape = RoundedCornerShape(topStart = BAR_CORNER_RADIUS, topEnd = BAR_CORNER_RADIUS),
    )
    Labeled(stringResource(R.string.summary_workout_length), modifier) {
        ProvideVicoTheme(rememberM3VicoTheme()) {
            CartesianChartHost(
                rememberCartesianChart(
                    rememberColumnCartesianLayer(
                        ColumnCartesianLayer.ColumnProvider.series(bar),
                        dataLabel = rememberTextComponent(labelStyle),
                        dataLabelValueFormatter = numberOfWorkoutsFormatter,
                        rangeProvider = rangeProvider,
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        label = rememberTextComponent(labelStyle),
                        valueFormatter = binStartFormatter,
                        guideline = null,
                    ),
                ),
                model,
                Modifier.clearAndSetSemantics {},
                scrollState = rememberVicoScrollState(scrollEnabled = false),
                zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
                chartAreaHeight = CHART_AREA_HEIGHT,
            )
        }
        Text(
            workoutLengthHistogramText(resources, workoutLengthHistogram, unitSystem),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private val CHART_AREA_HEIGHT = 160.dp
private val BAR_WIDTH = 16.dp
private val BAR_CORNER_RADIUS = 4.dp

/**
 * The y axis up to [maximumNumberOfWorkouts], stretched by [MAXIMUM_Y_FACTOR] for room above the
 * tallest bar for its count, so every count stays above its bar: one that doesn't fit is drawn
 * inside it, where it can't be read.
 */
private fun roomForCountsUpTo(maximumNumberOfWorkouts: Int) = object : CartesianLayerRangeProvider {
    override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) =
        maxOf(maximumNumberOfWorkouts.toDouble(), maxY) * MAXIMUM_Y_FACTOR
}

/** The tallest bar of any period ends at 1 / 1.25, four fifths of the chart's height. */
private const val MAXIMUM_Y_FACTOR = 1.25

/** [start], a bin's, in [measure]'s unit: h:mm, km or mi in [unitSystem], or steps, short. */
private fun binStartText(
    resources: Resources,
    measure: Measure,
    start: Long,
    unitSystem: UnitSystem,
): String {
    val locale = resources.configuration.locales[0]
    return when (measure) {
        Measure.Distance -> NumberFormat.getInstance(locale)
            .apply { maximumFractionDigits = 1 }
            .format(unitSystem.distanceValueOf(Distance(start.toUInt())))

        Measure.Duration -> start.seconds.toComponents { hours, minutes, _, _ ->
            resources.getString(R.string.summary_workout_length_bin, hours, minutes)
        }

        Measure.Steps ->
            CompactDecimalFormat
                .getInstance(locale, CompactDecimalFormat.CompactStyle.SHORT)
                .format(start)
    }
}

/** What the chart says of [measure]'s workouts: its sentences' strings. */
private data class WorkoutLengthTexts(
    @StringRes val under: Int,
    @StringRes val between: Int,
    @StringRes val top: Int,
    @PluralsRes val topWorkouts: Int,
)

private fun workoutLengthTextsOf(measure: Measure) = when (measure) {
    Measure.Distance -> WorkoutLengthTexts(
        R.string.summary_workout_length_distance_under,
        R.string.summary_workout_length_distance_between,
        R.string.summary_workout_length_distance_top,
        R.plurals.summary_workout_length_distance_top_workouts,
    )

    Measure.Duration -> WorkoutLengthTexts(
        R.string.summary_workout_length_duration_under,
        R.string.summary_workout_length_duration_between,
        R.string.summary_workout_length_duration_top,
        R.plurals.summary_workout_length_duration_top_workouts,
    )

    Measure.Steps -> WorkoutLengthTexts(
        R.string.summary_workout_length_steps_under,
        R.string.summary_workout_length_steps_between,
        R.string.summary_workout_length_steps_top,
        R.plurals.summary_workout_length_steps_top_workouts,
    )
}

/**
 * Which bin most workouts of [workoutLengthHistogram] fall in, then how many reached the top bin,
 * in [unitSystem].
 */
private fun workoutLengthHistogramText(
    resources: Resources,
    workoutLengthHistogram: WorkoutLengthHistogram,
    unitSystem: UnitSystem,
): String {
    val measure = workoutLengthHistogram.measure
    val texts = workoutLengthTextsOf(measure)
    val mostCommonBin = workoutLengthHistogram.mostCommonBin
    val topBin = workoutLengthHistogram.topBin

    fun textOf(amount: Long) = amountText(resources, measure, amount, unitSystem)

    val topText = textOf(topBin.start)
    val mostCommonText = when (mostCommonBin) {
        is Bin.Top -> resources.getString(texts.top, topText)

        is Bin.Range if mostCommonBin.start == 0L ->
            resources.getString(texts.under, textOf(mostCommonBin.end))

        is Bin.Range -> resources.getString(
            texts.between,
            textOf(mostCommonBin.start),
            textOf(mostCommonBin.end),
        )
    }
    val isTopCountShown = mostCommonBin is Bin.Range && topBin.numberOfWorkouts > 0
    return if (isTopCountShown) {
        val topWorkoutsText = resources.getQuantityString(
            texts.topWorkouts,
            topBin.numberOfWorkouts,
            topBin.numberOfWorkouts,
            topText,
        )
        "$mostCommonText $topWorkoutsText"
    } else {
        mostCommonText
    }
}

@PreviewLightDark
@Composable
private fun WorkoutLengthHistogramChartPreview() = Theme {
    Surface {
        WorkoutLengthHistogramChart(
            WorkoutLengthHistogram.of(
                previewWorkouts,
                emptyMap(),
                Measure.Duration,
                HourlyCeilings.DEFAULT,
                UnitSystem.METRIC,
            ),
            UnitSystem.METRIC,
        )
    }
}

@PreviewLightDark
@Composable
private fun DistanceWorkoutLengthHistogramChartPreview() = Theme {
    Surface {
        WorkoutLengthHistogramChart(
            WorkoutLengthHistogram.of(
                previewWorkouts,
                emptyMap(),
                Measure.Distance,
                HourlyCeilings.DEFAULT,
                UnitSystem.IMPERIAL,
            ),
            UnitSystem.IMPERIAL,
        )
    }
}
