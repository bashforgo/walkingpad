package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.time.Instant

private const val DEVICE_INFO: Byte = 0xA5.toByte()

private const val MODEL = 3
private const val SPORT_SPEED = 7
private const val MINIMUM_SPEED = 8
private const val FIRMWARE_VERSION = 15
private const val PROTOCOL_VERSION = 16

private const val U32_BYTES = 4

/**
 * `F7 A5 <u32 UTC seconds> 00 00 CHK FD`. The trailing u16
 * is a user ID; zero is fine.
 */
internal fun deviceInfoRequest(now: Instant): Request = request(
    DEVICE_INFO,
    byteArrayFromLong(now.epochSeconds) + byteArrayOf(0, 0),
    Priority.SETTING
)

/**
 * The [DeviceInfo] in an `A5` frame, or null for any other frame.
 */
internal fun parseDeviceInfo(frame: ByteArray): DeviceInfo? =
    frame.takeIf { it[1] == DEVICE_INFO }?.let {
        DeviceInfo(
            model = it.decodeToString(MODEL, MODEL + 2),
            sportSpeed = Speed.fromCode(UInt.fromByte(it[SPORT_SPEED])),
            minimumSpeed = Speed.fromCode(UInt.fromByte(it[MINIMUM_SPEED])),
            firmwareVersion = UInt.fromByte(it[FIRMWARE_VERSION]),
            protocolVersion = UInt.fromByte(it[PROTOCOL_VERSION])
        )
    }

// The low four bytes, big-endian: a u32.
private fun byteArrayFromLong(value: Long): ByteArray =
    ByteArray(U32_BYTES) { (value shr (Byte.SIZE_BITS * (U32_BYTES - 1 - it))).toByte() }
