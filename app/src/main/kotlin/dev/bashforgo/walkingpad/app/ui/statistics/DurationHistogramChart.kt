package dev.bashforgo.walkingpad.app.ui.statistics

import android.content.res.Resources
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
import dev.bashforgo.walkingpad.app.statistics.DurationHistogram
import dev.bashforgo.walkingpad.app.statistics.DurationHistogram.Bin
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewWorkouts
import kotlin.time.Duration

/**
 * "Workout length" over [durationHistogram] as columns rounded on top, each with its number of
 * workouts above it and, below, where its bin starts (h:mm), then what it says, dim. TalkBack
 * reads the text, not the columns.
 */
@Composable
fun DurationHistogramChart(durationHistogram: DurationHistogram, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val bins = durationHistogram.bins
    val model = remember(durationHistogram) {
        CartesianChartModel(
            ColumnCartesianLayerModel.build { series(bins.map(Bin::numberOfWorkouts)) },
        )
    }
    val labelStyle = MaterialTheme.typography.labelSmall
        .copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val countFormatter = remember(resources) {
        CartesianValueFormatter { _, count, _ ->
            if (count == 0.0) "" else resources.getString(R.string.summary_count, count.toLong())
        }
    }
    val binFormatter = remember(resources, bins) {
        CartesianValueFormatter { _, index, _ ->
            binStartText(resources, bins[index.toInt()].start)
        }
    }
    val column = rememberLineComponent(
        Fill(MaterialTheme.colorScheme.primary),
        thickness = COLUMN_WIDTH,
        shape = RoundedCornerShape(topStart = COLUMN_CORNER_RADIUS, topEnd = COLUMN_CORNER_RADIUS),
    )
    Labeled(stringResource(R.string.summary_workout_length), modifier) {
        ProvideVicoTheme(rememberM3VicoTheme()) {
            CartesianChartHost(
                rememberCartesianChart(
                    rememberColumnCartesianLayer(
                        ColumnCartesianLayer.ColumnProvider.series(column),
                        dataLabel = rememberTextComponent(labelStyle),
                        dataLabelValueFormatter = countFormatter,
                        rangeProvider = roomForCounts,
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        label = rememberTextComponent(labelStyle),
                        valueFormatter = binFormatter,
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
            durationHistogramText(resources, durationHistogram),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private val CHART_AREA_HEIGHT = 160.dp
private val COLUMN_WIDTH = 16.dp
private val COLUMN_CORNER_RADIUS = 4.dp

/**
 * Room above the tallest column for its count, the y axis stretched by [MAX_Y_FACTOR], so every
 * count stays above its column: one that doesn't fit is drawn inside it, where it can't be read.
 */
private val roomForCounts = object : CartesianLayerRangeProvider {
    override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) =
        super.getMaxY(minY, maxY, extraStore) * MAX_Y_FACTOR
}

/** The tallest column ends at 1 / 1.25, four fifths of the chart's height. */
private const val MAX_Y_FACTOR = 1.25

/** [start], a bin's, in hours and minutes. */
private fun binStartText(resources: Resources, start: Duration): String =
    start.toComponents { hours, minutes, _, _ ->
        resources.getString(R.string.summary_workout_length_bin, hours, minutes)
    }

/** Which bin most workouts of [durationHistogram] fall in, then how many reached the cooldown. */
private fun durationHistogramText(
    resources: Resources,
    durationHistogram: DurationHistogram,
): String {
    val mostCommonBin = durationHistogram.mostCommonBin
    val cooldownBin = durationHistogram.cooldownBin
    val cooldownText = durationText(resources, cooldownBin.start)
    val mostCommonText = when (mostCommonBin) {
        is Bin.Cooldown ->
            resources.getString(R.string.summary_workout_length_cooldown, cooldownText)

        is Bin.Range if mostCommonBin.start == Duration.ZERO -> resources.getString(
            R.string.summary_workout_length_under,
            durationText(resources, mostCommonBin.end),
        )

        is Bin.Range -> resources.getString(
            R.string.summary_workout_length_between,
            durationText(resources, mostCommonBin.start),
            durationText(resources, mostCommonBin.end),
        )
    }
    val isCooldownCountShown = mostCommonBin is Bin.Range && cooldownBin.numberOfWorkouts > 0
    return if (isCooldownCountShown) {
        val cooldownWorkoutsText = resources.getQuantityString(
            R.plurals.summary_cooldown_workouts,
            cooldownBin.numberOfWorkouts,
            cooldownBin.numberOfWorkouts,
            cooldownText,
        )
        "$mostCommonText $cooldownWorkoutsText"
    } else {
        mostCommonText
    }
}

@PreviewLightDark
@Composable
private fun DurationHistogramChartPreview() = Theme {
    Surface { DurationHistogramChart(DurationHistogram.of(previewWorkouts)) }
}
