package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed

private val LIMIT_PROPERTIES: Set<Property<*>> =
    setOf(Property.HANDRAIL, Property.MAX_WALKING_SPEED, Property.MAX_SPEED)

/**
 * Reads the connected treadmill's speed [Limits]. Read-only. The minimum comes from
 * [deviceInfo], never below 0.5 km/h; ask for it once on connect and keep it, since asking ends
 * a stopped workout. The maximum is the top walking speed with the handrail down,
 * else the top speed; the firmware caps speeds there too. So
 * read them again after the handrail moves or a top speed changes. Fails if the treadmill doesn't
 * report them.
 */
public suspend fun Connection.limits(deviceInfo: DeviceInfo): Limits =
    limitsOf(deviceInfo, properties(LIMIT_PROPERTIES))

internal fun limitsOf(deviceInfo: DeviceInfo, values: PropertyValues): Limits {
    val handrail = checkNotNull(values[Property.HANDRAIL]) { "Handrail not reported" }
    val maximum = if (handrail == Handrail.DOWN) Property.MAX_WALKING_SPEED else Property.MAX_SPEED
    return Limits(
        minimumSpeed = deviceInfo.flooredMinimumSpeed,
        maximumSpeed = checkNotNull(values[maximum]) { "$maximum not reported" }
    )
}
