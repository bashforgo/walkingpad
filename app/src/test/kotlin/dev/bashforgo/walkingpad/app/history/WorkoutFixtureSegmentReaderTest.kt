package dev.bashforgo.walkingpad.app.history

import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * The stored segments of every workout from the phone's history, read back across workouts: a run
 * each, named after it.
 */
@RunWith(Parameterized::class)
class WorkoutFixtureSegmentReaderTest(private val workoutFixture: WorkoutFixture) {
    private val queries = inMemoryQueries()
    private val workoutId = insertEndedWorkout(queries, workoutFixture)

    @Test
    fun `reads back the segments the fold made`() {
        writeSegments(queries, workoutId)

        val segments = readStoredSegments(queries)[workoutId].orEmpty()

        assertEquals(workoutFixture.segments, segments)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun workoutFixtures() = WorkoutFixtureSegmentTest.workoutFixtures()
    }
}
