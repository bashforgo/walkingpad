package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.powerOff
import dev.bashforgo.walkingpad.lib.powerOn
import dev.bashforgo.walkingpad.lib.setMode
import dev.bashforgo.walkingpad.lib.setSpeed
import dev.bashforgo.walkingpad.lib.start
import dev.bashforgo.walkingpad.lib.stop
import dev.bashforgo.walkingpad.lib.unchecked.startCalibration
import dev.bashforgo.walkingpad.lib.unchecked.stopCalibration
import dev.bashforgo.walkingpad.lib.unchecked.unchecked

suspend fun Treadmill.start(): Reply<Status> = requestStatus(Connection::start)

suspend fun Treadmill.stop(): Reply<Status> = requestStatus(Connection::stop)

/** Starts a calibration: after a countdown, the belt runs until [stopCalibration]. Unchecked. */
suspend fun Treadmill.startCalibration(): Reply<Unit> =
    request { connection -> connection.unchecked.startCalibration() }

/** Ends a calibration; unchecked, and ignored by the treadmill outside one. */
suspend fun Treadmill.stopCalibration(): Reply<Unit> =
    request { connection -> connection.unchecked.stopCalibration() }

suspend fun Treadmill.powerOff(): Reply<Status> = requestStatus(Connection::powerOff)

suspend fun Treadmill.powerOn(): Reply<Status> = requestStatus(Connection::powerOn)

suspend fun Treadmill.setMode(mode: Mode): Reply<Status> =
    requestStatus { connection -> connection.setMode(mode) }

/** Sends [speed], kept within [limits], and keeps it as [TreadmillState.requestedSpeed]. */
suspend fun Treadmill.setSpeed(speed: Speed, limits: Limits): Reply<Unit> {
    updateState { treadmillState -> treadmillState.copy(requestedSpeed = speed) }
    return request { connection -> connection.setSpeed(speed, limits) }
}
