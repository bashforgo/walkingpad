package dev.bashforgo.walkingpad.lib.model

/**
 * A range of speeds that is safe to send: for the belt (`Connection.limits(deviceInfo)`) or for a
 * speed setting (`Connection.speedSettingLimits(deviceInfo)`). Only the library makes these, from
 * what the treadmill reports; tests and previews use `limitsOf`.
 */
@ConsistentCopyVisibility
public data class Limits internal constructor(val minimumSpeed: Speed, val maximumSpeed: Speed) {
    /** Whether [speed] is within these limits, both included. */
    public operator fun contains(speed: Speed): Boolean =
        speed.kmh in minimumSpeed.kmh..maximumSpeed.kmh

    /** [speed], raised or lowered to the nearest end if it's outside these limits. */
    public fun coerce(speed: Speed): Speed =
        Speed(speed.kmh.coerceIn(minimumSpeed.kmh, maximumSpeed.kmh))

    /** Whether [speed] is at one end of these limits. */
    public fun isAtEdge(speed: Speed): Boolean = speed == minimumSpeed || speed == maximumSpeed

    /** Fails if [speed] is outside these limits. */
    internal fun requireContains(speed: Speed) {
        require(speed in this) { "$speed is outside $this" }
    }
}
