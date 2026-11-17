package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Status

/**
 * The current of [statuses] without the wrong steps quirk: the first status running after a
 * countdown often carries wrong steps, also from counters 0, so it takes the countdown's. Every
 * workout decision and every stored snapshot takes the status through it.
 */
internal fun ignoreWrongStepsQuirk(statuses: Consecutive<Status>): Status {
    val status = statuses.current
    val countdownStatus = statuses.previous?.takeIf { previous -> previous.beltState.isCountdown }
    val isFirstRun = status.beltState == BeltState.RUNNING && countdownStatus != null
    return if (isFirstRun) status.copy(numberOfSteps = countdownStatus.numberOfSteps) else status
}
