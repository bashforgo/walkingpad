package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.LevelCell
import dev.bashforgo.walkingpad.app.ui.Theme

/**
 * [rows] of level cells, each row as tall as [rowHeight] has it and of [columns], sharing the
 * layout's width, which it must fill, as its height follows from it; rows and columns the
 * columns' gap apart, each cell drawn as [drawLevelCell] has it, rounded by [cornerSize]; a null
 * one is left out, text and all. A cell's text is in [levelContentColors] over a shade, else in the
 * theme's on-surface variant. A tap anywhere in a cell's row and column gives [onCellClick] them;
 * without it, the level grid takes none.
 */
@Composable
fun LevelGrid(
    rows: List<List<LevelCell?>>,
    columns: LevelGridColumns,
    modifier: Modifier = Modifier,
    rowHeight: LevelGridRowHeight = LevelGridRowHeight.Strip,
    cornerSize: CornerSize = MaterialTheme.shapes.extraSmall.topStart,
    onCellClick: ((row: Int, column: Int) -> Unit)? = null,
) {
    require(rows.all { row -> row.size == columns.numberOfColumns }) {
        "Every row has one cell per column"
    }
    val levelColors = levelColors()
    val levelContentColors = levelContentColors()
    val emptyContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textStyle = MaterialTheme.typography.labelMedium
    val numberOfRows = rows.size

    /**
     * A cached text layout per level cell, as each draw measures every level cell's text: the
     * default cache of 8 misses a month's 31 level cell texts on every draw. An empty level grid's
     * size of 0 keeps no cache, as it measures nothing.
     */
    val textMeasurer = rememberTextMeasurer(cacheSize = numberOfRows * columns.numberOfColumns)
    val gap = columns.gap
    val currentRows by rememberUpdatedState(rows)
    val currentOnCellClick by rememberUpdatedState(onCellClick)
    val tapModifier = if (onCellClick == null) {
        Modifier
    } else {
        Modifier.levelGridTaps(columns, rowHeight) { row, column ->
            val levelCell = currentRows.getOrNull(row)?.getOrNull(column)
            if (levelCell != null) currentOnCellClick?.invoke(row, column)
        }
    }
    Canvas(modifier.levelGridHeight(numberOfRows, columns, rowHeight).then(tapModifier)) {
        val cellWidth = columns.cellWidthOf(size.width.toDp())
        val cellHeight = rowHeight.heightOf(cellWidth)
        val areaSize = Size(cellWidth.toPx(), cellHeight.toPx())
        rows.forEachIndexed { row, levelCells ->
            levelCells.forEachIndexed { column, levelCell ->
                if (levelCell == null) return@forEachIndexed
                val topLeft =
                    Offset(column * (cellWidth + gap).toPx(), row * (cellHeight + gap).toPx())
                drawLevelCell(levelCell, levelColors, cornerSize, topLeft, areaSize)
                levelCell.text?.let { text ->
                    val textLayout = textMeasurer.measure(text, textStyle)
                    val textSize = textLayout.size
                    val level = levelCell.level
                    drawText(
                        textLayout,
                        if (level > 0) levelContentColors[level - 1] else emptyContentColor,
                        topLeft + Offset(
                            (areaSize.width - textSize.width) / 2,
                            (areaSize.height - textSize.height) / 2,
                        ),
                    )
                }
            }
        }
    }
}

/**
 * Makes the level grid as tall as its [numberOfRows] rows, as [rowHeight] has them with [columns]
 * across its maximum width, the columns' gap apart; never below 0, as on a width too narrow for
 * the gaps.
 */
private fun Modifier.levelGridHeight(
    numberOfRows: Int,
    columns: LevelGridColumns,
    rowHeight: LevelGridRowHeight,
) = layout { measurable, constraints ->
    val cellHeight = rowHeight.heightOf(columns.cellWidthOf(constraints.maxWidth.toDp()))
    val height = (cellHeight * numberOfRows + columns.gap * (numberOfRows - 1)).roundToPx()
        .coerceAtLeast(0)
    val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
    layout(placeable.width, height) { placeable.place(0, 0) }
}

/**
 * Gives [onTap] the row and column a tap lands in, in a level grid of [columns], with rows as tall
 * as [rowHeight] has them, the columns' gap apart; a tap in a gap goes to the cell before it.
 * [onTap] is never replaced, so it reads the latest state.
 */
private fun Modifier.levelGridTaps(
    columns: LevelGridColumns,
    rowHeight: LevelGridRowHeight,
    onTap: (row: Int, column: Int) -> Unit,
) = pointerInput(columns, rowHeight) {
    detectTapGestures { offset ->
        val cellWidth = columns.cellWidthOf(size.width.toDp())
        val row = (offset.y / (rowHeight.heightOf(cellWidth) + columns.gap).toPx()).toInt()
        val column = (offset.x / (cellWidth + columns.gap).toPx()).toInt()
        onTap(row, column)
    }
}

@PreviewLightDark
@Composable
private fun LevelGridPreview() = Theme {
    Surface {
        val levels = listOf(0, 1, 2, 3, 4)
        LevelGrid(
            listOf(
                levels.map { level -> LevelCell(level, text = level.toString()) } + null,
                levels.map { level -> LevelCell(level, height = 0.5f) } + null,
            ),
            LevelGridColumns(numberOfColumns = levels.size + 1),
            Modifier.fillMaxWidth(),
        )
    }
}
