package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Status

/**
 * [status], after [previousStatus], with the right steps. The first status running after a
 * countdown often carries a wrong step count, also from counters 0; the countdown's is right.
 * Every workout decision and every stored snapshot takes the status with it.
 */
internal fun withRightSteps(previousStatus: Status?, status: Status): Status {
    val countdownStatus = previousStatus?.takeIf { previous -> previous.beltState.isCountdown }
    val isFirstRun = status.beltState == BeltState.RUNNING && countdownStatus != null
    return if (isFirstRun) status.copy(numberOfSteps = countdownStatus.numberOfSteps) else status
}
