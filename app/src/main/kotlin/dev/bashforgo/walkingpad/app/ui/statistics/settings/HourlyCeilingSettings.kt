package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.AnimatedPresence
import dev.bashforgo.walkingpad.app.ui.Disclosure
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewStatisticsSettingsUiState
import dev.bashforgo.walkingpad.app.ui.statistics.charts.HourlyTotalsChart
import dev.bashforgo.walkingpad.app.ui.statistics.charts.WorkoutLengthHistogramChart
import dev.bashforgo.walkingpad.app.ui.statistics.summary.summaryUiState
import dev.bashforgo.walkingpad.app.ui.statistics.text.MeasureText

/**
 * The hourly ceilings of [statisticsSettingsUiState], distance in the panel's unit and steps, a
 * [Disclosure] collapsed to a strip of their values; [expanded], what they do, then a slider each,
 * which charts take it now, and those charts' examples. A ceiling no chart takes is disabled.
 */
@Composable
fun HourlyCeilingSettings(
    statisticsSettingsUiState: StatisticsSettingsUiState,
    onDistanceHourlyCeilingChange: (Long) -> Unit,
    onDistanceHourlyCeilingResetToDefault: () -> Unit,
    onStepsHourlyCeilingChange: (Long) -> Unit,
    onStepsHourlyCeilingResetToDefault: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    val unitSystem = statisticsSettingsUiState.unitSystem
    val summaryUiState = statisticsSettingsUiState.statisticsSettingsExamples?.summaryUiState
    val distanceHourlyCeiling = statisticsSettingsUiState.distanceHourlyCeiling
    val stepsHourlyCeiling = statisticsSettingsUiState.stepsHourlyCeiling

    @Composable
    fun RowScope.HourlyCeilingValue(hourlyCeilingSetting: HourlyCeilingSetting) {
        val alpha = if (hourlyCeilingSetting.isUsed) 1f else DISABLED_ALPHA
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(MEASURE_STRING_IDS.getValue(hourlyCeilingSetting.measure)),
                color = LocalContentColor.current.copy(alpha = alpha),
                style = MaterialTheme.typography.bodySmall,
            )
            MeasureText(
                hourlyCeilingSetting.amount,
                unitSystem,
                color = LocalContentColor.current.copy(alpha = alpha),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }

    @Composable
    fun HourlyCeiling(
        hourlyCeilingSetting: HourlyCeilingSetting,
        onValueChange: (Long) -> Unit,
        onResetToDefault: () -> Unit,
    ) {
        val timeOfDay = stringResource(R.string.statistics_settings_time_of_day)
        val workoutLength = stringResource(R.string.statistics_settings_workout_length)
        val labelText = stringResource(MEASURE_STRING_IDS.getValue(hourlyCeilingSetting.measure))
        val blurbText = when {
            hourlyCeilingSetting.isShadedChartMeasure &&
                hourlyCeilingSetting.isWorkoutLengthMeasure ->
                stringResource(R.string.statistics_settings_used_in_both, timeOfDay, workoutLength)

            hourlyCeilingSetting.isShadedChartMeasure ->
                stringResource(R.string.statistics_settings_used_in, timeOfDay)

            hourlyCeilingSetting.isWorkoutLengthMeasure ->
                stringResource(R.string.statistics_settings_used_in, workoutLength)

            else -> stringResource(R.string.statistics_settings_not_used, labelText)
        }
        Column {
            HourlyCeilingSlider(
                labelText,
                hourlyCeilingSetting,
                unitSystem,
                onValueChange,
                onResetToDefault,
                enabled = hourlyCeilingSetting.isUsed,
            )
            Text(
                blurbText,
                Modifier.padding(top = Spacing.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            AnimatedPresence(
                summaryUiState?.hourlyTotals?.takeIf { hourlyCeilingSetting.isShadedChartMeasure },
                contentPadding = EXAMPLE_PADDING,
            ) { hourlyTotals -> SettingExample { HourlyTotalsChart(hourlyTotals, unitSystem) } }
            AnimatedPresence(
                summaryUiState?.workoutLengthHistogram?.takeIf {
                    hourlyCeilingSetting.isWorkoutLengthMeasure
                },
                contentPadding = EXAMPLE_PADDING,
            ) { workoutLengthHistogram ->
                SettingExample { WorkoutLengthHistogramChart(workoutLengthHistogram, unitSystem) }
            }
        }
    }
    Disclosure(
        stringResource(R.string.statistics_settings_hourly_ceilings),
        expanded,
        onExpandedChange,
        collapsedContent = {
            Row(Modifier.fillMaxWidth()) {
                HourlyCeilingValue(distanceHourlyCeiling)
                HourlyCeilingValue(stepsHourlyCeiling)
            }
        },
        modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge)) {
            Text(
                stringResource(R.string.statistics_settings_hourly_ceilings_blurb),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            HourlyCeiling(
                distanceHourlyCeiling,
                onDistanceHourlyCeilingChange,
                onDistanceHourlyCeilingResetToDefault,
            )
            HourlyCeiling(
                stepsHourlyCeiling,
                onStepsHourlyCeilingChange,
                onStepsHourlyCeilingResetToDefault,
            )
        }
    }
}

/** An example's gap to the blurb above it, inside its animation. */
private val EXAMPLE_PADDING = PaddingValues(top = Spacing.Large)

/** Material's alpha for disabled content: a ceiling no chart takes. */
private const val DISABLED_ALPHA = 0.38f

@PreviewLightDark
@Composable
private fun CollapsedPreview() = Theme {
    Surface {
        HourlyCeilingSettings(
            previewStatisticsSettingsUiState,
            onDistanceHourlyCeilingChange = {},
            onDistanceHourlyCeilingResetToDefault = {},
            onStepsHourlyCeilingChange = {},
            onStepsHourlyCeilingResetToDefault = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ExpandedPreview() = Theme {
    Surface {
        var expanded by remember { mutableStateOf(true) }
        HourlyCeilingSettings(
            previewStatisticsSettingsUiState,
            onDistanceHourlyCeilingChange = {},
            onDistanceHourlyCeilingResetToDefault = {},
            onStepsHourlyCeilingChange = {},
            onStepsHourlyCeilingResetToDefault = {},
            expanded = expanded,
            onExpandedChange = { isExpanded -> expanded = isExpanded },
        )
    }
}
