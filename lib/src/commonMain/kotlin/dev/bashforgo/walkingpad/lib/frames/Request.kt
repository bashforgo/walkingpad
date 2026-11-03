package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.utilities.hex

/** A [frame] to send to the treadmill, with its [priority]. Equal when the frames are. */
internal class Request(val frame: ByteArray, val priority: Priority) {
    override fun equals(other: Any?): Boolean = other is Request && frame.contentEquals(other.frame)

    override fun hashCode(): Int = frame.contentHashCode()

    override fun toString(): String = hex(frame)

    /** Key-values that identify this request in a log event. */
    fun logPayload(): Map<String, Any?> = mapOf("hex" to hex(frame), "priority" to priority)
}

private const val REQUEST_START: Byte = 0xF7.toByte()

internal fun request(command: Byte, payload: ByteArray, priority: Priority): Request {
    val body = byteArrayOf(command) + payload
    return Request(
        byteArrayOf(REQUEST_START) + body + checksum(body.asList()) + FRAME_END,
        priority,
    )
}

/** How soon a queued request is sent: the lowest [rank] first. */
internal enum class Priority(val rank: Int) {
    /** Starts, stops or changes the belt; never waits behind settings or reads. */
    CONTROL(0),

    /** Changes a setting or the clock. */
    SETTING(1),

    /** Reads only. */
    READ(2),
}
