package dev.bashforgo.walkingpad.app.ui.statistics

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
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewHourlyTotals

/**
 * One rounded cell per level of [levels], each 0 to [HourlyTotals.NUMBER_OF_LEVELS], in a row as
 * wide and tall as the layout, 2 dp apart. A cell of level 0 is left empty, so it can't pass for
 * the first shade; the others are solid, from the theme's highest surface container for 1 to its
 * primary, in even steps. Mixed, not faded over the background, so each step stands out as much
 * as the next. Each cell is as tall as its height in [heights], one per level, a fraction of the
 * layout's from 0 to 1, centered: full height by default.
 */
@Composable
fun LevelCells(
    levels: List<Int>,
    modifier: Modifier = Modifier,
    heights: List<Float> = List(levels.size) { 1f },
) {
    require(heights.size == levels.size) { "One height per level, not ${heights.size}" }
    val colors = levelColors(
        MaterialTheme.colorScheme.surfaceContainerHighest,
        MaterialTheme.colorScheme.primary,
    )
    Canvas(modifier) {
        val gap = CELL_GAP.toPx()
        val cellWidth = (size.width - gap * (levels.size - 1)) / levels.size
        val cornerRadius = CornerRadius(CELL_CORNER_RADIUS.toPx())
        levels.forEachIndexed { index, level ->
            if (level == 0) return@forEachIndexed
            val cellHeight = size.height * heights[index]
            drawRoundRect(
                colors[level - 1],
                topLeft = Offset(index * (cellWidth + gap), (size.height - cellHeight) / 2),
                size = Size(cellWidth, cellHeight),
                cornerRadius = cornerRadius,
            )
        }
    }
}

private val CELL_GAP = 2.dp
private val CELL_CORNER_RADIUS = 4.dp

/**
 * One color per level from 1, in even steps from [firstColor] to [fullColor]: index 0 is the
 * first level.
 */
private fun levelColors(firstColor: Color, fullColor: Color): List<Color> =
    List(HourlyTotals.NUMBER_OF_LEVELS) { index ->
        lerp(firstColor, fullColor, index.toFloat() / (HourlyTotals.NUMBER_OF_LEVELS - 1))
    }

@PreviewLightDark
@Composable
private fun LevelCellsPreview() = Theme {
    Surface {
        LevelCells(
            previewHourlyTotals.levels,
            Modifier.fillMaxWidth().height(40.dp),
            previewHourlyTotals.heights,
        )
    }
}
