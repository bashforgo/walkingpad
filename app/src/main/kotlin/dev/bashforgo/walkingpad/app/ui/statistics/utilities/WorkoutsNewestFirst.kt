package dev.bashforgo.walkingpad.app.ui.statistics.utilities

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.bashforgo.walkingpad.app.extensions.throttle
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.history.database.Workout
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow

/**
 * Every workout, newest first, read on [ioDispatcher], then again as they change, at most once a
 * second: the open workout's row changes with each of its snapshots, about every 10 s while
 * nothing changes, and at each change of its status.
 */
fun workoutsNewestFirst(ioDispatcher: CoroutineDispatcher): Flow<List<Workout>> =
    History.queries.workoutsNewestFirst()
        .asFlow()
        .throttle(1.seconds)
        .mapToList(ioDispatcher)
