package dev.bashforgo.walkingpad.lib.model

/** The outcome of asking for the [DeviceInfo] at a given status. */
public sealed interface DeviceInfoResult {
    /** The treadmill answered with [deviceInfo]. */
    public data class Received(val deviceInfo: DeviceInfo) : DeviceInfoResult

    /** Nothing was sent: asking would have ended the treadmill's workout. */
    public data object WouldEndWorkout : DeviceInfoResult
}
