package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class SpeedProfileTest {
    /** Returns the whole minutes after the workout's start that [placedSegment] starts and ends. */
    private fun minutesOf(placedSegment: PlacedSegment) =
        placedSegment.startedAfter.inWholeMinutes..placedSegment.endedAfter.inWholeMinutes

    private fun segmentMinutesOf(speedProfile: SpeedProfile) =
        speedProfile.placedSegments.map(::minutesOf)

    private fun boutMinutesOf(speedProfile: SpeedProfile) =
        speedProfile.boutSegments.map { placedSegments -> placedSegments.map(::minutesOf) }

    @Test
    fun `places each segment by the span from the workout's start`() {
        val speedProfile = SpeedProfile.of(
            listOf(
                runningMinuteSegment(4.0, 0..10),
                minuteSegment(SegmentKind.PAUSE, speed = null, 10..12),
                runningMinuteSegment(4.0, 12..30),
            ),
        )

        assertEquals(listOf(0L..10L, 10L..12L, 12L..30L), segmentMinutesOf(speedProfile))
    }

    @Test
    fun `has the span of all its segments, pauses included`() {
        val speedProfile = SpeedProfile.of(
            listOf(
                runningMinuteSegment(4.0, 0..10),
                minuteSegment(SegmentKind.PAUSE, speed = null, 10..12),
                runningMinuteSegment(4.0, 12..30),
            ),
        )

        assertEquals(30.minutes, speedProfile.span)
    }

    @Test
    fun `gives a segment across a jump back of the clock no span`() {
        val speedProfile = SpeedProfile.of(
            listOf(
                runningMinuteSegment(4.0, 0..10),
                runningMinuteSegment(4.0, 10 downTo 5),
                runningMinuteSegment(4.0, 5..15),
            ),
        )

        assertEquals(listOf(0L..10L, 10L..10L, 10L..20L), segmentMinutesOf(speedProfile))
    }

    @Test
    fun `breaks bouts at a pause and at a gap with no speed`() {
        val speedProfile = SpeedProfile.of(
            listOf(
                runningMinuteSegment(2.0, 0..10),
                minuteSegment(SegmentKind.PAUSE, speed = null, 10..12),
                runningMinuteSegment(4.0, 12..20),
                minuteSegment(SegmentKind.GAP, speed = null, 20..25),
                runningMinuteSegment(2.0, 25..30),
            ),
        )

        assertEquals(
            listOf(listOf(0L..10L), listOf(12L..20L), listOf(25L..30L)),
            boutMinutesOf(speedProfile),
        )
    }

    @Test
    fun `keeps a change of speed and a gap walked through in one bout`() {
        val speedProfile = SpeedProfile.of(
            listOf(
                runningMinuteSegment(2.0, 0..10),
                runningMinuteSegment(4.0, 10..20),
                minuteSegment(SegmentKind.GAP, Speed(4.0), 20..30),
            ),
        )

        assertEquals(listOf(listOf(0L..10L, 10L..20L, 20L..30L)), boutMinutesOf(speedProfile))
    }

    @Test
    fun `has no span without segments`() {
        assertEquals(Duration.ZERO, SpeedProfile.of(emptyList()).span)
    }

    @Test
    fun `has no bouts without segments`() {
        assertEquals(emptyList(), SpeedProfile.of(emptyList()).boutSegments)
    }

    @Test
    fun `has no bouts with only a pause`() {
        val speedProfile = SpeedProfile.of(
            listOf(minuteSegment(SegmentKind.PAUSE, speed = null, 0..10)),
        )

        assertEquals(emptyList(), speedProfile.boutSegments)
    }
}
