package dev.bashforgo.walkingpad.app.history

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HistoryRevisionTest {
    @Test
    fun `restores no open workout revision without a stored open workout`() {
        val historyRevision =
            HistoryRevision.Restored(endedWorkoutsGeneration = 0, openWorkoutRevision = null)

        assertEquals(historyRevision, HistoryRevision.Restored.of(storedOpenWorkout = null))
    }

    @Test
    fun `fails a writer that commits before the restore`() {
        assertFailsWith<IllegalStateException> {
            HistoryRevision.NotRestored.afterEndedWorkoutChanged()
        }
    }

    @Test
    fun `fails a transition write before the restore`() {
        val transitionWrite =
            TransitionWrite(hasEndedWorkoutChanged = false, openWorkoutWrite = null)

        assertFailsWith<IllegalStateException> {
            HistoryRevision.NotRestored.after(transitionWrite)
        }
    }
}
