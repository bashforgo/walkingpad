package dev.bashforgo.walkingpad.app.ui.statistics.settings

import android.icu.text.ListFormatter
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.AnimatedPresence
import dev.bashforgo.walkingpad.app.ui.Disclosure
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewStatisticsSettingsUiState
import dev.bashforgo.walkingpad.app.ui.statistics.charts.DailyTotalsChart
import dev.bashforgo.walkingpad.app.ui.statistics.charts.HourlyTotalsChart
import dev.bashforgo.walkingpad.app.ui.statistics.charts.WorkoutLengthHistogramChart
import dev.bashforgo.walkingpad.app.ui.statistics.text.MeasureText
import dev.bashforgo.walkingpad.app.units.Speed

/**
 * The ceilings of [statisticsSettingsUiState]: the hourly ones, distance in the panel's unit and
 * steps, and the daily one, a [Disclosure] collapsed to a strip of their values; [expanded], what
 * they do, then a slider each, which charts take it now, and those charts' examples. A ceiling no
 * chart takes is disabled.
 */
@Composable
fun CeilingSettings(
    statisticsSettingsUiState: StatisticsSettingsUiState,
    onDistanceHourlyCeilingChange: (Long) -> Unit,
    onDistanceHourlyCeilingResetToDefault: () -> Unit,
    onStepsHourlyCeilingChange: (Long) -> Unit,
    onStepsHourlyCeilingResetToDefault: () -> Unit,
    onDailyCeilingChange: (Long) -> Unit,
    onDailyCeilingResetToDefault: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    val unitSystem = statisticsSettingsUiState.unitSystem
    val today = statisticsSettingsUiState.today
    val summaryUiState = statisticsSettingsUiState.statisticsSettingsExamples?.summaryUiState
    val distanceHourlyCeiling = statisticsSettingsUiState.distanceHourlyCeiling
    val stepsHourlyCeiling = statisticsSettingsUiState.stepsHourlyCeiling
    val dailyCeiling = statisticsSettingsUiState.dailyCeiling
    val dailyCeilingText = stringResource(R.string.statistics_settings_daily_ceiling)

    @Composable
    fun RowScope.CeilingValue(labelText: String, ceilingSetting: CeilingSetting) {
        val alpha = if (ceilingSetting.isUsed) 1f else DISABLED_ALPHA
        Column(Modifier.weight(1f)) {
            Text(
                labelText,
                color = LocalContentColor.current.copy(alpha = alpha),
                style = MaterialTheme.typography.bodySmall,
            )
            MeasureText(
                ceilingSetting.amount,
                unitSystem,
                color = LocalContentColor.current.copy(alpha = alpha),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }

    @Composable
    fun Ceiling(
        labelText: String,
        ceilingSetting: CeilingSetting,
        onValueChange: (Long) -> Unit,
        onResetToDefault: () -> Unit,
    ) {
        val resources = LocalResources.current
        val locale = LocalConfiguration.current.locales[0]
        val blurbText = if (ceilingSetting.isUsed) {
            val chartNames = ChartKind.entries
                .filter { chartKind -> chartKind in ceilingSetting.chartKinds }
                .map { chartKind -> resources.getString(chartKind.nameStringId) }
            val formattedChartNames = ListFormatter.getInstance(locale).format(chartNames)
            stringResource(R.string.statistics_settings_used_in, formattedChartNames)
        } else {
            stringResource(R.string.statistics_settings_not_used, labelText)
        }
        Column {
            CeilingSlider(
                labelText,
                ceilingSetting,
                unitSystem,
                onValueChange,
                onResetToDefault,
                enabled = ceilingSetting.isUsed,
            )
            Text(
                blurbText,
                Modifier.padding(top = Spacing.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            AnimatedPresence(
                summaryUiState?.bestWorkout?.takeIf { bestWorkout ->
                    bestWorkout.dial != null && ChartKind.DIAL in ceilingSetting.chartKinds
                },
                contentPadding = EXAMPLE_PADDING,
            ) { bestWorkout ->
                val hourlyCeiling = Speed.fromMetersPerHour(ceilingSetting.value)
                SettingExample {
                    DialExample(bestWorkout.workout, bestWorkout.dial, hourlyCeiling, unitSystem)
                }
            }
            AnimatedPresence(
                summaryUiState?.dailyTotals?.takeIf {
                    ChartKind.DAILY_TOTALS in ceilingSetting.chartKinds
                },
                contentPadding = EXAMPLE_PADDING,
            ) { dailyTotals -> SettingExample { DailyTotalsChart(dailyTotals, today) } }
            AnimatedPresence(
                summaryUiState?.hourlyTotals?.takeIf {
                    ChartKind.HOURLY_TOTALS in ceilingSetting.chartKinds
                },
                contentPadding = EXAMPLE_PADDING,
            ) { hourlyTotals -> SettingExample { HourlyTotalsChart(hourlyTotals, unitSystem) } }
            AnimatedPresence(
                summaryUiState?.workoutLengthHistogram?.takeIf {
                    ChartKind.WORKOUT_LENGTH_HISTOGRAM in ceilingSetting.chartKinds
                },
                contentPadding = EXAMPLE_PADDING,
            ) { workoutLengthHistogram ->
                SettingExample { WorkoutLengthHistogramChart(workoutLengthHistogram, unitSystem) }
            }
        }
    }

    val distanceText = stringResource(MEASURE_STRING_IDS.getValue(distanceHourlyCeiling.measure))
    val stepsText = stringResource(MEASURE_STRING_IDS.getValue(stepsHourlyCeiling.measure))
    Disclosure(
        stringResource(R.string.statistics_settings_ceilings),
        expanded,
        onExpandedChange,
        collapsedContent = {
            Row(Modifier.fillMaxWidth()) {
                CeilingValue(distanceText, distanceHourlyCeiling)
                CeilingValue(stepsText, stepsHourlyCeiling)
                CeilingValue(dailyCeilingText, dailyCeiling)
            }
        },
        modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge)) {
            Text(
                stringResource(R.string.statistics_settings_ceilings_blurb),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Ceiling(
                distanceText,
                distanceHourlyCeiling,
                onDistanceHourlyCeilingChange,
                onDistanceHourlyCeilingResetToDefault,
            )
            Ceiling(
                stepsText,
                stepsHourlyCeiling,
                onStepsHourlyCeilingChange,
                onStepsHourlyCeilingResetToDefault,
            )
            Ceiling(
                dailyCeilingText,
                dailyCeiling,
                onDailyCeilingChange,
                onDailyCeilingResetToDefault,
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
        CeilingSettings(
            previewStatisticsSettingsUiState,
            onDistanceHourlyCeilingChange = {},
            onDistanceHourlyCeilingResetToDefault = {},
            onStepsHourlyCeilingChange = {},
            onStepsHourlyCeilingResetToDefault = {},
            onDailyCeilingChange = {},
            onDailyCeilingResetToDefault = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ExpandedPreview() = Theme {
    Surface {
        var expanded by remember { mutableStateOf(true) }
        CeilingSettings(
            previewStatisticsSettingsUiState,
            onDistanceHourlyCeilingChange = {},
            onDistanceHourlyCeilingResetToDefault = {},
            onStepsHourlyCeilingChange = {},
            onStepsHourlyCeilingResetToDefault = {},
            onDailyCeilingChange = {},
            onDailyCeilingResetToDefault = {},
            expanded = expanded,
            onExpandedChange = { isExpanded -> expanded = isExpanded },
        )
    }
}
