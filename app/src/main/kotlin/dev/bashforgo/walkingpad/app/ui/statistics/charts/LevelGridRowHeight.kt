package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.unit.Dp

/** How tall a [LevelGrid]'s rows are. */
sealed interface LevelGridRowHeight {
    /** The rows' height with cells [cellWidth] wide. */
    fun heightOf(cellWidth: Dp): Dp

    /** [height] tall, whatever the cells' width. */
    data class Fixed(val height: Dp) : LevelGridRowHeight {
        override fun heightOf(cellWidth: Dp): Dp = height
    }

    /** As tall as a cell is wide, so the cells are square. */
    data object Square : LevelGridRowHeight {
        override fun heightOf(cellWidth: Dp): Dp = cellWidth
    }

    companion object {
        /**
         * A row that, with the level outline around it, is as tall as a button: the heat strip's.
         */
        val Strip = Fixed(ButtonDefaults.MinHeight - LevelOutlineDefaults.Inset * 2)
    }
}
