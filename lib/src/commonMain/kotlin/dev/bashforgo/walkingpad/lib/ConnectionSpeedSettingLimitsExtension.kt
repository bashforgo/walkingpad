package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits

private val SPEED_SETTING_PROPERTIES: Set<Property<*>> =
    setOf(Property.MAXIMUM_SPEED, Property.MAXIMUM_WALKING_SPEED, Property.STARTUP_SPEED)

/**
 * Reads the connected treadmill's [SpeedSettingLimits]. Read-only. All start at the minimum
 * speed from [deviceInfo], never below 0.5 km/h; ask for it once on connect and keep it, since
 * asking ends a stopped workout. They depend on the current speed settings, so read them again
 * after setting one. [Reply.NoReply] if the treadmill doesn't report them.
 */
public suspend fun Connection.speedSettingLimits(
    deviceInfo: DeviceInfo,
): Reply<SpeedSettingLimits> = properties(SPEED_SETTING_PROPERTIES).mapNotNull { values ->
    speedSettingLimitsOf(deviceInfo, values)
}

/** The highest max walking speed setting that can be set. */
private val HIGHEST_MAXIMUM_WALKING_SPEED = Speed(60u)

/** The treadmill raises a lower max walking speed setting to this, whatever the startup speed. */
private val LOWEST_MAXIMUM_WALKING_SPEED = Speed(20u)

/**
 * The speed settings' bounds: the max speed setting goes up to the device info's max speed, the
 * startup speed up to the lower max speed setting (the max speed setting if the max walking
 * speed setting is 0), and neither max speed setting below the startup speed.
 * The max speed settings are linked too: the max walking speed setting never above the max
 * speed setting, nor below the treadmill's own floor for it. Null if the treadmill didn't
 * report one of them.
 */
internal fun speedSettingLimitsOf(
    deviceInfo: DeviceInfo,
    values: PropertyValues,
): SpeedSettingLimits? {
    val minimum = deviceInfo.flooredMinimumSpeed
    val maximumSpeed = values[Property.MAXIMUM_SPEED]
    val maximumWalkingSpeed = values[Property.MAXIMUM_WALKING_SPEED]
    val startupSpeed = values[Property.STARTUP_SPEED]
    val isReported = maximumSpeed != null && maximumWalkingSpeed != null && startupSpeed != null
    val hasMaximumSpeed = deviceInfo.maximumSpeed.tenths > 0u
    val isUsable = isReported && hasMaximumSpeed
    if (!isUsable) return null
    val floor = maxOf(minimum, startupSpeed)
    val lowerMaximumSpeed = minOf(maximumSpeed, maximumWalkingSpeed)
    val hasMaximumWalkingSpeed = maximumWalkingSpeed.tenths > 0u
    return SpeedSettingLimits(
        maximumSpeed = Limits(maxOf(floor, maximumWalkingSpeed), deviceInfo.maximumSpeed),
        maximumWalkingSpeed = Limits(
            maxOf(floor, LOWEST_MAXIMUM_WALKING_SPEED),
            minOf(HIGHEST_MAXIMUM_WALKING_SPEED, maximumSpeed),
        ),
        startupSpeed = Limits(
            minimum,
            if (hasMaximumWalkingSpeed) lowerMaximumSpeed else maximumSpeed,
        ),
    )
}
