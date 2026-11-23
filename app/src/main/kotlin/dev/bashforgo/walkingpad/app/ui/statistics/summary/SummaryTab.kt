package dev.bashforgo.walkingpad.app.ui.statistics.summary

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkouts
import dev.bashforgo.walkingpad.app.ui.preview.previewSummaryDisplay
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkoutHourBoundaries
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * A day, week, month or all time of workouts, summed, against its compared range. The workout of
 * a tapped best workout or best bout goes to [onWorkoutClick].
 */
@Composable
fun SummaryTab(
    onWorkoutClick: (Workout) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SummaryViewModel = viewModel(),
) {
    val summaryUiState by viewModel.uiState.collectAsStateWithLifecycle()
    SummaryContent(
        summaryUiState,
        modifier,
        onPeriodSizeSelect = viewModel::selectPeriodSize,
        onPreviousClick = viewModel::showPrevious,
        onNextClick = viewModel::showNext,
        onDateClick = viewModel::showSmallerPeriod,
        onWorkoutClick = onWorkoutClick,
    )
}

/**
 * The period's size and name, then its best workout and best bout, its charts, its metrics and
 * what they're compared with; or, with no workouts, only that. Nothing until [summaryUiState] is
 * read. A tap on a day of the heatmap gives [onDateClick] its date; the workout of a tapped best
 * workout or best bout goes to [onWorkoutClick].
 */
@Composable
fun SummaryContent(
    summaryUiState: SummaryUiState?,
    modifier: Modifier = Modifier,
    onPeriodSizeSelect: (PeriodSize) -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onDateClick: (LocalDate) -> Unit = {},
    onWorkoutClick: (Workout) -> Unit = {},
) {
    if (summaryUiState == null) return
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = Spacing.Large),
    ) {
        PeriodSizeSegmentedButton(
            summaryUiState.period.size,
            Modifier.fillMaxWidth().padding(horizontal = Spacing.Large),
            onPeriodSizeSelect,
        )
        PeriodSelector(
            summaryUiState.period,
            summaryUiState.today,
            Modifier.fillMaxWidth().padding(horizontal = Spacing.Small),
            summaryUiState.canShowPrevious,
            summaryUiState.canShowNext,
            onPreviousClick,
            onNextClick,
        )
        AnimatedContent(summaryUiState, contentKey = SummaryUiState::hasWorkouts) { shownUiState ->
            if (shownUiState.hasWorkouts) {
                SummarySections(
                    shownUiState,
                    onDateClick = onDateClick,
                    onWorkoutClick = onWorkoutClick,
                )
            } else {
                NoWorkoutsText(
                    shownUiState.period,
                    Modifier.fillMaxWidth().padding(Spacing.Large),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SummaryContentPreview() = Theme {
    Surface { SummaryContent(previewSummaryUiState(PeriodSize.WEEK)) }
}

@PreviewLightDark
@Composable
private fun DayPreview() = Theme {
    Surface { SummaryContent(previewSummaryUiState(PeriodSize.DAY)) }
}

@PreviewLightDark
@Composable
private fun NoWorkoutsPreview() = Theme {
    Surface {
        SummaryContent(
            summaryUiState(
                SegmentedWorkouts(
                    emptyList(),
                    emptyMap(),
                    emptyMap(),
                    openSegmentedWorkout = null,
                ),
                Period.of(PeriodSize.MONTH, previewToday, previewToday, DayOfWeek.MONDAY),
                previewToday,
                previewSummaryDisplay,
                periodHourBoundaries = null,
            ),
        )
    }
}

private fun previewSummaryUiState(periodSize: PeriodSize): SummaryUiState {
    val period = Period.of(periodSize, previewToday, previewToday, DayOfWeek.MONDAY)
    return summaryUiState(
        previewSegmentedWorkouts,
        period,
        previewToday,
        previewSummaryDisplay,
        PeriodHourBoundaries(period, previewWorkoutHourBoundaries),
    )
}
