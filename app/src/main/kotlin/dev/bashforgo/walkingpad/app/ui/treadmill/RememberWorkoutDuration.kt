package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.bashforgo.walkingpad.app.treadmill.WorkoutClock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Gives the workout [duration] as the treadmill sent it, or ticking by [workoutClock] while it
 * runs. A composable, as its ticks live in composition and recompose the caller at each one.
 */
@Composable
fun rememberWorkoutDuration(duration: Duration, workoutClock: WorkoutClock?): Duration =
    if (workoutClock == null) {
        duration
    } else {
        remember(workoutClock) { ticks(workoutClock) }
            .collectAsStateWithLifecycle(workoutClock.durationAt(Clock.System.now()))
            .value
    }

/** [workoutClock]'s duration now, immediately and then at every tick. */
private fun ticks(workoutClock: WorkoutClock): Flow<Duration> = flow {
    while (true) {
        val now = Clock.System.now()
        emit(workoutClock.durationAt(now))
        delay(workoutClock.untilNextTick(now))
    }
}
