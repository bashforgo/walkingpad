package dev.bashforgo.walkingpad.app.ui.statistics.summary

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkouts
import dev.bashforgo.walkingpad.app.ui.preview.previewSummaryDisplay
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.statistics.bests.BestBoutItem
import dev.bashforgo.walkingpad.app.ui.statistics.bests.BestWorkoutItem
import java.time.DayOfWeek

/**
 * The period's best workout over its best bout, each that's there, each fading in and out as it
 * changes but not as a live workout updates it; the workout of a tapped one goes to
 * [onWorkoutClick].
 */
@Composable
fun SummaryBests(
    summaryUiState: SummaryUiState,
    modifier: Modifier = Modifier,
    onWorkoutClick: (Workout) -> Unit = {},
) {
    val openWorkoutDescription = stringResource(R.string.statistics_open_workout_description)

    /** A best's inset, its tap's ripple across it. */
    val bestModifier = { workout: Workout ->
        Modifier
            .clickable(onClickLabel = openWorkoutDescription) { onWorkoutClick(workout) }
            .padding(start = Spacing.Large, end = Spacing.Large, bottom = Spacing.Large)
    }
    Column(modifier) {
        AnimatedContent(
            summaryUiState,
            contentKey = { shownUiState -> shownUiState.bestWorkout?.workout?.clientRecordId },
        ) { shownUiState ->
            shownUiState.bestWorkout?.let { bestWorkout ->
                BestWorkoutItem(
                    bestWorkout.workout,
                    bestWorkout.dial,
                    bestWorkout.measure,
                    shownUiState.today,
                    shownUiState.unitSystem,
                    bestModifier(bestWorkout.workout),
                    isBestOfAllIndicatorShown = shownUiState.isBestWorkoutOfAllIndicatorShown,
                )
            }
        }
        AnimatedContent(
            summaryUiState,
            contentKey = { shownUiState -> shownUiState.bestBout?.bout?.startedAt },
        ) { shownUiState ->
            shownUiState.bestBout?.let { bestBout ->
                BestBoutItem(
                    bestBout.bout,
                    bestBout.workout,
                    bestBout.measure,
                    shownUiState.unitSystem,
                    bestModifier(bestBout.workout),
                    shownUiState.today,
                    isBestOfAllIndicatorShown = shownUiState.isBestBoutOfAllIndicatorShown,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SummaryBestsPreview() = Theme {
    Surface {
        SummaryBests(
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
