package dev.bashforgo.walkingpad.app.history

/**
 * What the history publishes after each commit its readers read, so they know what to read again:
 * [NotRestored] until the restore has read the history, then [Restored]. Its writers, which start
 * after the restore, take it to the next revision with [afterEndedWorkoutChanged] and [after].
 * Health Connect marking a workout written doesn't change it.
 */
sealed interface HistoryRevision {
    /** Returns the revision after a commit that changed an ended workout. */
    fun afterEndedWorkoutChanged(): HistoryRevision

    /** Returns the revision after [transitionWrite] committed. */
    fun after(transitionWrite: TransitionWrite): HistoryRevision

    /** Before the restore, when no writer may commit: each fails, as a writer's bug. */
    data object NotRestored : HistoryRevision {
        override fun afterEndedWorkoutChanged(): HistoryRevision = failBeforeRestore()

        override fun after(transitionWrite: TransitionWrite): HistoryRevision = failBeforeRestore()

        private fun failBeforeRestore(): Nothing =
            error("A writer of the history committed before the restore")
    }

    /**
     * The revision since the restore. The [endedWorkoutsGeneration] is an opaque counter, 0 at the
     * process's start and one more per commit that changed an ended workout (an end, a split, a
     * synced record stored or extending a workout, segments stored). The [openWorkoutRevision]
     * changes at each change of the open workout, and is none without one. Both are only compared
     * for equality, and never stored.
     */
    data class Restored(
        val endedWorkoutsGeneration: Long,
        val openWorkoutRevision: OpenWorkoutRevision?,
    ) : HistoryRevision {
        override fun afterEndedWorkoutChanged(): Restored =
            copy(endedWorkoutsGeneration = endedWorkoutsGeneration + 1)

        /**
         * Returns this revision after [transitionWrite] committed: the next ended workouts'
         * generation if it changed an ended workout; for the open workout after it, a first
         * revision if it's another than [openWorkoutRevision]'s, else the next one if it changed.
         */
        override fun after(transitionWrite: TransitionWrite): Restored {
            val afterEndedWorkouts =
                if (transitionWrite.hasEndedWorkoutChanged) afterEndedWorkoutChanged() else this
            val nextOpenWorkoutRevision =
                transitionWrite.openWorkoutWrite?.let(::openWorkoutRevisionAfter)
            return afterEndedWorkouts.copy(openWorkoutRevision = nextOpenWorkoutRevision)
        }

        /**
         * Returns the open workout's revision after [openWorkoutWrite]: a first one for another
         * workout than [openWorkoutRevision]'s, else the next one if it changed.
         */
        private fun openWorkoutRevisionAfter(
            openWorkoutWrite: OpenWorkoutWrite,
        ): OpenWorkoutRevision {
            val workoutId = openWorkoutWrite.storedOpenWorkout.workoutId
            val sameWorkoutRevision = openWorkoutRevision?.takeIf { revision ->
                revision.workoutId == workoutId
            }
            return when {
                sameWorkoutRevision == null -> OpenWorkoutRevision(workoutId)
                openWorkoutWrite.hasChanged -> sameWorkoutRevision.next()
                else -> sameWorkoutRevision
            }
        }

        companion object {
            /** Returns the revision at the restore, with [storedOpenWorkout] open, if any. */
            fun of(storedOpenWorkout: StoredOpenWorkout?): Restored = Restored(
                endedWorkoutsGeneration = 0,
                storedOpenWorkout?.workoutId?.let(::OpenWorkoutRevision),
            )
        }
    }
}

/**
 * The open workout's revision: its row's [workoutId], and a [generation] the history writer
 * raises at each snapshot of it. A start or a split opens another workout's revision, at 0.
 */
data class OpenWorkoutRevision(val workoutId: Long, val generation: Long = 0) {
    /** Returns the revision after a change of the open workout. */
    fun next(): OpenWorkoutRevision = copy(generation = generation + 1)
}
