package dev.bashforgo.walkingpad.lib.model

/**
 * What the treadmill reports about itself after the device info request. Only the library
 * makes these (`Connection.deviceInfo`), so what they hold came from the treadmill.
 */
@ConsistentCopyVisibility
public data class DeviceInfo internal constructor(
    /** Two-character model code. */
    val model: String,
    /**
     * The motor's limit, the highest the max speed setting can be set to. It stays the same when
     * the max speed setting changes.
     */
    val maximumSpeed: Speed,
    /** Lowest belt speed, as sent. */
    val minimumSpeed: Speed,
    val firmwareVersion: UInt,
    /** Decides which commands the treadmill understands for settings. */
    val protocolVersion: UInt,
) {
    private companion object {
        /** Never below it, whatever the device says. */
        val MINIMUM_SPEED_FLOOR = Speed(5u)
    }

    /** [minimumSpeed], but never below 0.5 km/h. */
    internal val flooredMinimumSpeed: Speed get() = maxOf(minimumSpeed, MINIMUM_SPEED_FLOOR)
}
