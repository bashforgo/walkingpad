package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.ui.ActionStrip
import dev.bashforgo.walkingpad.app.ui.CloseButton
import dev.bashforgo.walkingpad.app.ui.LabeledSegmentedButton
import dev.bashforgo.walkingpad.app.ui.PreviewLandscape
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.units.UnitSystem

/** The statistics' settings, each stored as soon as it changes, closed by [onClose]. */
@Composable
fun StatisticsSettingsScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StatisticsSettingsViewModel = viewModel(),
) {
    val statisticsSettingsUiState by viewModel.uiState.collectAsStateWithLifecycle()
    StatisticsSettingsContent(
        statisticsSettingsUiState,
        viewModel::setDayHeaderMeasure,
        viewModel::setBestWorkoutMeasure,
        viewModel::setWorkoutLengthMeasure,
        viewModel::setShadedChartMeasure,
        viewModel::setDistanceHourlyCeiling,
        viewModel::resetDistanceHourlyCeilingToDefault,
        viewModel::setStepsHourlyCeiling,
        viewModel::resetStepsHourlyCeilingToDefault,
        onClose,
        modifier,
    )
}

/**
 * An action strip with close, then, once [statisticsSettingsUiState] is read, the measure of each
 * chart that takes one and the hourly ceilings of distance, in the panel's unit, and steps.
 */
@Composable
fun StatisticsSettingsContent(
    statisticsSettingsUiState: StatisticsSettingsUiState?,
    onDayHeaderMeasureChange: (Measure) -> Unit,
    onBestWorkoutMeasureChange: (Measure) -> Unit,
    onWorkoutLengthMeasureChange: (Measure) -> Unit,
    onShadedChartMeasureChange: (Measure) -> Unit,
    onDistanceHourlyCeilingChange: (Double) -> Unit,
    onDistanceHourlyCeilingResetToDefault: () -> Unit,
    onStepsHourlyCeilingChange: (Double) -> Unit,
    onStepsHourlyCeilingResetToDefault: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        ActionStrip(
            actions = {
                CloseButton(stringResource(R.string.statistics_settings_close), onClose)
            },
        ) {
            Text(
                stringResource(R.string.statistics_settings),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
        }
        statisticsSettingsUiState ?: return@Column
        val statisticsSettingsState = statisticsSettingsUiState.statisticsSettingsState
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            LabeledSegmentedButton(
                stringResource(R.string.statistics_settings_day_headers),
                MEASURE_OPTIONS,
                statisticsSettingsState.dayHeaderMeasure,
                onSelect = onDayHeaderMeasureChange,
            )
            LabeledSegmentedButton(
                stringResource(R.string.statistics_settings_best_workout),
                MEASURE_OPTIONS,
                statisticsSettingsState.bestWorkoutMeasure,
                onSelect = onBestWorkoutMeasureChange,
            )
            LabeledSegmentedButton(
                stringResource(R.string.statistics_settings_workout_length),
                MEASURE_OPTIONS,
                statisticsSettingsState.workoutLengthMeasure,
                onSelect = onWorkoutLengthMeasureChange,
            )
            LabeledSegmentedButton(
                stringResource(R.string.statistics_settings_time_of_day),
                MEASURE_OPTIONS,
                statisticsSettingsState.shadedChartMeasure,
                onSelect = onShadedChartMeasureChange,
            )
            HourlyCeilingSettings(
                statisticsSettingsUiState,
                onDistanceHourlyCeilingChange,
                onDistanceHourlyCeilingResetToDefault,
                onStepsHourlyCeilingChange,
                onStepsHourlyCeilingResetToDefault,
            )
        }
    }
}

private val MEASURE_OPTIONS: Map<Measure, Int> = mapOf(
    Measure.Distance to R.string.statistics_settings_distance,
    Measure.Duration to R.string.statistics_settings_duration,
    Measure.Steps to R.string.statistics_settings_steps,
)

@PreviewLandscape
@PreviewLightDark
@Composable
private fun StatisticsSettingsContentPreview() = Theme {
    Surface {
        StatisticsSettingsContent(
            StatisticsSettingsUiState(
                StatisticsSettingsState(bestWorkoutMeasure = Measure.Duration),
                UnitSystem.METRIC,
            ),
            onDayHeaderMeasureChange = {},
            onBestWorkoutMeasureChange = {},
            onWorkoutLengthMeasureChange = {},
            onShadedChartMeasureChange = {},
            onDistanceHourlyCeilingChange = {},
            onDistanceHourlyCeilingResetToDefault = {},
            onStepsHourlyCeilingChange = {},
            onStepsHourlyCeilingResetToDefault = {},
            onClose = {},
        )
    }
}
