package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.lib.model.BeltState
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.measureTimedValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.scan

private val logger = KotlinLogging.logger {}

/** The [storedOpenWorkout] with its [segments], from the segment fold ([segmentsOf]). */
@ConsistentCopyVisibility
data class SegmentedOpenWorkout private constructor(
    val storedOpenWorkout: StoredOpenWorkout,
    val segments: List<Segment>,
) {
    /**
     * Its current bout: its last bout ([boutsOf]), the one under way, or while paused, the one that
     * just ended. It starts at the workout's duration with no bout yet, as in an adopted workout,
     * which starts with a gap with no speed. It does too after a gap with no speed at the end, as
     * after a link drop, which ended the last bout. And it does once the workout has continued
     * ([hasContinued]), until the duration counter rises and the fold has the new bout.
     */
    val currentBout: CurrentBout
        get() {
            val workout = storedOpenWorkout.workout

            /** The last bout, unless a gap with no speed follows it. */
            val lastBout = boutsOf(segments).lastOrNull()?.takeIf { segments.last().hasSpeed }
            val durationAtStart = if (lastBout == null || hasContinued) {
                workout.duration
            } else {
                lastBout.durationAtStart
            }
            return CurrentBout(durationAtStart, workout.duration, storedOpenWorkout.workoutClock)
        }

    /**
     * Whether the workout has continued after a pause while the duration counter is still at the
     * workout's totals: the snapshots at the totals, which the fold cuts, hold a belt that isn't
     * running, and the last of them shows it running. A change of belt state stores a snapshot
     * immediately, so the stop, the countdown and the belt running again are all there.
     */
    private val hasContinued: Boolean
        get() {
            val workout = storedOpenWorkout.workout
            val snapshotsAtTotals = storedOpenWorkout.snapshots.dropWhile { snapshot ->
                snapshot.duration < workout.duration
            }
            val wasPaused = snapshotsAtTotals.any { snapshot ->
                snapshot.beltState != BeltState.RUNNING
            }
            val isRunning = snapshotsAtTotals.lastOrNull()?.beltState == BeltState.RUNNING
            return wasPaused && isRunning
        }

    companion object {
        /**
         * Returns [storedOpenWorkout] with its segments: [lastSegmentedOpenWorkout]'s while it has
         * the same workout and snapshots, as when only the workout clock changed, else folded
         * again. So a running workout folds about once a second, as its duration rises, and a
         * paused one not at all.
         */
        fun of(
            storedOpenWorkout: StoredOpenWorkout,
            lastSegmentedOpenWorkout: SegmentedOpenWorkout?,
        ): SegmentedOpenWorkout {
            val lastStoredOpenWorkout = lastSegmentedOpenWorkout?.storedOpenWorkout
            val isSameWorkout = lastStoredOpenWorkout?.workout == storedOpenWorkout.workout
            val isSameSnapshots = lastStoredOpenWorkout?.snapshots == storedOpenWorkout.snapshots
            val segments = lastSegmentedOpenWorkout
                ?.takeIf { isSameWorkout && isSameSnapshots }
                ?.segments
                ?: timedSegmentsOf(storedOpenWorkout)
            return SegmentedOpenWorkout(storedOpenWorkout, segments)
        }
    }
}

/** Folds [storedOpenWorkout]'s segments ([segmentsOf]), with the fold's time in the debug log. */
private fun timedSegmentsOf(storedOpenWorkout: StoredOpenWorkout): List<Segment> {
    val (segments, elapsed) = measureTimedValue {
        segmentsOf(storedOpenWorkout.workout, storedOpenWorkout.snapshots)
    }
    logger.debug {
        "Folded the open workout's ${storedOpenWorkout.snapshots.size} snapshots in $elapsed"
    }
    return segments
}

/**
 * Folds each of [storedOpenWorkouts] with its segments on [defaultDispatcher]
 * ([SegmentedOpenWorkout.of]); null with no open workout. From a `StateFlow`, one that comes while
 * the last is still folding is skipped, as a `StateFlow` keeps only its newest value. The scan's
 * start is dropped, so a collector coming back never sees a null for an open workout.
 */
fun segmentedOpenWorkoutsOf(
    storedOpenWorkouts: Flow<StoredOpenWorkout?>,
    defaultDispatcher: CoroutineDispatcher,
): Flow<SegmentedOpenWorkout?> = storedOpenWorkouts
    .scan<StoredOpenWorkout?, SegmentedOpenWorkout?>(null) { lastSegmentedOpenWorkout, current ->
        current?.let { storedOpenWorkout ->
            SegmentedOpenWorkout.of(storedOpenWorkout, lastSegmentedOpenWorkout)
        }
    }
    .drop(1)
    .flowOn(defaultDispatcher)
