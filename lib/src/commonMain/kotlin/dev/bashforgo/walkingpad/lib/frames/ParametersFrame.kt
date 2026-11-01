package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.legacy.LegacyParameter
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Parameters
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem

private const val PARAMETERS: Byte = 0xA6.toByte()
private const val CALIBRATION: Byte = 2

private const val QUERY: Byte = 0

/**
 * `F7 A6 00 00 00 00 00 A6 FD`: read-only; the reply is an `A6` [Parameters] frame.
 */
internal val parametersQuery: Request =
    request(PARAMETERS, byteArrayOf(QUERY, 0, 0, 0, 0), Priority.READ)

/** `F7 A6 02 00 00 00 01 A9 FD`: starts the belt calibration. */
internal val calibrationStartRequest: Request =
    request(PARAMETERS, byteArrayOf(CALIBRATION, 0, 0, 0, 1), Priority.CONTROL)

/** `F7 A6 02 00 00 00 00 A8 FD`: ends the belt calibration. */
internal val calibrationStopRequest: Request =
    request(PARAMETERS, byteArrayOf(CALIBRATION, 0, 0, 0, 0), Priority.CONTROL)

/** `F7 A6 <key> 00 00 00 <value> CHK FD`. */
internal fun <T> legacyParameterRequest(parameter: LegacyParameter<T>, value: T): Request {
    val code = parameter.encode(value)
    require(code <= UByte.MAX_VALUE) { "$parameter value doesn't fit in a frame: $value" }
    return request(PARAMETERS, byteArrayOf(parameter.key, 0, 0, 0, code.toByte()), Priority.SETTING)
}

private const val MAX_SPEED = 7
private const val STARTUP_SPEED = 8
private const val STARTUP_TYPE = 9
private const val SENSITIVITY = 10
private const val PANEL = 11
private const val CHILD_LOCK = 12
private const val UNIT_SYSTEM = 13
private const val MAX_WALKING_SPEED = 14

/**
 * The [Parameters] in an `A6` frame, or null for any other frame.
 * The goal (bytes 2–5) and calibration (byte 6) are left out.
 */
internal fun parseParameters(frame: ByteArray): Parameters? =
    frame.takeIf { it[1] == PARAMETERS }?.let {
        Parameters(
            maxSpeed = Speed.fromCode(UInt.fromByte(it[MAX_SPEED])),
            startupSpeed = Speed.fromCode(UInt.fromByte(it[STARTUP_SPEED])),
            startupType = StartupType.fromCode(UInt.fromByte(it[STARTUP_TYPE])),
            sensitivity = Sensitivity.fromCode(UInt.fromByte(it[SENSITIVITY])),
            panel = PanelReadout.fromBitmask(UInt.fromByte(it[PANEL])),
            childLock = Boolean.fromByte(it[CHILD_LOCK]),
            unitSystem = UnitSystem.fromCode(UInt.fromByte(it[UNIT_SYSTEM])),
            maxWalkingSpeed = Speed.fromCode(UInt.fromByte(it[MAX_WALKING_SPEED]))
        )
    }
