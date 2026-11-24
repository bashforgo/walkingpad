package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Snapshot

/** Stores [snapshots] in [queries] as the workout [workoutId]'s, in their order. */
fun insertSnapshots(queries: HistoryQueries, workoutId: Long, snapshots: List<Snapshot>) =
    snapshots.forEach { snapshot ->
        queries.insertSnapshot(
            workoutId = workoutId,
            at = snapshot.at,
            beltState = snapshot.beltState,
            speed = snapshot.speed,
            mode = snapshot.mode,
            errorCode = snapshot.errorCode,
            duration = snapshot.duration,
            distance = snapshot.distance,
            numberOfSteps = snapshot.numberOfSteps,
            voltage = null,
            electricCurrent = null,
        ).executeAsOne()
    }
