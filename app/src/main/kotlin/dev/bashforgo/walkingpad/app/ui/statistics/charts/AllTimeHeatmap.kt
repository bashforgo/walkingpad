package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewDailyTotalsOf

/**
 * All time's [dailyTotals] as a heatmap, as wide as the layout: a column of square cells per week,
 * a row per day of the week, a hairline apart and rounded a quarter of their side, so they read
 * as squares, not dots; in a level outline with Material's smallest corners, as its cells are too
 * small for the heat strip's, its inset the hairline too; under it the labeled months' names. Too
 * small to tap.
 */
@Composable
fun AllTimeHeatmap(dailyTotals: DailyTotals, modifier: Modifier = Modifier) {
    val weeks = dailyTotals.weeks
    val rows = dailyTotals.daysOfWeek.indices.map { dayOfWeekIndex ->
        weeks.map { week -> week[dayOfWeekIndex]?.let(dailyTotals::cellOf) }
    }
    val columns = LevelGridColumns(weeks.size, Spacing.Hairline)
    val inset = LevelOutlineDefaults.insetOf(columns.gap)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        LevelOutline(
            MaterialTheme.shapes.extraSmall,
            Modifier.fillMaxWidth(),
            inset,
        ) {
            LevelGrid(
                rows,
                columns,
                Modifier.fillMaxWidth(),
                LevelGridRowHeight.Square,
                CELL_CORNER_SIZE,
            )
        }
        MonthLabels(
            dailyTotals.labeledMonthStartsByWeek,
            columns,
            Modifier.fillMaxWidth().padding(horizontal = inset),
        )
    }
}

/**
 * A quarter of a cell's side: rounded, yet square, at a size where Material's smallest corners
 * make dots.
 */
private val CELL_CORNER_SIZE = CornerSize(percent = 25)

@PreviewLightDark
@Composable
private fun AllTimeHeatmapPreview() = Theme {
    Surface { AllTimeHeatmap(previewDailyTotalsOf(PeriodSize.TOTAL), Modifier.fillMaxWidth()) }
}
