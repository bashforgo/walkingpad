package dev.bashforgo.walkingpad.app.ui.statistics.summary

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkouts
import dev.bashforgo.walkingpad.app.ui.preview.previewSummaryDisplay
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.statistics.metrics.MetricTiles
import dev.bashforgo.walkingpad.app.ui.statistics.metrics.TotalsMetrics
import java.time.DayOfWeek

/**
 * The Summary's metric tiles, the number of workouts alone above the others, each with its change
 * from the compared range's.
 */
@Composable
fun SummaryMetrics(summaryUiState: SummaryUiState, modifier: Modifier = Modifier) {
    val totalsMetrics = TotalsMetrics(
        LocalResources.current,
        summaryUiState.summaries,
        summaryUiState.unitSystem,
    )
    MetricTiles(totalsMetrics.list, modifier, leadingMetric = totalsMetrics.numberOfWorkouts)
}

@PreviewLightDark
@Composable
private fun SummaryMetricsPreview() = Theme {
    Surface {
        SummaryMetrics(
            summaryUiState(
                previewSegmentedWorkouts,
                Period.of(PeriodSize.WEEK, previewToday, previewToday, DayOfWeek.MONDAY),
                previewToday,
                previewSummaryDisplay,
                periodHourBoundaries = null,
            ),
        )
    }
}
