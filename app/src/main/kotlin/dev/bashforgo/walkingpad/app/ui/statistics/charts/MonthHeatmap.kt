package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewDailyTotalsOf
import java.time.LocalDate

/**
 * A month's [dailyTotals] as a heatmap: a row of cells per week from the first day of the week,
 * each holding its day of the month, in the level outline with the heat strip's corners. A tap on
 * a day gives [onDateClick] its date.
 */
@Composable
fun MonthHeatmap(
    dailyTotals: DailyTotals,
    modifier: Modifier = Modifier,
    onDateClick: (LocalDate) -> Unit = {},
) {
    val weeks = dailyTotals.weeks
    val rows = weeks.map { week ->
        week.map { date ->
            date?.let { shownDate ->
                dailyTotals.cellOf(shownDate).copy(text = shownDate.dayOfMonth.toString())
            }
        }
    }
    LevelOutline(LevelOutlineDefaults.StripShape, modifier) {
        LevelGrid(
            rows,
            LevelGridColumns(dailyTotals.daysOfWeek.size),
            Modifier.fillMaxWidth(),
            onCellClick = { row, column -> weeks[row][column]?.let(onDateClick) },
        )
    }
}

@PreviewLightDark
@Composable
private fun MonthHeatmapPreview() = Theme {
    Surface { MonthHeatmap(previewDailyTotalsOf(PeriodSize.MONTH), Modifier.fillMaxWidth()) }
}
