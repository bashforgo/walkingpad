package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits

private val SPEED_SETTING_PROPERTIES: Set<Property<*>> =
    setOf(Property.MAX_SPEED, Property.MAX_WALKING_SPEED, Property.STARTUP_SPEED)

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

/** The highest top walking speed that can be set. */
private val MAX_WALKING_SPEED_CEILING = Speed(60u)

/** The treadmill raises a lower top walking speed to this, whatever the startup speed. */
private val MAX_WALKING_SPEED_FLOOR = Speed(20u)

/**
 * The speed settings' bounds: the top speed goes up to the
 * sport speed, the startup speed up to the lower top speed (the top speed if the top walking
 * speed is 0), and neither top speed below the startup speed.
 * The top speeds are linked too: the top walking speed never above the top speed, nor
 * below the treadmill's own floor for it. Null if the treadmill didn't report one of them.
 */
internal fun speedSettingLimitsOf(
    deviceInfo: DeviceInfo,
    values: PropertyValues,
): SpeedSettingLimits? {
    val minimum = deviceInfo.flooredMinimumSpeed
    val maxSpeed = values[Property.MAX_SPEED]
    val maxWalkingSpeed = values[Property.MAX_WALKING_SPEED]
    val startupSpeed = values[Property.STARTUP_SPEED]
    val isReported = maxSpeed != null && maxWalkingSpeed != null && startupSpeed != null
    val hasSportSpeed = deviceInfo.sportSpeed.tenths > 0u
    val isUsable = isReported && hasSportSpeed
    if (!isUsable) return null
    val floor = maxOf(minimum, startupSpeed)
    val lowerMaxSpeed = minOf(maxSpeed, maxWalkingSpeed)
    val hasMaxWalkingSpeed = maxWalkingSpeed.tenths > 0u
    return SpeedSettingLimits(
        maxSpeed = Limits(maxOf(floor, maxWalkingSpeed), deviceInfo.sportSpeed),
        maxWalkingSpeed = Limits(
            maxOf(floor, MAX_WALKING_SPEED_FLOOR),
            minOf(MAX_WALKING_SPEED_CEILING, maxSpeed),
        ),
        startupSpeed = Limits(minimum, if (hasMaxWalkingSpeed) lowerMaxSpeed else maxSpeed),
    )
}
