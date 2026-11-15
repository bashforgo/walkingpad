package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.lib.model.UnitSystem

/**
 * The hourly ceilings of [statisticsSettingsUiState] under their label, as every setting: distance,
 * in the panel's unit, and steps, each with its reset to default, then what they're for, dim.
 */
@Composable
fun HourlyCeilingSettings(
    statisticsSettingsUiState: StatisticsSettingsUiState,
    onDistanceHourlyCeilingChange: (Double) -> Unit,
    onDistanceHourlyCeilingResetToDefault: () -> Unit,
    onStepsHourlyCeilingChange: (Double) -> Unit,
    onStepsHourlyCeilingResetToDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Labeled(stringResource(R.string.statistics_settings_hourly_ceilings), modifier) {
        HourlyCeilingField(
            stringResource(R.string.statistics_settings_distance),
            statisticsSettingsUiState.distanceHourlyCeiling,
            stringResource(distanceUnitOf(statisticsSettingsUiState.unitSystem)),
            onDistanceHourlyCeilingChange,
            onDistanceHourlyCeilingResetToDefault,
        )
        HourlyCeilingField(
            stringResource(R.string.statistics_settings_steps),
            statisticsSettingsUiState.stepsHourlyCeiling,
            stringResource(R.string.statistics_settings_steps_unit),
            onStepsHourlyCeilingChange,
            onStepsHourlyCeilingResetToDefault,
        )
        Text(
            stringResource(R.string.statistics_settings_hourly_ceilings_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** The unit of a distance in [unitSystem], as the panel shows it. */
private fun distanceUnitOf(unitSystem: UnitSystem): Int = if (unitSystem == UnitSystem.IMPERIAL) {
    R.string.statistics_settings_mi
} else {
    R.string.statistics_settings_km
}

@PreviewLightDark
@Composable
private fun HourlyCeilingSettingsPreview() = Theme {
    Surface {
        HourlyCeilingSettings(
            StatisticsSettingsUiState(
                StatisticsSettingsState(hourlyCeilings = HourlyCeilings(numberOfSteps = 5000)),
                UnitSystem.IMPERIAL,
            ),
            onDistanceHourlyCeilingChange = {},
            onDistanceHourlyCeilingResetToDefault = {},
            onStepsHourlyCeilingChange = {},
            onStepsHourlyCeilingResetToDefault = {},
        )
    }
}
