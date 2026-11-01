package dev.bashforgo.walkingpad.lib.frames

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.transform

/**
 * The valid reply frames in a stream of notifications. A notification can hold several frames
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
                frame = buffer.toByteArray()
            )
        } else {
            Reassembly(buffer)
        }
    }
}

private const val REPLY_START: Byte = 0xF8.toByte()
private const val PROPERTY_VALUES_OVERHEAD = 5
private const val MAX_LENGTH = 255 + PROPERTY_VALUES_OVERHEAD

private tailrec fun resync(buffer: List<Byte>): List<Byte> {
    val start = buffer.dropWhile { byte -> byte != REPLY_START }
    return if (start.size >
        (getExpectedLength(start) ?: MAX_LENGTH)
    ) {
        resync(start.drop(1))
    } else {
        start
    }
}

private const val MIN_LENGTH = 4

private fun isFrame(buffer: List<Byte>): Boolean = buffer.size >= MIN_LENGTH &&
    buffer.last() == FRAME_END &&
    buffer.size == (getExpectedLength(buffer) ?: buffer.size) &&
    buffer[buffer.size - 2] == checksum(buffer.subList(1, buffer.size - 2))

private const val RECORD_COMMAND_BYTE: Byte = 0xA7.toByte()
private val FIXED_LENGTH_REPLIES = setOf(
    STATUS_COMMAND_BYTE,
    DEVICE_INFO_COMMAND_BYTE,
    PARAMETERS_COMMAND_BYTE,
    RECORD_COMMAND_BYTE
)
private const val FIXED_LENGTH = 20

// A-frame lengths are fixed. B2 (`F8 B2 N … CHK FD`) carries N payload bytes; seen on the
// treadmill.
private fun getExpectedLength(buffer: List<Byte>): Int? {
    val command = buffer.command ?: return null
    return when (command) {
        in FIXED_LENGTH_REPLIES -> FIXED_LENGTH

        PROPERTY_VALUES_COMMAND_BYTE -> buffer.getOrNull(2)?.let { payloadLength ->
            payloadLength.toUByte().toInt() + PROPERTY_VALUES_OVERHEAD
        }

        else -> null
    }
}
