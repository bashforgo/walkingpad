package dev.bashforgo.walkingpad.treadmill

import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.transform

private const val REQUEST_START: Byte = 0xF7.toByte()
private const val REPLY_START: Byte = 0xF8.toByte()
private const val END: Byte = 0xFD.toByte()

private const val DEVICE_INFO: Byte = 0xA5.toByte()
private const val PROPERTY_VALUES: Byte = 0xB2.toByte()
private val FIXED_LENGTH_REPLIES = setOf(0xA2, 0xA5, 0xA6, 0xA7).map { it.toByte() }.toSet()

private const val FIXED_LENGTH = 20
private const val PROPERTY_VALUES_OVERHEAD = 5
private const val MIN_LENGTH = 4
private const val MAX_LENGTH = 255 + PROPERTY_VALUES_OVERHEAD

private const val DEVICE_INFO_MODEL = 3
private const val DEVICE_INFO_SPORT_SPEED = 7
private const val DEVICE_INFO_MINIMUM_SPEED = 8
private const val DEVICE_INFO_FIRMWARE_VERSION = 15
private const val DEVICE_INFO_PROTOCOL_VERSION = 16

private const val U32_BYTES = 4

/**
 * `F7 A5 <u32 UTC seconds> 00 00 CHK FD`. The trailing u16 is sent as zero.
 */
internal fun deviceInfoRequest(now: Instant): ByteArray =
    request(DEVICE_INFO, now.epochSeconds.toU32() + byteArrayOf(0, 0))

/**
 * The [DeviceInfo] in an `A5` frame from [frames], or null for any other frame.
 */
internal fun parseDeviceInfo(frame: ByteArray): DeviceInfo? =
    frame.takeIf { it[1] == DEVICE_INFO }?.let {
        DeviceInfo(
            model = it.decodeToString(DEVICE_INFO_MODEL, DEVICE_INFO_MODEL + 2),
            sportSpeed = Speed.fromTenthsKmh(it.unsigned(DEVICE_INFO_SPORT_SPEED)),
            minimumSpeed = Speed.fromTenthsKmh(it.unsigned(DEVICE_INFO_MINIMUM_SPEED)),
            firmwareVersion = it.unsigned(DEVICE_INFO_FIRMWARE_VERSION),
            protocolVersion = it.unsigned(DEVICE_INFO_PROTOCOL_VERSION)
        )
    }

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

private fun request(command: Byte, payload: ByteArray): ByteArray {
    val body = byteArrayOf(command) + payload
    return byteArrayOf(REQUEST_START) + body + checksum(body.asList()) + END
}

private fun checksum(body: List<Byte>): Byte = body.sumOf { it.toInt() }.toByte()

private fun ByteArray.unsigned(index: Int): Int = this[index].toUByte().toInt()

private fun Long.toU32(): ByteArray =
    ByteArray(U32_BYTES) { (this shr (Byte.SIZE_BITS * (U32_BYTES - 1 - it))).toByte() }
