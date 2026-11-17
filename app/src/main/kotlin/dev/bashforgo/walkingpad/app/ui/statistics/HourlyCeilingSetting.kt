package dev.bashforgo.walkingpad.app.ui.statistics

import dev.bashforgo.walkingpad.app.statistics.Measure

/**
 * One hourly ceiling of [measure] to set, as an amount of it (meters or steps): its [value] and
 * [defaultValue], and the [settableValues] a slider snaps to. Whether a chart takes it now:
 * [isShadedChartMeasure], [isWorkoutLengthMeasure].
 */
data class HourlyCeilingSetting(
    val measure: Measure,
    val value: Long,
    val defaultValue: Long,
    val settableValues: LongProgression,
    val isShadedChartMeasure: Boolean,
    val isWorkoutLengthMeasure: Boolean,
) {
    /** Whether [value] isn't [defaultValue], so it can be reset to default. */
    val isNonDefault: Boolean get() = value != defaultValue

    /** Whether a chart takes it now: one set to its [measure]. */
    val isUsed: Boolean get() = isShadedChartMeasure || isWorkoutLengthMeasure
}
