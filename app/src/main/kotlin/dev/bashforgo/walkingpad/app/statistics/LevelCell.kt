package dev.bashforgo.walkingpad.app.statistics

import kotlin.math.ceil

/**
 * One cell of a shaded chart: its [level], 0 for none to [NUMBER_OF_LEVELS], its [height], a
 * fraction of the chart's from 0 to 1, full by default, and the [text] centered in it, if any,
 * which only a full-height cell can hold.
 */
data class LevelCell(val level: Int, val height: Float = 1f, val text: String? = null) {
    init {
        require(level in 0..NUMBER_OF_LEVELS) { "A level is 0 to $NUMBER_OF_LEVELS, not $level" }
    }

    companion object {
        /** The shades of a cell with an amount, on top of the one for none. */
        const val NUMBER_OF_LEVELS = 4

        /** The least height of a cell with an amount, so any amount shows. */
        private const val MINIMUM_HEIGHT = 0.25f

        /**
         * The cell of [value] against [ceiling], [height] tall: level 0 for none, else the step of
         * [ceiling] in [NUMBER_OF_LEVELS] it reaches, rounded up, so any amount shows;
         * [NUMBER_OF_LEVELS] at [ceiling] or past it.
         */
        fun of(value: Double, ceiling: Long, height: Float = 1f): LevelCell {
            val level = if (value <= 0) {
                0
            } else {
                ceil(value / ceiling * NUMBER_OF_LEVELS).toInt().coerceAtMost(NUMBER_OF_LEVELS)
            }
            return LevelCell(level, height)
        }

        /**
         * [value]'s height against [busiestValue], the most of the chart's cells: at least
         * [MINIMUM_HEIGHT] for any amount, 0 for none, or without a busiest value. The shape of
         * the period, where the level is the amount, the same in every period.
         */
        fun heightOf(value: Long, busiestValue: Long?): Float =
            if (busiestValue == null || value <= 0) {
                0f
            } else {
                (value.toFloat() / busiestValue).coerceAtLeast(MINIMUM_HEIGHT)
            }
    }
}
