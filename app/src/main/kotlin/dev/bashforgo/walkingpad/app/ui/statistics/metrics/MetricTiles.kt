package dev.bashforgo.walkingpad.app.ui.statistics.metrics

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
import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.statistics.PeriodSummary
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkouts
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * The tiles of [metrics], two side by side in their order, a last one alone in the left half;
 * [leadingMetric], where given, alone above them: the one layout of every metric tile.
 */
@Composable
fun MetricTiles(
    metrics: List<Metric>,
    modifier: Modifier = Modifier,
    leadingMetric: Metric? = null,
) {
    val leadingMetricAlone = listOfNotNull(leadingMetric?.let(::listOf))
    val metricsSideBySide = leadingMetricAlone + metrics.chunked(NUMBER_OF_METRICS_SIDE_BY_SIDE)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        metricsSideBySide.forEach { sideBySideMetrics ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                sideBySideMetrics.forEach { metric ->
                    MetricTile(
                        stringResource(metric.labelStringId),
                        metric.formattedValue ?: stringResource(R.string.metrics_no_value),
                        metric.value ?: 0.0,
                        Modifier.weight(1f),
                        metric.change,
                    )
                }
                repeat(NUMBER_OF_METRICS_SIDE_BY_SIDE - sideBySideMetrics.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** How many tiles sit side by side; fewer take their places, the rest left empty. */
private const val NUMBER_OF_METRICS_SIDE_BY_SIDE = 2

@PreviewLightDark
@Composable
private fun MetricTilesPreview() = Theme {
    Surface {
        val periodSummary = PeriodSummary.fromSegmentedWorkouts(previewSegmentedWorkouts)
        val totalsMetrics = TotalsMetrics(
            LocalResources.current,
            Consecutive(previous = null, periodSummary),
            UnitSystem.METRIC,
        )
        MetricTiles(totalsMetrics.list, leadingMetric = totalsMetrics.numberOfWorkouts)
    }
}
