package dev.bashforgo.walkingpad.treadmill

/** What the treadmill reports about itself in reply to the device info request. */
public data class DeviceInfo(
    /** Two-character model code, e.g. `RI` for the R2. */
    val model: String,
    /**
     * Probably the top speed: the R2 sends 12.0 km/h,
     * its advertised maximum.
     */
    val sportSpeed: Speed,
    /** Lowest belt speed, as sent. */
    val minimumSpeed: Speed,
    val firmwareVersion: Int,
    /** Decides which commands the treadmill understands for settings. */
    val protocolVersion: Int
)
