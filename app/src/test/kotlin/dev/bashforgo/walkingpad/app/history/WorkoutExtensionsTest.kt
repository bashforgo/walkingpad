package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class WorkoutExtensionsTest {
    private val row = workoutFixture24.workout

    @Test
    fun `stores in a row every field of a workout that the row gives back`() {
        val workout = Workout.fromRow(row)
        val laterWorkout = workout.copy(
            startedAt = workout.startedAt - 1.seconds,
            recordId = workout.lastCountedAt + 60.seconds,
            duration = workout.duration + 1.seconds,
            distance = Distance(workout.distance.meters + 1u),
            numberOfSteps = workout.numberOfSteps + 1u,
            calories = Energy(1.0),
            lastCountedAt = workout.lastCountedAt + 1.seconds,
        )

        val laterRow = row.withWorkout(laterWorkout)

        assertEquals(laterWorkout, Workout.fromRow(laterRow))
        assertEquals(row.clientRecordId, laterRow.clientRecordId)
    }
}
