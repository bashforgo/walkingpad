package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseProperties
import dev.bashforgo.walkingpad.lib.frames.propertyWriteRequest
import kotlin.time.Duration.Companion.seconds

// The treadmill echoes an applied write within ~200 ms.
private val ECHO_TIMEOUT = 1.seconds

/**
 * Sets [property] to [value] and returns the value the treadmill then reports: the treadmill
 * replies to an applied write with the new value, beeps, and sends nothing for one it lost. Without
 * that reply, reads the value instead; null if the treadmill doesn't report it. Fails without
 * sending anything if [property] refuses [value] or it doesn't fit in a frame.
 *
 * **Until something has asked for [deviceInfo] since the treadmill was powered on, null doesn't
 * mean the write was lost.** The treadmill then applies writes and beeps, but sends neither the
 * reply nor the read value (see [properties]).
 */
public suspend fun <T> Connection.setProperty(property: WritableProperty<T>, value: T): T? {
    val request = propertyWriteRequest(property, property.encode(value))
    val echo = exchangeOrNull(
        request,
        { frame -> parseProperties(frame)?.get(property) },
        ECHO_TIMEOUT
    )
    return echo?.let(property.decode) ?: reportedProperties(setOf(property))?.get(property)
}
