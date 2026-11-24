package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.ui.AnimatedPresence
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewStatisticsSettingsUiState
import dev.bashforgo.walkingpad.app.ui.statistics.charts.DailyTotalsChart
import dev.bashforgo.walkingpad.app.ui.statistics.charts.HourlyTotalsChart
import dev.bashforgo.walkingpad.app.ui.statistics.charts.SpeedTraceChart
import dev.bashforgo.walkingpad.app.ui.statistics.charts.WorkoutLengthHistogramChart
import dev.bashforgo.walkingpad.app.ui.statistics.summary.SummaryUiState
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate

/**
 * The examples of the charts [ceilingSetting] is taken by, from [summaryUiState], the example
 * week's, in [unitSystem], days relative to [today], each coming and going with its chart: the best
 * workout's dial and speed trace, the daily totals, the hourly totals and the workout length
 * histogram. The dial's ceiling circle takes [ceilingSetting]'s value as it's dragged.
 */
@Composable
fun CeilingExamples(
    ceilingSetting: CeilingSetting,
    summaryUiState: SummaryUiState?,
    today: LocalDate,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    val chartKinds = ceilingSetting.chartKinds
    Column(modifier) {
        AnimatedPresence(
            summaryUiState?.bestWorkout?.takeIf { bestWorkout ->
                bestWorkout.dial != null && ChartKind.DIAL in chartKinds
            },
            contentPadding = EXAMPLE_PADDING,
        ) { bestWorkout ->
            val hourlyCeiling = Speed.fromMetersPerHour(ceilingSetting.value)
            SettingExample {
                DialExample(bestWorkout.workout, bestWorkout.dial, hourlyCeiling, unitSystem)
            }
        }
        AnimatedPresence(
            summaryUiState?.bestWorkout?.takeIf { bestWorkout ->
                bestWorkout.speedTrace != null && ChartKind.SPEED_TRACE in chartKinds
            },
            contentPadding = EXAMPLE_PADDING,
        ) { bestWorkout ->
            bestWorkout.speedTrace?.let { speedTrace ->
                SettingExample {
                    SpeedTraceChart(speedTrace, localStartOf(bestWorkout.workout), unitSystem)
                }
            }
        }
        AnimatedPresence(
            summaryUiState?.dailyTotals?.takeIf { ChartKind.DAILY_TOTALS in chartKinds },
            contentPadding = EXAMPLE_PADDING,
        ) { dailyTotals ->
            SettingExample { DailyTotalsChart(dailyTotals, today) }
        }
        AnimatedPresence(
            summaryUiState?.hourlyTotals?.takeIf { ChartKind.HOURLY_TOTALS in chartKinds },
            contentPadding = EXAMPLE_PADDING,
        ) { hourlyTotals -> SettingExample { HourlyTotalsChart(hourlyTotals, unitSystem) } }
        AnimatedPresence(
            summaryUiState?.workoutLengthHistogram?.takeIf {
                ChartKind.WORKOUT_LENGTH_HISTOGRAM in chartKinds
            },
            contentPadding = EXAMPLE_PADDING,
        ) { workoutLengthHistogram ->
            SettingExample { WorkoutLengthHistogramChart(workoutLengthHistogram, unitSystem) }
        }
    }
}

/** An example's gap to what's above it, inside its animation. */
private val EXAMPLE_PADDING = PaddingValues(top = Spacing.Large)

@PreviewLightDark
@Composable
private fun CeilingExamplesPreview() = Theme {
    Surface {
        val statisticsSettingsUiState = previewStatisticsSettingsUiState
        CeilingExamples(
            statisticsSettingsUiState.distanceHourlyCeiling,
            statisticsSettingsUiState.statisticsSettingsExamples?.summaryUiState,
            statisticsSettingsUiState.today,
            statisticsSettingsUiState.unitSystem,
        )
    }
}
