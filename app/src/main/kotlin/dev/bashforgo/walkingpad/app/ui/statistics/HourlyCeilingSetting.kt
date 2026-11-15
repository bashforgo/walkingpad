package dev.bashforgo.walkingpad.app.ui.statistics

/**
 * One hourly ceiling to set: its [value] and [defaultValue], at most [maximum], all in its shown
 * unit, to [numberOfFractionDigits].
 */
data class HourlyCeilingSetting(
    val value: Double,
    val defaultValue: Double,
    val maximum: Double,
    val numberOfFractionDigits: Int,
) {
    /** Whether [value] isn't [defaultValue], so it can be reset to default. */
    val isNonDefault: Boolean get() = value != defaultValue
}
