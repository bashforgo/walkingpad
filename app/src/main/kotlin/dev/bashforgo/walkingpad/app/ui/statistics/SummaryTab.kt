package dev.bashforgo.walkingpad.app.ui.statistics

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewHourlyMinutes
import dev.bashforgo.walkingpad.app.ui.previewToday
import dev.bashforgo.walkingpad.app.ui.previewWorkouts
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.time.DayOfWeek

/** A day, week, month or all time of workouts, summed, against its compared range. */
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
 * The period's size and name, then its best workout, its charts, its metrics and what they're
 * compared with; or, with no workouts, only that. Nothing until [summaryUiState] is read.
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
            .padding(vertical = 16.dp),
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
        AnimatedContent(summaryUiState, contentKey = SummaryUiState::hasWorkouts) { shownUiState ->
            if (shownUiState.hasWorkouts) {
                SummarySections(shownUiState)
            } else {
                NoWorkoutsText(
                    shownUiState.period,
                    Modifier.fillMaxWidth().padding(16.dp),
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
                emptyList(),
                Period.of(PeriodSize.MONTH, previewToday, previewToday, DayOfWeek.MONDAY),
                previewToday,
                SummaryDisplay(UnitSystem.METRIC, Measure.Distance),
                periodHourlyMinutes = null,
            ),
        )
    }
}

private fun previewSummaryUiState(periodSize: PeriodSize): SummaryUiState {
    val period = Period.of(periodSize, previewToday, previewToday, DayOfWeek.MONDAY)
    return summaryUiState(
        previewWorkouts,
        period,
        previewToday,
        SummaryDisplay(UnitSystem.METRIC, Measure.Distance),
        PeriodHourlyMinutes(period, previewHourlyMinutes),
    )
}
