package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.legacy.LegacyParameter
import dev.bashforgo.walkingpad.lib.legacy.LegacyParameters
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem

internal const val LEGACY_PARAMETERS_COMMAND_BYTE: Byte = 0xA6.toByte()
private const val CALIBRATION: Byte = 2

private const val QUERY: Byte = 0

/**
 * `F7 A6 00 00 00 00 00 A6 FD`: read-only; the treadmill sends an `A6` [LegacyParameters] frame.
 */
internal val legacyParametersRequest: Request =
    request(LEGACY_PARAMETERS_COMMAND_BYTE, byteArrayOf(QUERY, 0, 0, 0, 0), Priority.READ)

/** `F7 A6 02 00 00 00 01 A9 FD`: starts the belt calibration. */
internal val calibrationStartRequest: Request =
    request(LEGACY_PARAMETERS_COMMAND_BYTE, byteArrayOf(CALIBRATION, 0, 0, 0, 1), Priority.CONTROL)

/** `F7 A6 02 00 00 00 00 A8 FD`: ends the belt calibration. */
internal val calibrationStopRequest: Request =
    request(LEGACY_PARAMETERS_COMMAND_BYTE, byteArrayOf(CALIBRATION, 0, 0, 0, 0), Priority.CONTROL)

/** `F7 A6 <key> 00 00 00 <value> CHK FD`. */
internal fun <T> legacyParameterRequest(parameter: LegacyParameter<T>, value: T): Request {
    val code = parameter.encode(value)
    require(code <= UByte.MAX_VALUE) { "$parameter value doesn't fit in a frame: $value" }
    return request(
        LEGACY_PARAMETERS_COMMAND_BYTE,
        byteArrayOf(parameter.key, 0, 0, 0, code.toByte()),
        Priority.SETTING,
    )
}

private const val INDEX_OF_MAXIMUM_SPEED_BYTE = 7
private const val INDEX_OF_STARTUP_SPEED_BYTE = 8
private const val INDEX_OF_STARTUP_TYPE_BYTE = 9
private const val INDEX_OF_SENSITIVITY_BYTE = 10
private const val INDEX_OF_PANEL_BYTE = 11
private const val INDEX_OF_CHILD_LOCK_BYTE = 12
private const val INDEX_OF_UNIT_SYSTEM_BYTE = 13
private const val INDEX_OF_MAXIMUM_WALKING_SPEED_BYTE = 14

/**
 * The [LegacyParameters] in an `A6` frame, or null for any other frame.
 * The goal (bytes 2–5) and calibration (byte 6) are left out.
 */
internal fun parseLegacyParameters(frame: ByteArray): LegacyParameters? =
    if (frame.command == LEGACY_PARAMETERS_COMMAND_BYTE) {
        LegacyParameters(
            maximumSpeed = Speed.fromByte(frame[INDEX_OF_MAXIMUM_SPEED_BYTE]),
            startupSpeed = Speed.fromByte(frame[INDEX_OF_STARTUP_SPEED_BYTE]),
            startupType = StartupType.fromByte(frame[INDEX_OF_STARTUP_TYPE_BYTE]),
            sensitivity = Sensitivity.fromByte(frame[INDEX_OF_SENSITIVITY_BYTE]),
            panel = PanelReadout.fromByte(frame[INDEX_OF_PANEL_BYTE]),
            isChildLockOn = Boolean.fromByte(frame[INDEX_OF_CHILD_LOCK_BYTE]),
            unitSystem = UnitSystem.fromByte(frame[INDEX_OF_UNIT_SYSTEM_BYTE]),
            maximumWalkingSpeed = Speed.fromByte(frame[INDEX_OF_MAXIMUM_WALKING_SPEED_BYTE]),
        )
    } else {
        null
    }
