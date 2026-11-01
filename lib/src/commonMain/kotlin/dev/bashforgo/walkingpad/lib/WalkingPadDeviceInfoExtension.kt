package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.deviceInfoRequest
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import kotlin.time.Clock

/**
 * Asks the connected treadmill for its [DeviceInfo]. This also sets its clock to UTC, which
 * ends the workout if the belt is stopped: time, distance and steps go to 0. A running
 * workout is kept. So ask once, before the workout, and keep the result.
 */
public suspend fun WalkingPad.deviceInfo(): DeviceInfo =
    exchange(deviceInfoRequest(Clock.System.now()), ::parseDeviceInfo)
