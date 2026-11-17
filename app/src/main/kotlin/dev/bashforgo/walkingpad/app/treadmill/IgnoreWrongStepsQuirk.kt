package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Status

/**
 * [status], after [previousStatus], without the wrong steps quirk: the first status running after
 * a countdown often carries wrong steps, also from counters 0, so it takes the countdown's. Every
 * workout decision and every stored snapshot takes the status through it.
 */
internal fun ignoreWrongStepsQuirk(previousStatus: Status?, status: Status): Status {
    val countdownStatus = previousStatus?.takeIf { previous -> previous.beltState.isCountdown }
    val isFirstRun = status.beltState == BeltState.RUNNING && countdownStatus != null
    return if (isFirstRun) status.copy(numberOfSteps = countdownStatus.numberOfSteps) else status
}
