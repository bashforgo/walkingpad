package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.runtime.Composable
import dev.bashforgo.walkingpad.app.history.CurrentBout
import kotlin.time.Duration

/**
 * Gives [currentBout]'s duration: the workout's duration, ticking by its workout clock while the
 * belt runs ([rememberWorkoutDuration]), less the duration counter where the bout started. So it
 * ticks in step with the workout's duration, and freezes while the workout is paused. A
 * composable, as its ticks live in composition and recompose the caller at each one.
 */
@Composable
fun rememberCurrentBoutDuration(currentBout: CurrentBout): Duration =
    rememberWorkoutDuration(currentBout.workoutDuration, currentBout.workoutClock) -
        currentBout.durationAtStart
