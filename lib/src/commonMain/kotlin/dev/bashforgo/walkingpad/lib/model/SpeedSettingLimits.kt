package dev.bashforgo.walkingpad.lib.model

/**
 * The values the speed settings can safely be set to. Only
 * the library makes these (`Connection.speedSettingLimits(deviceInfo)`), from what the treadmill
 * reports.
 */
@ConsistentCopyVisibility
public data class SpeedSettingLimits internal constructor(
    /** For the top speed: from the startup speed up to the device info's sport speed. */
    val maxSpeed: Limits,
    /** For the top walking speed: from the startup speed up to 6.0 km/h. */
    val maxWalkingSpeed: Limits,
    /** For the startup speed: up to the lower top speed, or the top speed if the other is 0. */
    val startupSpeed: Limits,
)
