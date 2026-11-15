package dev.bashforgo.walkingpad.app.ui.statistics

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
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.PeriodSummary
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.distanceText
import dev.bashforgo.walkingpad.app.ui.previewToday
import dev.bashforgo.walkingpad.app.ui.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.speedText
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.time.DayOfWeek
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/**
 * The summary's metrics in two columns, each with its change from the compared summary: a
 * percentage for a count or sum, the difference for an average.
 */
@Composable
fun SummaryMetrics(summaryUiState: SummaryUiState, modifier: Modifier = Modifier) {
    val metrics = SummaryMetricList(LocalResources.current, summaryUiState).metrics
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        metrics.chunked(2).forEach { rowMetrics ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                rowMetrics.forEach { metric ->
                    SummaryMetric(
                        stringResource(metric.label),
                        metric.valueText ?: stringResource(R.string.summary_no_value),
                        metric.value ?: 0.0,
                        Modifier.weight(1f),
                        metric.change,
                    )
                }
                if (rowMetrics.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** The metrics of [summaryUiState], in order, as [resources] word them. */
private class SummaryMetricList(
    private val resources: Resources,
    private val summaryUiState: SummaryUiState,
) {
    private val unitSystem = summaryUiState.unitSystem
    private val relative get() = ChangeKind.Relative(::percentFormatter)

    val metrics: List<Metric> = listOf(
        metric(
            R.string.summary_workouts,
            valueOf = { periodSummary -> periodSummary.numberOfWorkouts.toDouble() },
            formatter = ::countFormatter,
            changeKind = relative,
        ),
        metric(
            R.string.summary_distance,
            valueOf = { periodSummary -> periodSummary.distance.meters.toDouble() },
            formatter = { meters ->
                distanceText(resources, Distance(meters.toUInt()), unitSystem)
            },
            changeKind = relative,
        ),
        metric(
            R.string.summary_duration,
            valueOf = { periodSummary -> periodSummary.duration.toDouble(DurationUnit.SECONDS) },
            formatter = { seconds -> durationText(resources, seconds.seconds) },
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
            formatter = ::countFormatter,
            changeKind = relative,
        ),
        metric(
            R.string.summary_average_speed,
            valueOf = { periodSummary -> periodSummary.averageSpeed?.kmh },
            formatter = { kmh -> speedText(resources, Speed(kmh), unitSystem) },
            changeKind = ChangeKind.Absolute,
        ),
        metric(
            R.string.summary_step_length,
            valueOf = PeriodSummary::stepLength,
            formatter = { meters -> stepLengthText(resources, meters, unitSystem) },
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
            formatter = { seconds -> durationText(resources, seconds.seconds) },
            changeKind = relative,
        ),
    )

    /** The metric [valueOf] takes from this summary and the compared one. */
    private fun metric(
        @StringRes label: Int,
        valueOf: (PeriodSummary) -> Double?,
        formatter: (Double) -> String,
        changeKind: ChangeKind,
    ): Metric {
        val value = valueOf(summaryUiState.summary)
        val comparedValue = summaryUiState.comparedSummary?.let(valueOf)
        return Metric.of(label, value, comparedValue, formatter, changeKind)
    }

    private fun countFormatter(count: Double): String =
        resources.getString(R.string.summary_count, count.toLong())

    /** A [fraction] as a whole percentage. */
    private fun percentFormatter(fraction: Double): String =
        resources.getString(R.string.summary_percent, (fraction * PERCENT).roundToInt())
}

private const val PERCENT = 100

/** A step of [meters], in inches in imperial, as a step is measured there. */
private fun stepLengthText(resources: Resources, meters: Double, unitSystem: UnitSystem): String {
    val inches = meters / METERS_PER_INCH
    return when (unitSystem) {
        UnitSystem.IMPERIAL -> resources.getString(R.string.summary_inches, inches)
        else -> resources.getString(R.string.summary_meters, meters)
    }
}

private const val METERS_PER_INCH = 0.0254

@PreviewLightDark
@Composable
private fun SummaryMetricsPreview() = Theme {
    Surface {
        SummaryMetrics(
            summaryUiState(
                previewWorkouts,
                Period.of(PeriodSize.WEEK, previewToday, previewToday, DayOfWeek.MONDAY),
                previewToday,
                SummaryDisplay(UnitSystem.METRIC, Measure.Distance),
                periodHourlyMinutes = null,
            ),
        )
    }
}
