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
import dev.bashforgo.walkingpad.app.statistics.HourlyMinutes
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewHourlyMinutes

/**
 * One rounded cell per level of [levels], each 0 to [HourlyMinutes.NUMBER_OF_LEVELS], in a row as
 * wide and tall as the layout, 2 dp apart. A cell of level 0 is left empty, so it can't pass for
 * the first shade; the others are solid, from the theme's highest surface container for 1 to its
 * primary, in even steps. Mixed, not faded over the background, so each step stands out as much
 * as the next.
 */
@Composable
fun LevelCells(levels: List<Int>, modifier: Modifier = Modifier) {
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
            drawRoundRect(
                colors[level - 1],
                topLeft = Offset(index * (cellWidth + gap), 0f),
                size = Size(cellWidth, size.height),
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
    List(HourlyMinutes.NUMBER_OF_LEVELS) { index ->
        lerp(firstColor, fullColor, index.toFloat() / (HourlyMinutes.NUMBER_OF_LEVELS - 1))
    }

@PreviewLightDark
@Composable
private fun LevelCellsPreview() = Theme {
    Surface {
        LevelCells(previewHourlyMinutes.levels, Modifier.fillMaxWidth().height(40.dp))
    }
}
