package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.deviceInfoRequest
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import kotlin.time.Clock

/**
 * Asks the connected treadmill for its [DeviceInfo], only if its status, polled first, shows that
 * asking keeps the workout: the belt runs, or there is no workout to end (time, distance and
 * steps at 0). Otherwise it sends nothing and returns [Reply.NotSent]. See [rawDeviceInfo]; keep
 * the result.
 */
public suspend fun Connection.deviceInfo(): Reply<DeviceInfo> =
    sendIf(deviceInfoRequest(Clock.System.now()), ::parseDeviceInfo) { status ->
        status.beltState == BeltState.RUNNING || !status.hasWorkout
    }

/**
 * Asks the connected treadmill for its [DeviceInfo], whatever its status. This also sets its
 * clock to UTC, which ends the workout if the belt is stopped: time, distance and steps go to 0.
 * A running workout is kept. [deviceInfo] checks the status first.
 */
public suspend fun Connection.rawDeviceInfo(): Reply<DeviceInfo> =
    exchange(deviceInfoRequest(Clock.System.now()), ::parseDeviceInfo)
