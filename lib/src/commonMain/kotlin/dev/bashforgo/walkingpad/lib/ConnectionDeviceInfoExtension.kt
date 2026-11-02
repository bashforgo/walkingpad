package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.deviceInfoRequest
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.DeviceInfoResult
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Clock

/**
 * Asks the connected treadmill for its [DeviceInfo], only if [status], the latest one, shows that
 * asking keeps the workout: the belt runs, or there is no workout to end (time, distance and
 * steps at 0). Otherwise it sends nothing and returns [DeviceInfoResult.WouldEndWorkout]. See
 * [rawDeviceInfo]; keep the result.
 */
public suspend fun Connection.deviceInfo(status: Status): DeviceInfoResult =
    if (status.beltState == BeltState.RUNNING || !status.hasWorkout) {
        DeviceInfoResult.Received(rawDeviceInfo())
    } else {
        DeviceInfoResult.WouldEndWorkout
    }

/**
 * Asks the connected treadmill for its [DeviceInfo], whatever its status. This also sets its
 * clock to UTC, which ends the workout if the belt is stopped: time, distance and steps go to 0.
 * A running workout is kept. [deviceInfo] checks the status first.
 */
public suspend fun Connection.rawDeviceInfo(): DeviceInfo =
    exchange(deviceInfoRequest(Clock.System.now()), ::parseDeviceInfo)
