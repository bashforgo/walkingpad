package dev.bashforgo.walkingpad.lib.frames

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.transform

/**
 * The valid frames in a stream of notifications. A notification can hold several frames
 * (the treadmill sends `A5` and `B2` in one), so frames are reassembled byte by byte.
 */
internal fun Flow<ByteArray>.frames(): Flow<ByteArray> =
    transform { notification -> notification.forEach { byte -> emit(byte) } }
        .scan(Reassembly(), Reassembly::push)
        .mapNotNull { reassembly -> reassembly.frame }

private class Reassembly(val pending: List<Byte> = emptyList(), val frame: ByteArray? = null) {
    fun push(byte: Byte): Reassembly {
        val buffer = resync(pending + byte)
        return if (isFrame(buffer)) {
            Reassembly(
                frame = buffer.toByteArray(),
            )
        } else {
            Reassembly(buffer)
        }
    }
}

private const val FRAME_START: Byte = 0xF8.toByte()
private const val PROPERTY_VALUES_OVERHEAD = 5
private const val MAXIMUM_LENGTH = 255 + PROPERTY_VALUES_OVERHEAD

/**
 * Drops what can't start a frame: a start byte followed by no frame command (one cut off at
 * the end of a notification, whose next one starts a new frame), or a buffer past its length.
 */
private tailrec fun resync(buffer: List<Byte>): List<Byte> {
    val start = buffer.dropWhile { byte -> byte != FRAME_START }
    val command = start.command
    val isFrameCommand = command == null || command in FRAME_COMMANDS
    val fitsLength = start.size <= (getExpectedLength(start) ?: MAXIMUM_LENGTH)
    return if (isFrameCommand && fitsLength) start else resync(start.drop(1))
}

private const val MINIMUM_LENGTH = 4

private fun isFrame(buffer: List<Byte>): Boolean {
    val hasMinimumLength = buffer.size >= MINIMUM_LENGTH
    if (!hasMinimumLength) return false
    val endsWithFrameEnd = buffer.last() == FRAME_END
    val hasExpectedLength = buffer.size == (getExpectedLength(buffer) ?: buffer.size)
    val hasValidChecksum = buffer[buffer.size - 2] == checksum(buffer.subList(1, buffer.size - 2))
    return endsWithFrameEnd && hasExpectedLength && hasValidChecksum
}

private val FIXED_LENGTH_COMMANDS = setOf(
    STATUS_COMMAND_BYTE,
    DEVICE_INFO_COMMAND_BYTE,
    LEGACY_PARAMETERS_COMMAND_BYTE,
    RECORD_COMMAND_BYTE,
)
private val FRAME_COMMANDS = FIXED_LENGTH_COMMANDS + PROPERTY_VALUES_COMMAND_BYTE
private const val FIXED_LENGTH = 20

/**
 * A-frame lengths are fixed. B2 (`F8 B2 N … CHK FD`) carries N payload bytes; seen on the
 * treadmill.
 */
private fun getExpectedLength(buffer: List<Byte>): Int? {
    val command = buffer.command ?: return null
    return when (command) {
        in FIXED_LENGTH_COMMANDS -> FIXED_LENGTH

        PROPERTY_VALUES_COMMAND_BYTE -> buffer.getOrNull(2)?.let { payloadLength ->
            payloadLength.toUByte().toInt() + PROPERTY_VALUES_OVERHEAD
        }

        else -> null
    }
}
