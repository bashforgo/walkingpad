package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration.Companion.seconds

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
internal fun parseStatus(frame: ByteArray): Status? = frame.takeIf { it[1] == STATUS }?.let {
    Status(
        beltState = BeltState.fromCode(UInt.fromByte(it[BELT_STATE])),
        speed = Speed.fromCode(UInt.fromByte(it[SPEED])),
        mode = Mode.fromCode(UInt.fromByte(it[MODE])),
        time = UInt.fromBytes(it.slice(TIME)).toLong().seconds,
        distance = Distance.fromTensOfMeters(UInt.fromBytes(it.slice(DISTANCE))),
        steps = UInt.fromBytes(it.slice(STEPS)),
        errorCode = UInt.fromByte(it[ERROR_CODE]),
        remoteKey = RemoteKey.fromCode(UInt.fromByte(it[REMOTE_KEY]))
    )
}
