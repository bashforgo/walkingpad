package dev.bashforgo.walkingpad.app.ui.statistics.settings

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.ActionStrip
import dev.bashforgo.walkingpad.app.ui.CloseButton
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.PreviewLandscape
import dev.bashforgo.walkingpad.app.ui.preview.previewStatisticsSettingsUiState

/** The statistics settings, each stored immediately when it changes, closed by [onClose]. */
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
        viewModel::setDailyCeiling,
        viewModel::resetDailyCeilingToDefault,
        onClose,
        modifier,
    )
}

/**
 * An action strip with close, then, once [statisticsSettingsUiState] is read, every statistics
 * setting, scrolling.
 */
@Composable
fun StatisticsSettingsContent(
    statisticsSettingsUiState: StatisticsSettingsUiState?,
    onDayHeaderMeasureChange: (Measure) -> Unit,
    onBestWorkoutMeasureChange: (Measure) -> Unit,
    onWorkoutLengthMeasureChange: (Measure) -> Unit,
    onShadedChartMeasureChange: (Measure) -> Unit,
    onDistanceHourlyCeilingChange: (Long) -> Unit,
    onDistanceHourlyCeilingResetToDefault: () -> Unit,
    onStepsHourlyCeilingChange: (Long) -> Unit,
    onStepsHourlyCeilingResetToDefault: () -> Unit,
    onDailyCeilingChange: (Long) -> Unit,
    onDailyCeilingResetToDefault: () -> Unit,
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
        StatisticsSettingList(
            statisticsSettingsUiState,
            onDayHeaderMeasureChange,
            onBestWorkoutMeasureChange,
            onWorkoutLengthMeasureChange,
            onShadedChartMeasureChange,
            onDistanceHourlyCeilingChange,
            onDistanceHourlyCeilingResetToDefault,
            onStepsHourlyCeilingChange,
            onStepsHourlyCeilingResetToDefault,
            onDailyCeilingChange,
            onDailyCeilingResetToDefault,
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.Large),
        )
    }
}

@PreviewLandscape
@PreviewLightDark
@Composable
private fun StatisticsSettingsContentPreview() = Theme {
    Surface {
        StatisticsSettingsContent(
            previewStatisticsSettingsUiState,
            onDayHeaderMeasureChange = {},
            onBestWorkoutMeasureChange = {},
            onWorkoutLengthMeasureChange = {},
            onShadedChartMeasureChange = {},
            onDistanceHourlyCeilingChange = {},
            onDistanceHourlyCeilingResetToDefault = {},
            onStepsHourlyCeilingChange = {},
            onStepsHourlyCeilingResetToDefault = {},
            onDailyCeilingChange = {},
            onDailyCeilingResetToDefault = {},
            onClose = {},
        )
    }
}
