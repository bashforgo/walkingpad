package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.ui.unit.Dp
import dev.bashforgo.walkingpad.app.ui.Spacing

/**
 * A [LevelGrid]'s columns: [numberOfColumns] of them, [gap] apart, [DEFAULT_GAP] by default; for
 * the level grid and what lines up with it.
 */
data class LevelGridColumns(val numberOfColumns: Int, val gap: Dp = DEFAULT_GAP) {
    /** A cell's width in a level grid [width] wide. */
    fun cellWidthOf(width: Dp): Dp = (width - gap * (numberOfColumns - 1)) / numberOfColumns

    companion object {
        /** The heat strip's gap between cells. */
        val DEFAULT_GAP = Spacing.ExtraSmall
    }
}
