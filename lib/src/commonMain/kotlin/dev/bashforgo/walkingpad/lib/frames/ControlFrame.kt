package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed

internal const val CONTROL_COMMAND_BYTE: Byte = 0xA2.toByte()

private const val SET_SPEED: Byte = 1

/** `F7 A2 01 <speed> CHK FD`, the speed in 0.1 km/h. */
internal fun speedRequest(speed: Speed): Request {
    val code = speed.toCode()
    require(code <= UByte.MAX_VALUE) { "Speed doesn't fit in a frame: $speed" }
    return request(
        CONTROL_COMMAND_BYTE,
        byteArrayOf(SET_SPEED, code.toByte()),
        Priority.CONTROL,
    )
}

private const val SET_MODE: Byte = 2

/** `F7 A2 02 <mode> CHK FD`; only [Mode.WRITABLE] modes. */
internal fun modeRequest(mode: Mode): Request = request(
    CONTROL_COMMAND_BYTE,
    byteArrayOf(SET_MODE, mode.writableCode().toByte()),
    Priority.CONTROL,
)

private const val START_STOP: Byte = 4

/** `F7 A2 04 01 A7 FD`: starts a stopped belt and stops a running one, the same frame both ways. */
internal val startStopRequest: Request =
    request(CONTROL_COMMAND_BYTE, byteArrayOf(START_STOP, 1), Priority.CONTROL)
