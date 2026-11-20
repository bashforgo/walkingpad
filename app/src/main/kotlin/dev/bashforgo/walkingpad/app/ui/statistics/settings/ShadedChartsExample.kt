package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.generic.Loadable
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.HourlyTotals
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewStatisticsSettingsUiState
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.statistics.charts.DailyTotalsChart
import dev.bashforgo.walkingpad.app.ui.statistics.charts.HourlyTotalsChart
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate

/**
 * The shaded charts as an example, each that's there: the [dailyTotals], days relative to [today],
 * over the [hourlyTotals], in [unitSystem].
 */
@Composable
fun ShadedChartsExample(
    dailyTotals: DailyTotals?,
    hourlyTotals: Loadable<HourlyTotals>?,
    today: LocalDate,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge)) {
        dailyTotals?.let { shownDailyTotals -> DailyTotalsChart(shownDailyTotals, today) }
        hourlyTotals?.let { shownHourlyTotals -> HourlyTotalsChart(shownHourlyTotals, unitSystem) }
    }
}

@PreviewLightDark
@Composable
private fun ShadedChartsExamplePreview() = Theme {
    Surface {
        val summaryUiState =
            previewStatisticsSettingsUiState.statisticsSettingsExamples?.summaryUiState
        ShadedChartsExample(
            summaryUiState?.dailyTotals,
            summaryUiState?.hourlyTotals,
            previewToday,
            UnitSystem.METRIC,
        )
    }
}
