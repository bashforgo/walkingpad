package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.deviceInfoRequest
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.withTimeoutOrNull

private val REPLY_TIMEOUT = 3.seconds

/**
 * Asks the connected treadmill for its [DeviceInfo]. This also sets its clock to UTC, which
 * ends the workout if the belt is stopped: time, distance and steps go to 0. A running
 * workout is kept. So ask once, before the workout, and keep the result.
 */
public suspend fun WalkingPad.deviceInfo(): DeviceInfo = withTimeoutOrNull(REPLY_TIMEOUT) {
    replies.onSubscription { write(deviceInfoRequest(Clock.System.now())) }
        .mapNotNull(::parseDeviceInfo)
        .first()
} ?: error("No device info reply within $REPLY_TIMEOUT")
