package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import dev.bashforgo.walkingpad.lib.extensions.toBytes
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.time.Instant

internal const val DEVICE_INFO_COMMAND_BYTE: Byte = 0xA5.toByte()

private const val NUMBER_OF_TIME_BYTES = 4

/**
 * `F7 A5 <u32 UTC seconds> 00 00 CHK FD`. The trailing u16
 * is a user ID; zero is fine.
 */
internal fun deviceInfoRequest(now: Instant): Request = request(
    DEVICE_INFO_COMMAND_BYTE,
    now.epochSeconds.toUInt().toBytes(NUMBER_OF_TIME_BYTES) + byteArrayOf(0, 0),
    Priority.SETTING,
)

private val INDEXES_OF_MODEL_BYTES = 3..4
private const val INDEX_OF_MAXIMUM_SPEED_BYTE = 7
private const val INDEX_OF_MINIMUM_SPEED_BYTE = 8
private const val INDEX_OF_FIRMWARE_VERSION_BYTE = 15
private const val INDEX_OF_PROTOCOL_VERSION_BYTE = 16

/**
 * The [DeviceInfo] in an `A5` frame, or null for any other frame.
 */
internal fun parseDeviceInfo(frame: ByteArray): DeviceInfo? =
    if (frame.command == DEVICE_INFO_COMMAND_BYTE) {
        DeviceInfo(
            model = String.fromBytes(frame.slice(INDEXES_OF_MODEL_BYTES)),
            maximumSpeed = Speed.fromByte(frame[INDEX_OF_MAXIMUM_SPEED_BYTE]),
            minimumSpeed = Speed.fromByte(frame[INDEX_OF_MINIMUM_SPEED_BYTE]),
            firmwareVersion = UInt.fromByte(frame[INDEX_OF_FIRMWARE_VERSION_BYTE]),
            protocolVersion = UInt.fromByte(frame[INDEX_OF_PROTOCOL_VERSION_BYTE]),
        )
    } else {
        null
    }
