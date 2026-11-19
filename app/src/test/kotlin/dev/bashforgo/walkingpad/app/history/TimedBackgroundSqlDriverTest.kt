package dev.bashforgo.walkingpad.app.history

import io.github.oshai.kotlinlogging.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.nanoseconds

/**
 * The driver's refusals on the main thread and its log level. Every other history test runs
 * through it off the main thread ([inMemoryQueries]).
 */
class TimedBackgroundSqlDriverTest {
    private val mainThreadQueries = inMemoryQueries(isOnMainThread = true)

    @Test
    fun `refuses a query on the main thread`() {
        assertFailsWith<IllegalStateException> {
            mainThreadQueries.openWorkout().executeAsOneOrNull()
        }
    }

    @Test
    fun `refuses a statement that returns no rows on the main thread`() {
        assertFailsWith<IllegalStateException> { mainThreadQueries.endWorkout(1) }
    }

    @Test
    fun `refuses a transaction on the main thread`() {
        assertFailsWith<IllegalStateException> { mainThreadQueries.transaction {} }
    }

    @Test
    fun `logs at trace up to the slow threshold`() {
        assertEquals(Level.TRACE, logLevelOf(SLOW_THRESHOLD))
    }

    @Test
    fun `logs a warning past the slow threshold`() {
        assertEquals(Level.WARN, logLevelOf(SLOW_THRESHOLD + 1.nanoseconds))
    }
}
