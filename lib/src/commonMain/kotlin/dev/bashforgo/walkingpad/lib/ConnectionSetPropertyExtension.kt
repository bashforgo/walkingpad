package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.unchecked.UncheckedConnection
import dev.bashforgo.walkingpad.lib.unchecked.setProperty
import dev.bashforgo.walkingpad.lib.unchecked.unchecked
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * [UncheckedConnection.setProperty], but a speed setting ([Property.MAX_SPEED],
 * [Property.MAX_WALKING_SPEED], [Property.STARTUP_SPEED]) needs [limits]: it fails without
 * sending anything if they're missing or [value] is outside them. Read them again after setting
 * one (see [speedSettingLimits]). The treadmill takes a top speed written while the belt runs
 * only at the next start (see [Status.canApplyMaxSpeedsNow]). [Property.CHILD_LOCK] sends only if
 * the status, polled first, allows it (see [Status.canSetChildLock]); otherwise it sends nothing
 * and returns [Reply.NotSent].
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
    return if (property == Property.CHILD_LOCK) {
        ifStatus(Status::canSetChildLock) { unchecked.setProperty(property, value) }
            .also { reply ->
                if (reply is Reply.NotSent) {
                    logger.atDebug {
                        message = reply.message
                        payload = mapOf("property" to property, "value" to value)
                    }
                }
            }
    } else {
        unchecked.setProperty(property, value)
    }
}

private fun limitsOf(property: Property<*>, limits: SpeedSettingLimits?): Limits? =
    when (property) {
        Property.MAX_SPEED -> limits?.maxSpeed
        Property.MAX_WALKING_SPEED -> limits?.maxWalkingSpeed
        Property.STARTUP_SPEED -> limits?.startupSpeed
        else -> null
    }
