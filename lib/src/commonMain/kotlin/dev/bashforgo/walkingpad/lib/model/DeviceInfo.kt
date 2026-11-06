package dev.bashforgo.walkingpad.lib.model

/**
 * What the treadmill reports about itself in reply to the device info request. Only the library
 * makes these (`Connection.deviceInfo`), so what they hold came from the treadmill.
 */
@ConsistentCopyVisibility
public data class DeviceInfo internal constructor(
    /** Two-character model code. */
    val model: String,
    /**
     * The highest top speed that can be set. It stays the same when the top speed
     * changes.
     */
    val sportSpeed: Speed,
    /** Lowest belt speed, as sent. */
    val minimumSpeed: Speed,
    val firmwareVersion: UInt,
    /** Decides which commands the treadmill understands for settings. */
    val protocolVersion: UInt,
) {
    private companion object {
        /** Never below it, whatever the device says. */
        val MINIMUM_SPEED_FLOOR = Speed(0.5)
    }

    /** [minimumSpeed], but never below 0.5 km/h. */
    internal val flooredMinimumSpeed: Speed
        get() = Speed(maxOf(minimumSpeed.kmh, MINIMUM_SPEED_FLOOR.kmh))
}
