package dev.bashforgo.walkingpad.treadmill

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.transform

private const val REQUEST_START: Byte = 0xF7.toByte()
private const val REPLY_START: Byte = 0xF8.toByte()
private const val END: Byte = 0xFD.toByte()

private const val PROPERTY_VALUES: Byte = 0xB2.toByte()
private val FIXED_LENGTH_REPLIES = setOf(0xA2, 0xA5, 0xA6, 0xA7).map { it.toByte() }.toSet()

private const val FIXED_LENGTH = 20
private const val PROPERTY_VALUES_OVERHEAD = 5
private const val MIN_LENGTH = 4
private const val MAX_LENGTH = 255 + PROPERTY_VALUES_OVERHEAD

private const val U24_BYTES = 3

/**
 * The valid reply frames in a stream of notifications. A notification can hold several frames
 * (the treadmill sends `A5` and `B2` in one), so frames are reassembled byte by byte.
 */
internal fun Flow<ByteArray>.frames(): Flow<ByteArray> =
    transform { notification -> notification.forEach { emit(it) } }
        .scan(Reassembly(), Reassembly::push)
        .mapNotNull { it.frame }

private class Reassembly(val pending: List<Byte> = emptyList(), val frame: ByteArray? = null) {
    fun push(byte: Byte): Reassembly {
        val buffer = resync(pending + byte)
        return if (buffer.isFrame()) {
            Reassembly(
                frame = buffer.toByteArray()
            )
        } else {
            Reassembly(buffer)
        }
    }
}

private tailrec fun resync(buffer: List<Byte>): List<Byte> {
    val start = buffer.dropWhile { it != REPLY_START }
    return if (start.size > (start.expectedLength() ?: MAX_LENGTH)) resync(start.drop(1)) else start
}

private fun List<Byte>.isFrame(): Boolean = size >= MIN_LENGTH &&
    last() == END &&
    size == (expectedLength() ?: size) &&
    this[size - 2] == checksum(subList(1, size - 2))

// A-frame lengths are fixed. B2 (`F8 B2 N … CHK FD`) carries N payload bytes; seen on the
// treadmill.
private fun List<Byte>.expectedLength(): Int? {
    val command = getOrNull(1) ?: return null
    return when (command) {
        in FIXED_LENGTH_REPLIES -> FIXED_LENGTH
        PROPERTY_VALUES -> getOrNull(2)?.let { it.toUByte().toInt() + PROPERTY_VALUES_OVERHEAD }
        else -> null
    }
}

internal fun request(command: Byte, payload: ByteArray): ByteArray {
    val body = byteArrayOf(command) + payload
    return byteArrayOf(REQUEST_START) + body + checksum(body.asList()) + END
}

private fun checksum(body: List<Byte>): Byte = body.sumOf { it.toInt() }.toByte()

internal fun ByteArray.unsigned(index: Int): Int = this[index].toUByte().toInt()

internal fun ByteArray.u24(index: Int): Int =
    asList().subList(index, index + U24_BYTES).number().toInt()

/** These bytes as one big-endian unsigned number. */
internal fun List<Byte>.number(): Long =
    fold(0L) { value, byte -> (value shl Byte.SIZE_BITS) or byte.toUByte().toLong() }
