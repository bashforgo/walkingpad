package dev.bashforgo.walkingpad.app.statistics

/**
 * One cell of a shaded chart: its [level], 0 for none to [HourlyTotals.NUMBER_OF_LEVELS], and its
 * [height], a fraction of the chart's from 0 to 1, full by default.
 */
data class LevelCell(val level: Int, val height: Float = 1f)
