package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.time.Instant

private const val DEVICE_INFO: Byte = 0xA5.toByte()

/**
 * `F7 A5 <u32 UTC seconds> 00 00 CHK FD`. The trailing u16
 * is a user ID; zero is fine.
 */
internal fun deviceInfoRequest(now: Instant): Request = request(
    DEVICE_INFO,
    byteArrayFromLong(now.epochSeconds) + byteArrayOf(0, 0),
    Priority.SETTING
)

private val MODEL = 3..4
private const val SPORT_SPEED = 7
private const val MINIMUM_SPEED = 8
private const val FIRMWARE_VERSION = 15
private const val PROTOCOL_VERSION = 16

/**
 * The [DeviceInfo] in an `A5` frame, or null for any other frame.
 */
internal fun parseDeviceInfo(frame: ByteArray): DeviceInfo? {
    if (frame[1] != DEVICE_INFO) return null
    return DeviceInfo(
        model = String.fromBytes(frame.slice(MODEL)),
        sportSpeed = Speed.fromByte(frame[SPORT_SPEED]),
        minimumSpeed = Speed.fromByte(frame[MINIMUM_SPEED]),
        firmwareVersion = UInt.fromByte(frame[FIRMWARE_VERSION]),
        protocolVersion = UInt.fromByte(frame[PROTOCOL_VERSION])
    )
}

private const val U32_BYTES = 4

// The low four bytes, big-endian: a u32.
private fun byteArrayFromLong(value: Long): ByteArray = ByteArray(U32_BYTES) { index ->
    (value shr (Byte.SIZE_BITS * (U32_BYTES - 1 - index))).toByte()
}
