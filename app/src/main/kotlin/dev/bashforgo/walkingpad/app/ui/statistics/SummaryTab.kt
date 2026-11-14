package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewToday
import dev.bashforgo.walkingpad.app.ui.previewWorkouts
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.time.DayOfWeek

/** A day, week, month or all time of workouts, summed, against the period before. */
@Composable
fun SummaryTab(modifier: Modifier = Modifier, viewModel: SummaryViewModel = viewModel()) {
    val summaryUiState by viewModel.uiState.collectAsStateWithLifecycle()
    SummaryContent(
        summaryUiState,
        modifier,
        onPeriodSizeSelect = viewModel::selectPeriodSize,
        onPreviousClick = viewModel::showPrevious,
        onNextClick = viewModel::showNext,
    )
}

/**
 * The period's size and name, then its best workout, its metrics and what they're compared
 * with; or, with no workouts, only that. Nothing until [summaryUiState] is read.
 */
@Composable
fun SummaryContent(
    summaryUiState: SummaryUiState?,
    modifier: Modifier = Modifier,
    onPeriodSizeSelect: (PeriodSize) -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
) {
    if (summaryUiState == null) return
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp)
            .animateContentSize(),
    ) {
        PeriodSizeSegmentedButton(
            summaryUiState.period.size,
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            onPeriodSizeSelect,
        )
        PeriodSelector(
            summaryUiState.period,
            summaryUiState.today,
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            summaryUiState.canShowPrevious,
            summaryUiState.canShowNext,
            onPreviousClick,
            onNextClick,
        )
        if (summaryUiState.hasWorkouts) {
            AnimatedContent(
                summaryUiState,
                contentKey = { shownUiState -> shownUiState.bestWorkout?.workout?.clientRecordId },
            ) { shownUiState ->
                shownUiState.bestWorkout?.let { bestWorkout ->
                    BestWorkoutItem(
                        bestWorkout.workout,
                        shownUiState.today,
                        shownUiState.unitSystem,
                        isBestOfAllIndicatorShown = shownUiState.isBestOfAllIndicatorShown,
                    )
                }
            }
            SummaryMetrics(summaryUiState, Modifier.padding(16.dp))
            summaryUiState.comparedDateRange?.let { comparedDateRange ->
                ComparedWithText(
                    comparedDateRange,
                    summaryUiState.today,
                    Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            val noWorkoutsText = when (summaryUiState.period) {
                Period.AllTime -> R.string.statistics_no_workouts
                is Period.Bounded -> R.string.summary_no_workouts
            }
            Text(
                stringResource(noWorkoutsText),
                Modifier.fillMaxWidth().padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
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
                emptyList(),
                SummarySelection(PeriodSize.MONTH, previewToday),
                previewToday,
                DayOfWeek.MONDAY,
                UnitSystem.METRIC,
            ),
        )
    }
}

private fun previewSummaryUiState(periodSize: PeriodSize) = summaryUiState(
    previewWorkouts,
    SummarySelection(periodSize, previewToday),
    previewToday,
    DayOfWeek.MONDAY,
    UnitSystem.METRIC,
)
