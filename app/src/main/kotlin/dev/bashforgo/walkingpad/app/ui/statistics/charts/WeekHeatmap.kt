package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewDailyTotalsOf
import java.time.LocalDate

/**
 * A week's [dailyTotals] as a heatmap, a heat strip of days: a cell per day in date order, shaded
 * by its level and as tall as its height (its shade absolute, its height relative), in the level
 * outline, over [DayOfWeekLabels]. A tap on a day gives [onDateClick] its date.
 */
@Composable
fun WeekHeatmap(
    dailyTotals: DailyTotals,
    modifier: Modifier = Modifier,
    onDateClick: (LocalDate) -> Unit = {},
) {
    val dates = dailyTotals.dates
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        LevelOutline(LevelOutlineDefaults.StripShape, Modifier.fillMaxWidth()) {
            LevelGrid(
                listOf(dailyTotals.cells),
                LevelGridColumns(dates.size),
                Modifier.fillMaxWidth(),
                onCellClick = { _, column -> onDateClick(dates[column]) },
            )
        }
        DayOfWeekLabels(
            dates.map(LocalDate::getDayOfWeek),
            Modifier.fillMaxWidth().padding(horizontal = LevelOutlineDefaults.Inset),
        )
    }
}

@PreviewLightDark
@Composable
private fun WeekHeatmapPreview() = Theme {
    Surface { WeekHeatmap(previewDailyTotalsOf(PeriodSize.WEEK), Modifier.fillMaxWidth()) }
}
