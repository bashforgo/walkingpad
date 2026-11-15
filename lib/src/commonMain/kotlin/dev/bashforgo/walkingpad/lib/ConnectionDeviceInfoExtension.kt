package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.deviceInfoRequest
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import kotlin.time.Clock

/**
 * Asks the connected treadmill for its [DeviceInfo], whatever its status; keep the result. This
 * also sets its clock to UTC, which **ends the workout if the belt is stopped** (duration,
 * distance and steps go to 0), though it doesn't always. A running workout is kept.
 */
public suspend fun Connection.deviceInfo(): Reply<DeviceInfo> =
    exchange(deviceInfoRequest(Clock.System.now()), ::parseDeviceInfo)
