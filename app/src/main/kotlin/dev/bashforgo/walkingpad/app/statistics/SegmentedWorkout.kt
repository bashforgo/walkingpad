package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.boutsOf
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.segmentsOf
import dev.bashforgo.walkingpad.app.history.spanOf
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import kotlin.time.Duration

/**
 * [workout] with its [segments], null without snapshots, as a record workout has none: its totals,
 * its paused duration from its segments, and its bouts ([boutsOf]).
 */
data class SegmentedWorkout(val workout: Workout, val segments: List<Segment>?) : Totals {
    override val numberOfWorkouts: Int get() = 1
    override val distance: Distance get() = workout.distance
    override val duration: Duration get() = workout.duration
    override val numberOfSteps: UInt get() = workout.numberOfSteps
    override val calories: Energy get() = workout.calories ?: Energy(0.0)

    /**
     * Its pause segments' spans, by the phone's clock. A gap isn't a pause, with a speed or
     * without, though one without may hold some.
     */
    override val pausedDuration: Duration?
        get() = segments?.let { knownSegments ->
            spanOf(knownSegments.filter { segment -> segment.kind == SegmentKind.PAUSE })
        }

    /** Its bouts, in order ([boutsOf]); null without segments. */
    val bouts: List<Bout>? get() = segments?.let(::boutsOf)

    /**
     * Its best bout by [measure]: the one with the most of it; on a tie, the earliest; null
     * without segments or a bout.
     */
    fun bestBoutBy(measure: Measure): Bout? =
        bouts?.maxByOrNull { bout -> measure.of(bout.counters) }

    /** Returns its dial against [hourlyCeilings]; null without segments. */
    fun dialAt(hourlyCeilings: HourlyCeilings): Dial? =
        segments?.let { knownSegments -> Dial.of(SpeedProfile.of(knownSegments), hourlyCeilings) }

    /**
     * Returns its speed trace against [hourlyCeilings], [bestBout], its own ([bestBoutBy]), drawn
     * thicker; null without segments or a segment with a speed.
     */
    fun speedTraceAt(hourlyCeilings: HourlyCeilings, bestBout: Bout?): SpeedTrace? =
        segments?.let { knownSegments ->
            SpeedTrace.of(SpeedProfile.of(knownSegments), bestBout, hourlyCeilings)
        }

    companion object {
        /** [workout] with its segments folded from [snapshots], its own; none without any. */
        fun of(workout: Workout, snapshots: List<Snapshot>): SegmentedWorkout = SegmentedWorkout(
            workout,
            segmentsOf(workout, snapshots).ifEmpty { null },
        )
    }
}
