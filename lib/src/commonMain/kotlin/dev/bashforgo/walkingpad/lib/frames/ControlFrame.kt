package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed

private const val CONTROL: Byte = 0xA2.toByte()

private const val SET_SPEED: Byte = 1
private const val SET_MODE: Byte = 2
private const val START_STOP: Byte = 4

private val SETTABLE_MODES = setOf(Mode.AUTO, Mode.MANUAL, Mode.STANDBY)

/** `F7 A2 01 <speed> CHK FD`, the speed in 0.1 km/h. */
internal fun speedRequest(speed: Speed): ByteArray {
    val code = speed.toCode()
    require(code <= UByte.MAX_VALUE) { "Speed doesn't fit in a frame: $speed" }
    return request(CONTROL, byteArrayOf(SET_SPEED, code.toByte()))
}

/** `F7 A2 02 <mode> CHK FD`; only auto, manual and standby can be set. */
internal fun modeRequest(mode: Mode): ByteArray {
    require(mode in SETTABLE_MODES) { "Can't set mode $mode" }
    return request(CONTROL, byteArrayOf(SET_MODE, checkNotNull(mode.code).toByte()))
}

/** `F7 A2 04 01 A7 FD`: starts a stopped belt and stops a running one, the same frame both ways. */
internal val startStopRequest: ByteArray = request(CONTROL, byteArrayOf(START_STOP, 1))
