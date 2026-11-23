package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.database.Workout

/**
 * A period's best [bout], one of [workout]'s, by [measure], the best workout's, so the two bests
 * agree; and whether it's the best of all: none has more of [measure].
 */
data class BestBout(
    val bout: Bout,
    val workout: Workout,
    val measure: Measure,
    val isBestOfAll: Boolean,
) {
    companion object {
        /**
         * The best bout of [segmentedWorkoutsInPeriod] by [measure]: the one with the most of it;
         * on a tie, the earliest, as within a workout ([SegmentedWorkout.bestBoutBy]). Against
         * every bout of [segmentedWorkouts]; null without a bout in the period.
         */
        fun of(
            segmentedWorkoutsInPeriod: SegmentedWorkouts,
            segmentedWorkouts: SegmentedWorkouts,
            measure: Measure,
        ): BestBout? {
            val mostOfAll = segmentedWorkouts.workouts
                .flatMap(segmentedWorkouts::boutsOf)
                .maxOfOrNull { bout -> measure.of(bout.counters) }
                ?: return null
            val candidates = segmentedWorkoutsInPeriod.workouts.flatMap { workout ->
                segmentedWorkoutsInPeriod.boutsOf(workout).map { bout ->
                    BestBout(bout, workout, measure, measure.of(bout.counters) >= mostOfAll)
                }
            }
            val order = compareByDescending<BestBout> { bestBout ->
                measure.of(bestBout.bout.counters)
            }.thenBy { bestBout -> bestBout.bout.startedAt }
            return candidates.minWithOrNull(order)
        }
    }
}
