package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration

private const val STATUS: Byte = 0xA2.toByte()

/**
 * `F7 A2 00 00 A2 FD`: read-only; the reply is an `A2` [Status] frame.
 */
internal val statusRequest: Request = request(STATUS, byteArrayOf(0, 0), Priority.READ)

private const val BELT_STATE = 2
private const val SPEED = 3
private const val MODE = 4
private val TIME = 5..7
private val DISTANCE = 8..10
private val STEPS = 11..13
private const val ERROR_CODE = 15
private const val REMOTE_KEY = 16

/**
 * The [Status] in an `A2` frame, or null for any other frame.
 * Ignores bytes 14 and 17.
 */
internal fun parseStatus(frame: ByteArray): Status? {
    if (frame[1] != STATUS) return null
    return Status(
        beltState = BeltState.fromByte(frame[BELT_STATE]),
        speed = Speed.fromByte(frame[SPEED]),
        mode = Mode.fromByte(frame[MODE]),
        time = Duration.fromBytes(frame.slice(TIME)),
        distance = Distance.fromBytes(frame.slice(DISTANCE)),
        steps = UInt.fromBytes(frame.slice(STEPS)),
        errorCode = UInt.fromByte(frame[ERROR_CODE]),
        remoteKey = RemoteKey.fromByte(frame[REMOTE_KEY])
    )
}
