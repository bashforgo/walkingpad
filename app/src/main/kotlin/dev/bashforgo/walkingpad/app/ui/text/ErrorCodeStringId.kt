package dev.bashforgo.walkingpad.app.ui.text

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.lib.model.ErrorCode

/**
 * The string ID of [errorCode]'s panel code, terse, for the screen and `Notifier`'s
 * notifications.
 */
@StringRes
internal fun errorCodeStringId(errorCode: ErrorCode): Int = when (errorCode) {
    ErrorCode.NONE -> R.string.error_code_none
    ErrorCode.SOFTWARE_OVERCURRENT -> R.string.error_code_software_overcurrent
    ErrorCode.HARDWARE_OVERCURRENT -> R.string.error_code_hardware_overcurrent
    ErrorCode.IPM_OVERHEATING -> R.string.error_code_ipm_overheating
    ErrorCode.LOW_VOLTAGE -> R.string.error_code_low_voltage
    ErrorCode.HIGH_VOLTAGE -> R.string.error_code_high_voltage
    ErrorCode.MOTOR_PHASE_LOSS -> R.string.error_code_motor_phase_loss
    ErrorCode.MOTOR_BLOCKED -> R.string.error_code_motor_blocked
    ErrorCode.SENSOR_FAILURE -> R.string.error_code_sensor_failure
    ErrorCode.MOTOR_START_FAILURE -> R.string.error_code_motor_start_failure
    ErrorCode.MOTOR_OVERCURRENT -> R.string.error_code_motor_overcurrent
    ErrorCode.OVERLOAD -> R.string.error_code_overload
    ErrorCode.HALL_SIGNAL_LOSS -> R.string.error_code_hall_signal_loss
    ErrorCode.COMMUNICATION_FAILURE -> R.string.error_code_communication_failure
    ErrorCode.UNKNOWN -> R.string.error_code_unknown
}
