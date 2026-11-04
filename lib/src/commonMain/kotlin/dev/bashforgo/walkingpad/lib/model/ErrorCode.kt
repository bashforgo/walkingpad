package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/**
 * An error the treadmill reports, likely the code its console shows as `E01`–`E15`, as its manual
 * names them.
 */
public enum class ErrorCode(internal val codes: Set<UInt> = emptySet()) {
    /** No error. */
    NONE(0u),

    /** E01: software overcurrent. */
    SOFTWARE_OVERCURRENT(1u),

    /** E02: hardware overcurrent. */
    HARDWARE_OVERCURRENT(2u),

    /** E03: the motor driver's IPM module overheats. */
    IPM_OVERHEATING(3u),

    /** E04: low-voltage protection. */
    LOW_VOLTAGE(4u),

    /** E05: high-voltage protection. */
    HIGH_VOLTAGE(5u),

    /** E06: motor phase loss protection. */
    MOTOR_PHASE_LOSS(6u),

    /** E07: motor block rotation protection, the motor is blocked from turning. */
    MOTOR_BLOCKED(7u),

    /** E08: the manual's "sensor fault". */
    SENSOR_FAILURE(8u),

    /** E09: the motor is unable to start. */
    MOTOR_START_FAILURE(9u),

    /** E12: motor overcurrent protection. */
    MOTOR_OVERCURRENT(12u),

    /** E13: overloading protection. */
    OVERLOAD(13u),

    /** E14: the motor's hall signal is lost. */
    HALL_SIGNAL_LOSS(14u),

    /** E15: the manual's "communication fault". */
    COMMUNICATION_FAILURE(15u),

    /**
     * A code with no other entry. One more is known, `0xE0`, only to refuse a mode switch in
     * manual mode; its meaning is unknown.
     */
    UNKNOWN,

    ;

    constructor(code: UInt) : this(setOf(code))

    internal companion object {
        fun fromCode(code: UInt): ErrorCode = entryOf(code, UNKNOWN, ErrorCode::codes)

        fun fromByte(byte: Byte): ErrorCode = fromCode(UInt.fromByte(byte))

        fun fromBytes(bytes: List<Byte>): ErrorCode = fromCode(UInt.fromBytes(bytes))
    }
}
