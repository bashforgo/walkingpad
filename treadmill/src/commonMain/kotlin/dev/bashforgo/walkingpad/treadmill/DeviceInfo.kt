package dev.bashforgo.walkingpad.treadmill

/** What the treadmill reports about itself in reply to the device info request. */
public data class DeviceInfo(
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
