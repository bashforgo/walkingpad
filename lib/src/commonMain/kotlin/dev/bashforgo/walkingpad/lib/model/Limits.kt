package dev.bashforgo.walkingpad.lib.model

/**
 * A range of speeds that is safe to send: for the belt (`Connection.limits(deviceInfo)`) or for a
 * speed setting (`Connection.speedSettingLimits(deviceInfo)`). Only the library makes these, from
 * what the treadmill reports.
 */
@ConsistentCopyVisibility
public data class Limits internal constructor(val minimumSpeed: Speed, val maximumSpeed: Speed) {
    /** Whether [speed] is within these limits, both included. */
    public operator fun contains(speed: Speed): Boolean =
        speed.kmh in minimumSpeed.kmh..maximumSpeed.kmh

    /** Fails if [speed] is outside these limits. */
    internal fun requireContains(speed: Speed) {
        require(speed in this) { "$speed is outside $this" }
    }
}
