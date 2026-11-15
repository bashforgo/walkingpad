package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.treadmill.extensions.hasWorkout
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Status
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter

/**
 * The statuses where what decides a device info request changes: the belt state, or whether a
 * workout is on the counters. The first one, then each change.
 */
internal fun deviceInfoDecidingStatuses(statuses: Flow<Status>): Flow<Status> =
    statuses.distinctUntilChanged { previous, status ->
        previous.beltState == status.beltState && previous.hasWorkout == status.hasWorkout
    }

/** The first status of each run of the belt, the very first one too if the belt runs already. */
internal fun beltStarts(statuses: Flow<Status>): Flow<Status> = statuses
    .distinctUntilChangedBy { status -> status.beltState == BeltState.RUNNING }
    .filter { status -> status.beltState == BeltState.RUNNING }
