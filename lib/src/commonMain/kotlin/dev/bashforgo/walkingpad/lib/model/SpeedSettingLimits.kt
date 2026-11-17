package dev.bashforgo.walkingpad.lib.model

/**
 * The values the speed settings can safely be set to, with the two max speed settings linked:
 * the max walking speed setting never above the max speed setting. Only the library makes these
 * (`Connection.speedSettingLimits(deviceInfo)`), from what the treadmill reports; tests and
 * previews use `speedSettingLimitsOf`.
 */
@ConsistentCopyVisibility
public data class SpeedSettingLimits internal constructor(
    /**
     * For the max speed setting: from the startup speed and the max walking speed setting up to
     * the device info's max speed.
     */
    val maximumSpeed: Limits,
    /**
     * For the max walking speed setting: from the startup speed up to 6.0 km/h and the max speed
     * setting.
     */
    val maximumWalkingSpeed: Limits,
    /**
     * For the startup speed: up to the lower max speed setting, or the max speed setting if the
     * max walking speed setting is 0.
     */
    val startupSpeed: Limits,
)
