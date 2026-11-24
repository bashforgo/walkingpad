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

    /** A pause from [startMinute] to [endMinute], where no counter rises. */
    private fun pause(startMinute: Int, endMinute: Int) = Segment(
        SegmentKind.PAUSE,
        speed = null,
        startedAt + startMinute.minutes,
        startedAt + endMinute.minutes,
        Counters.ZERO,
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
    fun `starts each bout at the duration counted before it`() {
        val segments = listOf(
            segment(SegmentKind.RUNNING, Speed(3.0), 0, 10),
            pause(10, 12),
            segment(SegmentKind.RUNNING, Speed(4.0), 12, 20),
            segment(SegmentKind.GAP, speed = null, 20, 25),
            segment(SegmentKind.RUNNING, Speed(5.0), 25, 30),
        )

        val bouts = boutsOf(segments)

        assertEquals(listOf(0.minutes, 10.minutes, 23.minutes), bouts.map(Bout::durationAtStart))
    }

    @Test
    fun `starts a bout after a gap with no speed at the duration the gap counted`() {
        val segments = listOf(
            segment(SegmentKind.GAP, speed = null, 0, 5),
            segment(SegmentKind.RUNNING, Speed(3.0), 5, 10),
        )

        assertEquals(5.minutes, boutsOf(segments).single().durationAtStart)
    }

    @Test
    fun `has no bout in a workout of pauses`() {
        val segments = listOf(segment(SegmentKind.PAUSE, speed = null, 0, 5, metersPerMinute = 0))

        assertEquals(emptyList(), boutsOf(segments))
    }
}
