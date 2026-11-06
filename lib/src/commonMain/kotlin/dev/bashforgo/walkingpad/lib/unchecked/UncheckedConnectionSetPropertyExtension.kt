package dev.bashforgo.walkingpad.lib.unchecked

import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.WritableProperty
import dev.bashforgo.walkingpad.lib.deviceInfo
import dev.bashforgo.walkingpad.lib.exchange
import dev.bashforgo.walkingpad.lib.frames.parseProperties
import dev.bashforgo.walkingpad.lib.frames.propertyWriteRequest
import dev.bashforgo.walkingpad.lib.map
import dev.bashforgo.walkingpad.lib.mapNotNull
import dev.bashforgo.walkingpad.lib.properties
import kotlin.time.Duration.Companion.seconds

/** The treadmill echoes an applied write within ~200 ms. */
private val ECHO_TIMEOUT = 1.seconds

/**
 * Sets [property] to [value] and returns the value the treadmill then reports: the treadmill
 * replies to an applied write with the new value, beeps, and sends nothing for one it lost. Without
 * that reply, reads the value instead; [Reply.NoReply] if the treadmill doesn't report it. Fails
 * without sending anything if [property] refuses [value] or it doesn't fit in a frame.
 *
 * **Until something has asked for [deviceInfo] since the treadmill was powered on,
 * [Reply.NoReply] doesn't mean the write was lost.** The treadmill then applies writes and beeps,
 * but sends neither the reply nor the read value (see [properties]).
 */
public suspend fun <T> UncheckedConnection.setProperty(
    property: WritableProperty<T>,
    value: T,
): Reply<T> {
    val request = propertyWriteRequest(property, property.encode(value))
    val echo = connection.exchange(
        request,
        { frame -> parseProperties(frame)?.get(property) },
        ECHO_TIMEOUT,
    ).map(property.decode)
    return if (echo == Reply.NoReply) {
        connection.properties(setOf(property)).mapNotNull { values -> values[property] }
    } else {
        echo
    }
}
