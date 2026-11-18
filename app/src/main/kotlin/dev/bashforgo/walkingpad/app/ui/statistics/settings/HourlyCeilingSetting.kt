package dev.bashforgo.walkingpad.app.ui.statistics.settings

import dev.bashforgo.walkingpad.app.statistics.Amount
import dev.bashforgo.walkingpad.app.statistics.Measure

/**
 * One hourly ceiling of [measure] to set, in its unit (meters or steps): its [value] and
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
    /** [value] as an amount of [measure]. */
    val amount: Amount get() = Amount(measure, value)

    /** [defaultValue] as an amount of [measure]. */
    val defaultAmount: Amount get() = Amount(measure, defaultValue)

    /** The first of [settableValues], the slider's start, as an amount of [measure]. */
    val firstSettableAmount: Amount get() = Amount(measure, settableValues.first)

    /** The last of [settableValues], the slider's end, as an amount of [measure]. */
    val lastSettableAmount: Amount get() = Amount(measure, settableValues.last)

    /** Whether [value] isn't [defaultValue], so it can be reset to default. */
    val isNonDefault: Boolean get() = value != defaultValue

    /** Whether a chart takes it now: one set to its [measure]. */
    val isUsed: Boolean get() = isShadedChartMeasure || isWorkoutLengthMeasure
}
