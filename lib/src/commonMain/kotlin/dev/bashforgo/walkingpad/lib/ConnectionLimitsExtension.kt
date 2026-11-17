package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Limits

private val LIMIT_PROPERTIES: Set<Property<*>> =
    setOf(Property.HANDRAIL, Property.MAXIMUM_WALKING_SPEED, Property.MAXIMUM_SPEED)

/**
 * Reads the connected treadmill's speed [Limits]. Read-only. The minimum comes from
 * [deviceInfo], never below 0.5 km/h; ask for it once on connect and keep it, since asking ends
 * a stopped workout. The maximum is the max walking speed setting with the handrail down, else
 * the max speed setting; the firmware caps speeds there too, with the values it had when the belt
 * started: a handrail moved or a max speed setting written while the belt runs counts only from
 * the next start. So read them again at every start. [Reply.NoReply] if the treadmill doesn't
 * report them.
 */
public suspend fun Connection.limits(deviceInfo: DeviceInfo): Reply<Limits> =
    properties(LIMIT_PROPERTIES).mapNotNull { values -> limitsOf(deviceInfo, values) }

/** The [Limits] in [values], or null if the treadmill didn't report them. */
internal fun limitsOf(deviceInfo: DeviceInfo, values: PropertyValues): Limits? {
    val handrail = values[Property.HANDRAIL] ?: return null
    val maximum = if (handrail ==
        Handrail.DOWN
    ) {
        Property.MAXIMUM_WALKING_SPEED
    } else {
        Property.MAXIMUM_SPEED
    }
    return values[maximum]?.let { maximumSpeed ->
        Limits(minimumSpeed = deviceInfo.flooredMinimumSpeed, maximumSpeed = maximumSpeed)
    }
}
