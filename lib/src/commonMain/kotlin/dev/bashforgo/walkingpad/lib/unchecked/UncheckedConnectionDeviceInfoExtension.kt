package dev.bashforgo.walkingpad.lib.unchecked

import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.deviceInfo
import dev.bashforgo.walkingpad.lib.exchange
import dev.bashforgo.walkingpad.lib.frames.deviceInfoRequest
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import kotlin.time.Clock

/**
 * Asks the connected treadmill for its [DeviceInfo], whatever its status. This also sets its
 * clock to UTC, which ends the workout if the belt is stopped (duration, distance and steps go to
 * 0), though it doesn't always. A running workout is kept. [Connection.deviceInfo] checks the
 * status first.
 */
public suspend fun UncheckedConnection.deviceInfo(): Reply<DeviceInfo> =
    connection.exchange(deviceInfoRequest(Clock.System.now()), ::parseDeviceInfo)
