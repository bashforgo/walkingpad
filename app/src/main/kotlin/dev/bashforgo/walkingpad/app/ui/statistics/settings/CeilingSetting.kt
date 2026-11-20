package dev.bashforgo.walkingpad.app.ui.statistics.settings

import dev.bashforgo.walkingpad.app.statistics.Amount
import dev.bashforgo.walkingpad.app.statistics.Measure

/**
 * One ceiling to set, of [measure] in its unit (meters, seconds or steps): its [value] and
 * [defaultValue], the [settableValues] a slider snaps to, and the [chartKinds] that take it now.
 */
data class CeilingSetting(
    val measure: Measure,
    val value: Long,
    val defaultValue: Long,
    val settableValues: LongProgression,
    val chartKinds: Set<ChartKind>,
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

    /** Whether a chart takes it now. */
    val isUsed: Boolean get() = chartKinds.isNotEmpty()
}
