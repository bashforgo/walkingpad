package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.units.Speed
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class SpeedTraceTest {
    private fun speedTraceOf(segments: List<Segment>, bestBout: Bout? = null) =
        SpeedTrace.of(SpeedProfile.of(segments), bestBout, HourlyCeilings.DEFAULT)

    private fun checkedSpeedTraceOf(segments: List<Segment>, bestBout: Bout? = null) =
        checkNotNull(speedTraceOf(segments, bestBout))

    /** Each trace line's trace points: the whole minutes after the start and the speed in km/h. */
    private fun tracePointsOf(speedTrace: SpeedTrace) = speedTrace.traceLines.map { traceLine ->
        traceLine.tracePoints.map { tracePoint ->
            tracePoint.after.inWholeMinutes to tracePoint.speed.kmh
        }
    }

    /** Returns the whole minutes after the start that [placedSegment] starts and ends at. */
    private fun minuteRangeOf(placedSegment: PlacedSegment) =
        placedSegment.startedAfter.inWholeMinutes..placedSegment.endedAfter.inWholeMinutes

    /** A span of [minutes], from a running segment at 4.0 km/h. */
    private fun speedTraceSpanning(minutes: Int) =
        checkedSpeedTraceOf(listOf(runningMinuteSegment(4.0, 0..minutes)))

    @Test
    fun `draws a bout as one trace line, a trace point at each segment's start and its end`() {
        val speedTrace = checkedSpeedTraceOf(
            listOf(runningMinuteSegment(2.0, 0..2), runningMinuteSegment(4.0, 2..30)),
        )

        assertEquals(listOf(listOf(0L to 2.0, 2L to 4.0, 30L to 4.0)), tracePointsOf(speedTrace))
    }

    @Test
    fun `breaks its trace lines at a pause and at a gap with no speed`() {
        val speedTrace = checkedSpeedTraceOf(
            listOf(
                runningMinuteSegment(2.0, 0..10),
                minuteSegment(SegmentKind.PAUSE, speed = null, 10..12),
                runningMinuteSegment(4.0, 12..20),
                minuteSegment(SegmentKind.GAP, speed = null, 20..25),
                runningMinuteSegment(3.0, 25..30),
            ),
        )

        assertEquals(
            listOf(
                listOf(0L to 2.0, 10L to 2.0),
                listOf(12L to 4.0, 20L to 4.0),
                listOf(25L to 3.0, 30L to 3.0),
            ),
            tracePointsOf(speedTrace),
        )
    }

    @Test
    fun `draws a gap walked through in its bout's trace line`() {
        val speedTrace = checkedSpeedTraceOf(
            listOf(
                runningMinuteSegment(4.0, 0..10),
                minuteSegment(SegmentKind.GAP, Speed(4.0), 10..14),
                runningMinuteSegment(4.8, 14..20),
            ),
        )

        assertEquals(
            listOf(listOf(0L to 4.0, 10L to 4.0, 14L to 4.8, 20L to 4.8)),
            tracePointsOf(speedTrace),
        )
    }

    @Test
    fun `gives way to the segment after one across a jump back of the clock`() {
        val speedTrace = checkedSpeedTraceOf(
            listOf(
                runningMinuteSegment(4.0, 0..10),
                runningMinuteSegment(3.0, 10 downTo 5),
                runningMinuteSegment(4.5, 5..15),
            ),
        )

        assertEquals(listOf(listOf(0L to 4.0, 10L to 4.5, 20L to 4.5)), tracePointsOf(speedTrace))
    }

    @Test
    fun `drops a segment across a jump back of the clock at the end of a trace line`() {
        val speedTrace = checkedSpeedTraceOf(
            listOf(runningMinuteSegment(4.0, 0..10), runningMinuteSegment(3.0, 10 downTo 5)),
        )

        assertEquals(listOf(listOf(0L to 4.0, 10L to 4.0)), tracePointsOf(speedTrace))
    }

    @Test
    fun `draws no trace line for a bout with no span`() {
        val speedTrace = checkedSpeedTraceOf(
            listOf(
                runningMinuteSegment(4.0, 0..10),
                minuteSegment(SegmentKind.PAUSE, speed = null, 10..12),
                runningMinuteSegment(3.0, 12 downTo 8),
            ),
        )

        assertEquals(listOf(listOf(0L to 4.0, 10L to 4.0)), tracePointsOf(speedTrace))
    }

    @Test
    fun `marks the trace line of the bout starting where the best bout does`() {
        val bestBoutSegment = runningMinuteSegment(4.0, 12..20)
        val speedTrace = checkedSpeedTraceOf(
            listOf(
                runningMinuteSegment(2.0, 0..10),
                minuteSegment(SegmentKind.PAUSE, speed = null, 10..12),
                bestBoutSegment,
            ),
            Bout(
                bestBoutSegment.startedAt,
                bestBoutSegment.endedAt,
                Counters.ZERO,
                durationAtStart = Duration.ZERO,
            ),
        )

        assertEquals(listOf(false, true), speedTrace.traceLines.map(TraceLine::isBestBout))
    }

    @Test
    fun `shades each pause with a span`() {
        val speedTrace = checkedSpeedTraceOf(
            listOf(
                runningMinuteSegment(4.0, 0..10),
                minuteSegment(SegmentKind.PAUSE, speed = null, 10..12),
                runningMinuteSegment(4.0, 12..20),
                minuteSegment(SegmentKind.PAUSE, speed = null, 20 downTo 18),
                runningMinuteSegment(4.0, 18..25),
            ),
        )

        assertEquals(
            listOf(10L..12L),
            speedTrace.pauses.map(::minuteRangeOf),
        )
    }

    @Test
    fun `hatches each gap with a span, with a speed or without`() {
        val speedTrace = checkedSpeedTraceOf(
            listOf(
                runningMinuteSegment(4.0, 0..10),
                minuteSegment(SegmentKind.GAP, speed = null, 10..12),
                runningMinuteSegment(4.0, 12..20),
                minuteSegment(SegmentKind.GAP, Speed(4.0), 20..25),
                runningMinuteSegment(4.0, 25..30),
                minuteSegment(SegmentKind.GAP, speed = null, 30 downTo 28),
                runningMinuteSegment(4.0, 28..35),
            ),
        )

        assertEquals(listOf(10L..12L, 20L..25L), speedTrace.gaps.map(::minuteRangeOf))
    }

    @Test
    fun `is null without a segment with a speed`() {
        assertNull(speedTraceOf(listOf(minuteSegment(SegmentKind.PAUSE, speed = null, 0..5))))
    }

    @Test
    fun `tops out at the speed reach, past the hourly ceiling`() {
        assertEquals(Speed(6.0), speedTraceSpanning(30).speedAxisTop)
    }

    @Test
    fun `tops out at the fastest speed where that's past the speed reach`() {
        val speedTrace = checkedSpeedTraceOf(
            listOf(runningMinuteSegment(4.0, 0..10), runningMinuteSegment(7.0, 10..20)),
        )

        assertEquals(Speed(7.0), speedTrace.speedAxisTop)
    }

    @Test
    fun `labels at the shortest time label interval fitting the span at most 4 times`() {
        assertEquals(
            listOf(5.minutes, 15.minutes, 30.minutes),
            listOf(20, 60, 120).map { minutes ->
                speedTraceSpanning(minutes).timeLabelInterval
            },
        )
    }

    @Test
    fun `labels its time axes at least every 30 min past a span of 2 h`() {
        assertEquals(
            listOf(30.minutes, 30.minutes),
            listOf(130, 180).map { minutes ->
                speedTraceSpanning(minutes).timeLabelInterval
            },
        )
    }

    @Test
    fun `labels the first time of day on a whole time label interval after the start`() {
        val firstLabelAfter = speedTraceSpanning(120)
            .firstTimeOfDayLabelAfter(LocalDateTime.parse("2026-11-20T09:23:40"))

        assertEquals(6.minutes + 20.seconds, firstLabelAfter)
    }

    @Test
    fun `labels the start when it's on a whole time label interval`() {
        val firstLabelAfter = speedTraceSpanning(120)
            .firstTimeOfDayLabelAfter(LocalDateTime.parse("2026-11-20T09:30:00"))

        assertEquals(Duration.ZERO, firstLabelAfter)
    }
}
