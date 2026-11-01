package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.utilities.hex

/** How soon a queued request is sent: the lowest [rank] first. */
internal enum class Priority(val rank: Int) {
    /** Starts, stops or changes the belt; never waits behind settings or reads. */
    CONTROL(0),

    /** Changes a setting or the clock. */
    SETTING(1),

    /** Reads only. */
    READ(2)
}

/** A [frame] to send to the treadmill, with its [priority]. Equal when the frames are. */
internal class Request(val frame: ByteArray, val priority: Priority) {
    override fun equals(other: Any?): Boolean = other is Request && frame.contentEquals(other.frame)

    override fun hashCode(): Int = frame.contentHashCode()

    override fun toString(): String = hex(frame)
}
