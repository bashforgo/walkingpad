package dev.bashforgo.walkingpad.lib.model

/**
 * What the treadmill reports about itself in reply to the device info request. Only the library
 * makes these (`WalkingPad.deviceInfo()`), so what they hold came from the treadmill.
 */
@ConsistentCopyVisibility
public data class DeviceInfo internal constructor(
    /** Two-character model code. */
    val model: String,
    /**
     * Probably the top speed: it matches the
     * advertised maximum.
     */
    val sportSpeed: Speed,
    /** Lowest belt speed, as sent. */
    val minimumSpeed: Speed,
    val firmwareVersion: UInt,
    /** Decides which commands the treadmill understands for settings. */
    val protocolVersion: UInt
)
