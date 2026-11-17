package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.AnimatedPresence
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewSummaryDisplay
import dev.bashforgo.walkingpad.app.ui.previewToday
import dev.bashforgo.walkingpad.app.ui.previewWorkoutHourBoundaries
import dev.bashforgo.walkingpad.app.ui.previewWorkouts
import java.time.DayOfWeek

/**
 * The best workout, the charts, the metrics and what they're compared with, each with its own
 * spacing; a section that comes or goes animates its own space, so the ones below move with it.
 */
@Composable
fun SummarySections(summaryUiState: SummaryUiState, modifier: Modifier = Modifier) {
    Column(modifier) {
        AnimatedContent(
            summaryUiState,
            contentKey = { shownUiState -> shownUiState.bestWorkout?.workout?.clientRecordId },
        ) { shownUiState ->
            shownUiState.bestWorkout?.let { bestWorkout ->
                BestWorkoutItem(
                    bestWorkout.workout,
                    bestWorkout.measure,
                    shownUiState.today,
                    shownUiState.unitSystem,
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    isBestOfAllIndicatorShown = shownUiState.isBestOfAllIndicatorShown,
                )
            }
        }
        AnimatedPresence(summaryUiState.workoutLengthHistogram) { workoutLengthHistogram ->
            WorkoutLengthHistogramChart(
                workoutLengthHistogram,
                summaryUiState.unitSystem,
                Modifier.padding(16.dp),
            )
        }
        AnimatedPresence(summaryUiState.hourlyTotals) { hourlyTotals ->
            HourlyTotalsChart(
                hourlyTotals,
                summaryUiState.unitSystem,
                Modifier.padding(16.dp),
            )
        }
        SummaryMetrics(summaryUiState, Modifier.padding(16.dp))
        AnimatedPresence(summaryUiState.comparedDateRange) { comparedDateRange ->
            ComparedWithText(
                comparedDateRange,
                summaryUiState.today,
                Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SummarySectionsPreview() = Theme {
    Surface {
        val period = Period.of(PeriodSize.WEEK, previewToday, previewToday, DayOfWeek.MONDAY)
        SummarySections(
            summaryUiState(
                previewWorkouts,
                period,
                previewToday,
                previewSummaryDisplay,
                PeriodHourBoundaries(period, previewWorkoutHourBoundaries),
            ),
        )
    }
}
