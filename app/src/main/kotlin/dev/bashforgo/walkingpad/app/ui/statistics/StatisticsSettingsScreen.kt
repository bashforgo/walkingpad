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

/** The statistics' settings, each stored as soon as it changes, closed by [onClose]. */
@Composable
fun StatisticsSettingsScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StatisticsSettingsViewModel = viewModel(),
) {
    val statisticsSettingsState by viewModel.uiState.collectAsStateWithLifecycle()
    StatisticsSettingsContent(
        statisticsSettingsState,
        viewModel::setDayHeaderMeasure,
        viewModel::setBestWorkoutMeasure,
        onClose,
        modifier,
    )
}

/**
 * An action strip with close, then the measure of each chart that takes one, disabled
 * until [statisticsSettingsState] is read.
 */
@Composable
fun StatisticsSettingsContent(
    statisticsSettingsState: StatisticsSettingsState?,
    onDayHeaderMeasureChange: (Measure) -> Unit,
    onBestWorkoutMeasureChange: (Measure) -> Unit,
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
                statisticsSettingsState?.dayHeaderMeasure,
                onSelect = onDayHeaderMeasureChange,
            )
            LabeledSegmentedButton(
                stringResource(R.string.statistics_settings_best_workout),
                MEASURE_OPTIONS,
                statisticsSettingsState?.bestWorkoutMeasure,
                onSelect = onBestWorkoutMeasureChange,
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
            StatisticsSettingsState(bestWorkoutMeasure = Measure.Duration),
            onDayHeaderMeasureChange = {},
            onBestWorkoutMeasureChange = {},
            onClose = {},
        )
    }
}
