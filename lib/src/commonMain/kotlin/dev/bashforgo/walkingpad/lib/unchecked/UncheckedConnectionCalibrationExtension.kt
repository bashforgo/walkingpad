package dev.bashforgo.walkingpad.lib.unchecked

import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.enqueue
import dev.bashforgo.walkingpad.lib.frames.calibrationStartRequest
import dev.bashforgo.walkingpad.lib.frames.calibrationStopRequest
import dev.bashforgo.walkingpad.lib.model.Mode

/**
 * Starts the belt calibration, also from standby: after a countdown, the treadmill runs the belt
 * in [Mode.CALIBRATION] until [stopCalibration]. The remote's speed keys still work. The workout
 * counters stay 0. Unchecked: doesn't check the child lock. [Reply.Received]
 * once written.
 */
public suspend fun UncheckedConnection.startCalibration(): Reply<Unit> =
    connection.enqueue(calibrationStartRequest)

/**
 * Ends the belt calibration: the belt slows down and stops, and the treadmill is ready in
 * [Mode.MANUAL]. Sends it in any state; outside calibration the treadmill ignores it, also while
 * the belt runs. [Reply.Received] once written.
 */
public suspend fun UncheckedConnection.stopCalibration(): Reply<Unit> =
    connection.enqueue(calibrationStopRequest)
