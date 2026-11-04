package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits
import dev.bashforgo.walkingpad.lib.unchecked.UncheckedConnection
import dev.bashforgo.walkingpad.lib.unchecked.setProperty
import dev.bashforgo.walkingpad.lib.unchecked.unchecked

/**
 * [UncheckedConnection.setProperty], but a speed setting ([Property.MAX_SPEED],
 * [Property.MAX_WALKING_SPEED], [Property.STARTUP_SPEED]) needs [limits]: it fails without
 * sending anything if they're missing or [value] is outside them. Read them again after setting
 * one (see [speedSettingLimits]).
 */
public suspend fun <T> Connection.setProperty(
    property: WritableProperty<T>,
    value: T,
    limits: SpeedSettingLimits? = null,
): Reply<T> {
    if (value is Speed) {
        val speedLimits =
            requireNotNull(limitsOf(property, limits)) { "$property needs its limits" }
        speedLimits.requireContains(value)
    }
    return unchecked.setProperty(property, value)
}

private fun limitsOf(property: Property<*>, limits: SpeedSettingLimits?): Limits? =
    when (property) {
        Property.MAX_SPEED -> limits?.maxSpeed
        Property.MAX_WALKING_SPEED -> limits?.maxWalkingSpeed
        Property.STARTUP_SPEED -> limits?.startupSpeed
        else -> null
    }
