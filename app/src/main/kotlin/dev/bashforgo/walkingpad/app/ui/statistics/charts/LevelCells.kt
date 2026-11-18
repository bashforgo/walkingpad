package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.statistics.HourlyTotals
import dev.bashforgo.walkingpad.app.statistics.LevelCell
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewHourlyTotals

/**
 * One rounded cell per one of [cells], in a row as wide and tall as the layout,
 * [Spacing.ExtraSmall] apart. A cell of level 0 is left empty, so it can't pass for the first
 * shade; the others are solid, from the theme's highest surface container for 1 to its primary,
 * evenly. Mixed, not faded over the background, so each shade stands out as much as the next.
 * Each cell is as tall as its height, a fraction of the layout's, centered.
 */
@Composable
fun LevelCells(cells: List<LevelCell>, modifier: Modifier = Modifier) {
    val colors = levelColors(
        MaterialTheme.colorScheme.surfaceContainerHighest,
        MaterialTheme.colorScheme.primary,
    )
    val cornerSize = MaterialTheme.shapes.extraSmall.topStart
    Canvas(modifier) {
        val gap = Spacing.ExtraSmall.toPx()
        val cellWidth = (size.width - gap * (cells.size - 1)) / cells.size
        cells.forEachIndexed { index, cell ->
            if (cell.level == 0) return@forEachIndexed
            val cellSize = Size(cellWidth, size.height * cell.height)
            drawRoundRect(
                colors[cell.level - 1],
                topLeft = Offset(index * (cellWidth + gap), (size.height - cellSize.height) / 2),
                size = cellSize,
                cornerRadius = CornerRadius(cornerSize.toPx(cellSize, this)),
            )
        }
    }
}

/**
 * One color per level from 1, evenly from [firstColor] to [fullColor]: index 0 is the first
 * level.
 */
private fun levelColors(firstColor: Color, fullColor: Color): List<Color> =
    List(HourlyTotals.NUMBER_OF_LEVELS) { index ->
        lerp(firstColor, fullColor, index.toFloat() / (HourlyTotals.NUMBER_OF_LEVELS - 1))
    }

@PreviewLightDark
@Composable
private fun LevelCellsPreview() = Theme {
    Surface {
        LevelCells(previewHourlyTotals.cells, Modifier.fillMaxWidth().height(40.dp))
    }
}
