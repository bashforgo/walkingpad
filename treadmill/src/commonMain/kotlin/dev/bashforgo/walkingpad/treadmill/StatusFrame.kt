package dev.bashforgo.walkingpad.treadmill

import kotlin.time.Duration.Companion.seconds

private const val STATUS: Byte = 0xA2.toByte()

private const val BELT_STATE = 2
private const val SPEED = 3
private const val MODE = 4
private const val TIME = 5
private const val DISTANCE = 8
private const val STEPS = 11
private const val ERROR_CODE = 15
private const val REMOTE_KEY = 16

/**
 * `F7 A2 00 00 A2 FD`: read-only, answered by an `A2` [Status] frame.
 */
internal val statusRequest: ByteArray = request(STATUS, byteArrayOf(0, 0))

/**
 * The [Status] in an `A2` frame, or null for any other frame.
 */
internal fun parseStatus(frame: ByteArray): Status? = frame.takeIf { it[1] == STATUS }?.let {
    Status(
        beltState = BeltState.fromCode(it.unsigned(BELT_STATE)),
        speed = Speed.fromTenthsKmh(it.unsigned(SPEED)),
        mode = Mode.fromCode(it.unsigned(MODE)),
        time = it.u24(TIME).seconds,
        distance = Distance.fromTensOfMeters(it.u24(DISTANCE)),
        steps = it.u24(STEPS),
        errorCode = it.unsigned(ERROR_CODE),
        remoteKey = RemoteKey.fromCode(it.unsigned(REMOTE_KEY))
    )
}
