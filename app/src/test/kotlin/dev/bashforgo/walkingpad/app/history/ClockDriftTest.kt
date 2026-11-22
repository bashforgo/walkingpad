@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.ClockPair
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.idleRecordIdFrame
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ClockDriftTest {
    /** Captured: the recordId with no workout on the counters, 2026-11-02 23:59:06. */
    private val idleRecordId = checkNotNull(propertyValuesOf(idleRecordIdFrame)[Property.RECORD_ID])

    /**
     * Seen on the treadmill, 10 days after a power cycle: one workout started 17:07:28 by the
     * phone with recordId 18:35:26, the next 19:56:58 with 21:25:58.
     */
    private val clockDrift = ClockDrift(
        idleRecordId,
        ClockPair(
            startedAt = Instant.parse("2026-11-12T17:07:28Z"),
            recordId = Instant.parse("2026-11-12T18:35:26Z"),
        ),
    )
    private val secondWorkoutStart = Instant.parse("2026-11-12T19:56:58Z")
    private val secondWorkoutRecordId = Instant.parse("2026-11-12T21:25:58Z")

    @Test
    fun `takes the drift at the rate of a clock pair out`() {
        val error = clockDrift.withoutDrift(secondWorkoutRecordId) - secondWorkoutStart

        assertTrue(error.absoluteValue < 15.seconds, "Off by $error")
    }

    @Test
    fun `keeps a treadmill time when the clock pair is before the idle recordId`() {
        val clockPair = ClockPair(startedAt = idleRecordId - 2.hours, recordId = idleRecordId)

        val withoutDrift = ClockDrift(idleRecordId, clockPair).withoutDrift(secondWorkoutRecordId)

        assertEquals(secondWorkoutRecordId, withoutDrift)
    }
}
