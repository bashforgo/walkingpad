package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatLocalized
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * The short name of each month in [labeledMonthStartsByColumn], keyed by its column of a
 * [LevelGrid] of [columns] as wide as the layout, each centered under its column, kept inside.
 */
@Composable
fun MonthLabels(
    labeledMonthStartsByColumn: Map<Int, LocalDate>,
    columns: LevelGridColumns,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val labeledColumns = labeledMonthStartsByColumn.keys.toList()
    Layout(
        content = {
            labeledMonthStartsByColumn.values.forEach { monthStart ->
                Text(
                    formatLocalized(monthStart, "MMM", locale),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
        modifier,
    ) { measurables, constraints ->
        val placeables = measurables.map { measurable ->
            measurable.measure(constraints.copy(minWidth = 0))
        }
        val width = constraints.maxWidth
        val cellWidth = columns.cellWidthOf(width.toDp())
        layout(width, placeables.maxOfOrNull(Placeable::height) ?: 0) {
            placeables.zip(labeledColumns).forEach { (placeable, column) ->
                val center = ((cellWidth + columns.gap) * column + cellWidth / 2).roundToPx()
                val x = (center - placeable.width / 2).coerceIn(0, width - placeable.width)
                placeable.place(x, 0)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun MonthLabelsPreview() = Theme {
    Surface {
        val firstWeekStart = LocalDate.parse("2025-11-17")
        val monthStarts = listOf("2026-02-01", "2026-05-01", "2026-08-01", "2026-11-01")
        MonthLabels(
            monthStarts.map(LocalDate::parse).associateBy { monthStart ->
                ChronoUnit.WEEKS.between(firstWeekStart, monthStart).toInt()
            },
            LevelGridColumns(numberOfColumns = 53, Spacing.Hairline),
            Modifier.fillMaxWidth(),
        )
    }
}
