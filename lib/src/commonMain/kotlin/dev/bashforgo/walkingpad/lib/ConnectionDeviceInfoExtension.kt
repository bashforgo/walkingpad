package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.deviceInfoRequest
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.unchecked.UncheckedConnection
import kotlin.time.Clock

/**
 * Asks the connected treadmill for its [DeviceInfo], only if its status, polled first, shows that
 * asking keeps the workout: the belt runs, or there is no workout to end (duration, distance and
 * steps at 0). Otherwise it sends nothing and returns [Reply.NotSent]. See
 * [UncheckedConnection.deviceInfo]; keep the result.
 */
public suspend fun Connection.deviceInfo(): Reply<DeviceInfo> =
    sendIf(deviceInfoRequest(Clock.System.now()), ::parseDeviceInfo) { status ->
        val isBeltRunning = status.beltState == BeltState.RUNNING
        isBeltRunning || !status.hasWorkout
    }
