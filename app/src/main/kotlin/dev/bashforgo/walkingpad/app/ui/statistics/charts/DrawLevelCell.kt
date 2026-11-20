package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import dev.bashforgo.walkingpad.app.statistics.LevelCell

/**
 * Draws [levelCell] in the area at [topLeft] of [areaSize]: solid in its level's of
 * [levelColors], rounded by [cornerSize], as wide as the area and as tall as its height, a fraction
 * of the area's, centered. A cell of level 0 is left empty, so it can't pass for the first shade.
 */
fun DrawScope.drawLevelCell(
    levelCell: LevelCell,
    levelColors: List<Color>,
    cornerSize: CornerSize,
    topLeft: Offset,
    areaSize: Size,
) {
    if (levelCell.level == 0) return
    val levelCellSize = areaSize.copy(height = areaSize.height * levelCell.height)
    drawRoundRect(
        levelColors[levelCell.level - 1],
        topLeft + Offset(0f, (areaSize.height - levelCellSize.height) / 2),
        levelCellSize,
        CornerRadius(cornerSize.toPx(levelCellSize, this)),
    )
}
