package dev.bashforgo.walkingpad.lib.model

/**
 * The speeds the belt can safely be set to. Only the library makes these, from what the
 * treadmill reports (`WalkingPad.limits(deviceInfo)`), so a speed within them is safe to send.
 */
@ConsistentCopyVisibility
public data class Limits internal constructor(val minimumSpeed: Speed, val maximumSpeed: Speed) {
    /** Whether [speed] is within these limits, both included. */
    public operator fun contains(speed: Speed): Boolean =
        speed.kmh in minimumSpeed.kmh..maximumSpeed.kmh
}
