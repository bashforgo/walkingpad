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

private const val METERS_PER_DISTANCE_UNIT = 10

/**
 * `F7 A2 00 00 A2 FD`: read-only, answered by an `A2` [Status] frame.
 */
internal val statusRequest: ByteArray = request(STATUS, byteArrayOf(0, 0))

/**
 * The [Status] in an `A2` frame, or null for any other frame.
 */
internal fun parseStatus(frame: ByteArray): Status? = frame.takeIf { it[1] == STATUS }?.let {
    Status(
        beltState = beltState(it.unsigned(BELT_STATE)),
        speed = Speed.fromTenthsKmh(it.unsigned(SPEED)),
        mode = mode(it.unsigned(MODE)),
        time = it.u24(TIME).seconds,
        distanceMeters = it.u24(DISTANCE) * METERS_PER_DISTANCE_UNIT,
        steps = it.u24(STEPS),
        errorCode = it.unsigned(ERROR_CODE),
        remoteKey = remoteKey(it.unsigned(REMOTE_KEY))
    )
}

private fun beltState(code: Int): BeltState =
    BeltState.entries.firstOrNull { code in it.codes } ?: BeltState.UNKNOWN

private fun mode(code: Int): Mode = Mode.entries.firstOrNull { it.code == code } ?: Mode.UNKNOWN

private fun remoteKey(code: Int): RemoteKey =
    RemoteKey.entries.firstOrNull { it.code == code } ?: RemoteKey.UNKNOWN
