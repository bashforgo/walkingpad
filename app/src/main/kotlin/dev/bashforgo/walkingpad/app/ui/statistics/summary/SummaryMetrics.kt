package dev.bashforgo.walkingpad.app.ui.statistics.summary

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.PeriodSummary
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSummaryDisplay
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDuration
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.ui.text.unitStringIdsOf
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.DayOfWeek
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/**
 * The summary's metrics in two columns, each with its change from the compared range's: a
 * percentage for a count or sum, the difference for an average.
 */
@Composable
fun SummaryMetrics(summaryUiState: SummaryUiState, modifier: Modifier = Modifier) {
    val metrics = SummaryMetricList(LocalResources.current, summaryUiState).metrics
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        metrics.chunked(2).forEach { metricChunk ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                metricChunk.forEach { metric ->
                    SummaryMetric(
                        stringResource(metric.labelStringId),
                        metric.formattedValue ?: stringResource(R.string.summary_no_value),
                        metric.value ?: 0.0,
                        Modifier.weight(1f),
                        metric.change,
                    )
                }
                if (metricChunk.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** The metrics of [summaryUiState], in order, as [resources] format them. */
private class SummaryMetricList(
    private val resources: Resources,
    private val summaryUiState: SummaryUiState,
) {
    private val unitSystem = summaryUiState.unitSystem
    private val relative get() = ChangeKind.Relative(::formatPercent)

    val metrics: List<Metric> = listOf(
        metric(
            R.string.summary_workouts,
            valueOf = { periodSummary -> periodSummary.numberOfWorkouts.toDouble() },
            formatter = ::formatCount,
            changeKind = relative,
        ),
        metric(
            R.string.summary_distance,
            valueOf = { periodSummary -> periodSummary.distance.meters.toDouble() },
            formatter = { meters ->
                formatDistance(resources, Distance(meters.toUInt()), unitSystem)
            },
            changeKind = relative,
        ),
        metric(
            R.string.summary_duration,
            valueOf = { periodSummary -> periodSummary.duration.toDouble(DurationUnit.SECONDS) },
            formatter = { seconds -> formatDuration(resources, seconds.seconds) },
            changeKind = relative,
        ),
        metric(
            R.string.summary_calories,
            valueOf = { periodSummary -> periodSummary.calories.kcal },
            formatter = { kcal -> resources.getString(R.string.summary_kcal, kcal) },
            changeKind = relative,
        ),
        metric(
            R.string.summary_steps,
            valueOf = { periodSummary -> periodSummary.numberOfSteps.toDouble() },
            formatter = ::formatCount,
            changeKind = relative,
        ),
        metric(
            R.string.summary_average_speed,
            valueOf = { periodSummary -> periodSummary.averageSpeed?.kmh },
            formatter = { kmh -> formatSpeed(resources, Speed(kmh), unitSystem) },
            changeKind = ChangeKind.Absolute,
        ),
        metric(
            R.string.summary_step_length,
            valueOf = PeriodSummary::stepLength,
            formatter = { meters -> formatStepLength(resources, meters, unitSystem) },
            changeKind = ChangeKind.Absolute,
        ),
        metric(
            R.string.summary_cadence,
            valueOf = PeriodSummary::cadence,
            formatter = { cadence ->
                resources.getString(R.string.summary_steps_per_minute, cadence)
            },
            changeKind = ChangeKind.Absolute,
        ),
        metric(
            R.string.summary_paused_duration,
            valueOf = { periodSummary ->
                periodSummary.pausedDuration.toDouble(DurationUnit.SECONDS)
            },
            formatter = { seconds -> formatDuration(resources, seconds.seconds) },
            changeKind = relative,
        ),
    )

    /** The metric [valueOf] takes from the summaries; no value where it gives none. */
    private fun metric(
        @StringRes labelStringId: Int,
        valueOf: (PeriodSummary) -> Double?,
        formatter: (Double) -> String,
        changeKind: ChangeKind,
    ): Metric = Metric.of(
        labelStringId,
        summaryUiState.summaries.mapNotNull(valueOf),
        formatter,
        changeKind,
    )

    private fun formatCount(count: Double): String =
        resources.getString(R.string.summary_count, count.toLong())

    /** A [fraction] as a whole percentage. */
    private fun formatPercent(fraction: Double): String =
        resources.getString(R.string.summary_percent, (fraction * PERCENT).roundToInt())
}

private const val PERCENT = 100

/** A step of [meters], in inches in imperial, as a step is measured there. */
private fun formatStepLength(resources: Resources, meters: Double, unitSystem: UnitSystem): String =
    resources.getString(
        unitStringIdsOf(unitSystem).stepLength,
        unitSystem.stepLengthValueOf(meters),
    )

@PreviewLightDark
@Composable
private fun SummaryMetricsPreview() = Theme {
    Surface {
        SummaryMetrics(
            summaryUiState(
                previewWorkouts,
                Period.of(PeriodSize.WEEK, previewToday, previewToday, DayOfWeek.MONDAY),
                previewToday,
                previewSummaryDisplay,
                periodHourBoundaries = null,
            ),
        )
    }
}
