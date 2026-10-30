package dev.bashforgo.walkingpad.treadmill

import kotlin.time.Instant

private const val DEVICE_INFO: Byte = 0xA5.toByte()

private const val MODEL = 3
private const val SPORT_SPEED = 7
private const val MINIMUM_SPEED = 8
private const val FIRMWARE_VERSION = 15
private const val PROTOCOL_VERSION = 16

private const val U32_BYTES = 4

/**
 * `F7 A5 <u32 UTC seconds> 00 00 CHK FD`. The trailing u16 is sent as zero.
 */
internal fun deviceInfoRequest(now: Instant): ByteArray =
    request(DEVICE_INFO, now.epochSeconds.toU32() + byteArrayOf(0, 0))

/**
 * The [DeviceInfo] in an `A5` frame, or null for any other frame.
 */
internal fun parseDeviceInfo(frame: ByteArray): DeviceInfo? =
    frame.takeIf { it[1] == DEVICE_INFO }?.let {
        DeviceInfo(
            model = it.decodeToString(MODEL, MODEL + 2),
            sportSpeed = Speed.fromTenthsKmh(it.unsigned(SPORT_SPEED)),
            minimumSpeed = Speed.fromTenthsKmh(it.unsigned(MINIMUM_SPEED)),
            firmwareVersion = it.unsigned(FIRMWARE_VERSION),
            protocolVersion = it.unsigned(PROTOCOL_VERSION)
        )
    }

private fun Long.toU32(): ByteArray =
    ByteArray(U32_BYTES) { (this shr (Byte.SIZE_BITS * (U32_BYTES - 1 - it))).toByte() }
