package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class BoutTest {
    private val startedAt = Instant.parse("2026-11-20T10:00:00Z")

    /**
     * A segment of [kind] at [speed] from [startMinute] to [endMinute], covering
     * [metersPerMinute].
     */
    private fun segment(
        kind: SegmentKind,
        speed: Speed?,
        startMinute: Int,
        endMinute: Int,
        metersPerMinute: Int = 60,
    ) = Segment(
        kind,
        speed,
        startedAt + startMinute.minutes,
        startedAt + endMinute.minutes,
        counters(
            seconds = (endMinute - startMinute) * 60,
            meters = (endMinute - startMinute) * metersPerMinute,
            numberOfSteps = (endMinute - startMinute) * 100,
        ),
    )

    private fun span(startMinute: Int, endMinute: Int) =
        startedAt + startMinute.minutes..startedAt + endMinute.minutes

    @Test
    fun `breaks bouts at a pause and at a gap with no speed`() {
        val segments = listOf(
            segment(SegmentKind.RUNNING, Speed(3.0), 0, 10),
            segment(SegmentKind.PAUSE, speed = null, 10, 12, metersPerMinute = 0),
            segment(SegmentKind.RUNNING, Speed(4.0), 12, 20),
            segment(SegmentKind.GAP, speed = null, 20, 25),
            segment(SegmentKind.RUNNING, Speed(5.0), 25, 30),
        )

        val bouts = boutsOf(segments)

        assertEquals(
            listOf(span(0, 10), span(12, 20), span(25, 30)),
            bouts.map { bout -> bout.startedAt..bout.endedAt },
        )
    }

    @Test
    fun `keeps a gap walked through at one speed inside its bout, counters summed`() {
        val segments = listOf(
            segment(SegmentKind.RUNNING, Speed(3.0), 0, 10),
            segment(SegmentKind.GAP, Speed(3.0), 10, 30),
            segment(SegmentKind.RUNNING, Speed(4.0), 30, 40),
        )

        val bout = boutsOf(segments).single()

        assertEquals(
            counters(seconds = 2400, meters = 2400, numberOfSteps = 4000),
            bout.counters,
        )
    }

    @Test
    fun `has no bout in a workout of pauses`() {
        val segments = listOf(segment(SegmentKind.PAUSE, speed = null, 0, 5, metersPerMinute = 0))

        assertEquals(emptyList(), boutsOf(segments))
    }
}
