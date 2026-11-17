package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration

internal const val STATUS_COMMAND_BYTE: Byte = 0xA2.toByte()

/**
 * `F7 A2 00 00 A2 FD`: read-only; the treadmill sends an `A2` [Status] frame.
 */
internal val statusRequest: Request = request(STATUS_COMMAND_BYTE, byteArrayOf(0, 0), Priority.READ)

private const val INDEX_OF_BELT_STATE_BYTE = 2
private const val INDEX_OF_SPEED_BYTE = 3
private const val INDEX_OF_MODE_BYTE = 4
private val INDEXES_OF_DURATION_BYTES = 5..7
private val INDEXES_OF_DISTANCE_BYTES = 8..10
private val INDEXES_OF_NUMBER_OF_STEPS_BYTES = 11..13
private const val INDEX_OF_ERROR_CODE_BYTE = 15
private const val INDEX_OF_REMOTE_KEY_BYTE = 16

/**
 * The [Status] in an `A2` frame, or null for any other frame.
 * Ignores bytes 14 and 17.
 */
internal fun parseStatus(frame: ByteArray): Status? = if (frame.command == STATUS_COMMAND_BYTE) {
    Status(
        beltState = BeltState.fromByte(frame[INDEX_OF_BELT_STATE_BYTE]),
        speed = Speed.fromByte(frame[INDEX_OF_SPEED_BYTE]),
        mode = Mode.fromByte(frame[INDEX_OF_MODE_BYTE]),
        duration = Duration.fromBytes(frame.slice(INDEXES_OF_DURATION_BYTES)),
        distance = Distance.fromBytes(frame.slice(INDEXES_OF_DISTANCE_BYTES)),
        numberOfSteps = UInt.fromBytes(frame.slice(INDEXES_OF_NUMBER_OF_STEPS_BYTES)),
        errorCode = ErrorCode.fromByte(frame[INDEX_OF_ERROR_CODE_BYTE]),
        remoteKey = RemoteKey.fromByte(frame[INDEX_OF_REMOTE_KEY_BYTE]),
    )
} else {
    null
}
