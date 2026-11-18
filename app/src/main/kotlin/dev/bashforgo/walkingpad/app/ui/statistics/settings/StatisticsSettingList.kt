package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewStatisticsSettingsUiState
import dev.bashforgo.walkingpad.app.ui.statistics.charts.HourlyTotalsChart
import dev.bashforgo.walkingpad.app.ui.statistics.charts.WorkoutLengthHistogramChart
import dev.bashforgo.walkingpad.app.ui.statistics.summary.summaryUiState
import dev.bashforgo.walkingpad.app.ui.statistics.workouts.WorkoutDayHeader

/**
 * Every statistics setting of [statisticsSettingsUiState] in a column: the measure of each chart
 * that takes one, each with an example of the chart as set, then the hourly ceilings of distance,
 * in the panel's unit, and steps. Holds whether the ceilings are expanded.
 */
@Composable
fun StatisticsSettingList(
    statisticsSettingsUiState: StatisticsSettingsUiState,
    onDayHeaderMeasureChange: (Measure) -> Unit,
    onBestWorkoutMeasureChange: (Measure) -> Unit,
    onWorkoutLengthMeasureChange: (Measure) -> Unit,
    onShadedChartMeasureChange: (Measure) -> Unit,
    onDistanceHourlyCeilingChange: (Long) -> Unit,
    onDistanceHourlyCeilingResetToDefault: () -> Unit,
    onStepsHourlyCeilingChange: (Long) -> Unit,
    onStepsHourlyCeilingResetToDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var areHourlyCeilingsExpanded by rememberSaveable { mutableStateOf(false) }
    val statisticsSettingsState = statisticsSettingsUiState.statisticsSettingsState
    val unitSystem = statisticsSettingsUiState.unitSystem
    val today = statisticsSettingsUiState.today
    val statisticsSettingsExamples = statisticsSettingsUiState.statisticsSettingsExamples
    val summaryUiState = statisticsSettingsExamples?.summaryUiState
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge)) {
        MeasureSetting(
            stringResource(R.string.statistics_settings_day_headers),
            stringResource(R.string.statistics_settings_day_headers_blurb),
            statisticsSettingsState.dayHeaderMeasure,
            onDayHeaderMeasureChange,
            statisticsSettingsExamples?.latestWorkoutDay,
        ) { workoutDay ->
            WorkoutDayHeader(
                workoutDay,
                today,
                statisticsSettingsState.dayHeaderMeasure,
                unitSystem,
            )
        }
        MeasureSetting(
            stringResource(R.string.statistics_settings_best_workout),
            stringResource(R.string.statistics_settings_best_workout_blurb),
            statisticsSettingsState.bestWorkoutMeasure,
            onBestWorkoutMeasureChange,
            summaryUiState?.bestWorkout,
        ) { bestWorkout -> BestWorkoutExample(bestWorkout, today, unitSystem) }
        MeasureSetting(
            stringResource(R.string.statistics_settings_workout_length),
            stringResource(R.string.statistics_settings_workout_length_blurb),
            statisticsSettingsState.workoutLengthMeasure,
            onWorkoutLengthMeasureChange,
            summaryUiState?.workoutLengthHistogram,
        ) { workoutLengthHistogram ->
            WorkoutLengthHistogramChart(workoutLengthHistogram, unitSystem)
        }
        MeasureSetting(
            stringResource(R.string.statistics_settings_time_of_day),
            stringResource(R.string.statistics_settings_time_of_day_blurb),
            statisticsSettingsState.shadedChartMeasure,
            onShadedChartMeasureChange,
            summaryUiState?.hourlyTotals,
        ) { hourlyTotals -> HourlyTotalsChart(hourlyTotals, unitSystem) }
        HourlyCeilingSettings(
            statisticsSettingsUiState,
            onDistanceHourlyCeilingChange,
            onDistanceHourlyCeilingResetToDefault,
            onStepsHourlyCeilingChange,
            onStepsHourlyCeilingResetToDefault,
            expanded = areHourlyCeilingsExpanded,
            onExpandedChange = { expanded -> areHourlyCeilingsExpanded = expanded },
        )
    }
}

@PreviewLightDark
@Composable
private fun StatisticsSettingListPreview() = Theme {
    Surface {
        StatisticsSettingList(
            previewStatisticsSettingsUiState,
            onDayHeaderMeasureChange = {},
            onBestWorkoutMeasureChange = {},
            onWorkoutLengthMeasureChange = {},
            onShadedChartMeasureChange = {},
            onDistanceHourlyCeilingChange = {},
            onDistanceHourlyCeilingResetToDefault = {},
            onStepsHourlyCeilingChange = {},
            onStepsHourlyCeilingResetToDefault = {},
        )
    }
}
