package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import kotlin.math.roundToLong
import kotlin.test.Test
import kotlin.test.assertEquals

class DialTest {
    /** Returns the dial of [segments] at the default hourly ceilings, 4 km/h for distance. */
    private fun dialOf(vararg segments: Segment) =
        Dial.of(SpeedProfile.of(segments.toList()), HourlyCeilings.DEFAULT)

    /** Returns [dial]'s dial arcs, every number rounded to a millionth, past float noise. */
    private fun roundedDialArcsOf(dial: Dial) = dial.arcs.map { dialArc ->
        DialArc(
            rounded(dialArc.startDegrees),
            rounded(dialArc.endDegrees),
            rounded(dialArc.radiusFraction),
        )
    }

    private fun rounded(value: Double) = (value * 1e6).roundToLong() / 1e6

    /** Returns the radius fraction of a 1 min segment at [kmh] against [hourlyCeilings]. */
    private fun radiusFractionAt(
        kmh: Double,
        hourlyCeilings: HourlyCeilings = HourlyCeilings.DEFAULT,
    ): Double {
        val speedProfile = SpeedProfile.of(listOf(runningMinuteSegment(kmh, 0..1)))
        val dial = Dial.of(speedProfile, hourlyCeilings)
        return rounded(dial.arcs.single().radiusFraction)
    }

    @Test
    fun `draws 30 min as a quarter turn from 12 o'clock`() {
        val dial = dialOf(runningMinuteSegment(4.0, 0..30))

        assertEquals(listOf(DialArc(0.0, 90.0, 0.8)), roundedDialArcsOf(dial))
    }

    @Test
    fun `draws 2 h as one full turn`() {
        val dial = dialOf(runningMinuteSegment(4.0, 0..120))

        assertEquals(listOf(DialArc(0.0, 360.0, 0.8)), roundedDialArcsOf(dial))
    }

    @Test
    fun `scales a workout over 2 h down to one full turn`() {
        val dial = dialOf(
            runningMinuteSegment(4.0, 0..120),
            minuteSegment(SegmentKind.PAUSE, speed = null, 120..180),
            runningMinuteSegment(4.0, 180..240),
        )

        assertEquals(
            listOf(DialArc(0.0, 180.0, 0.8), DialArc(270.0, 360.0, 0.8)),
            roundedDialArcsOf(dial),
        )
    }

    @Test
    fun `draws each segment with a speed as a dial arc, in order`() {
        val dial = dialOf(
            runningMinuteSegment(2.0, 0..10),
            runningMinuteSegment(4.0, 10..20),
            minuteSegment(SegmentKind.PAUSE, speed = null, 20..22),
            runningMinuteSegment(2.0, 22..30),
        )

        assertEquals(
            listOf(DialArc(0.0, 30.0, 0.4), DialArc(30.0, 60.0, 0.8), DialArc(66.0, 90.0, 0.4)),
            roundedDialArcsOf(dial),
        )
    }

    @Test
    fun `puts 0 kmh at the center`() {
        assertEquals(0.0, radiusFractionAt(0.0))
    }

    @Test
    fun `puts a speed below the hourly ceiling inside the ceiling circle, in proportion`() {
        assertEquals(0.4, radiusFractionAt(2.0))
    }

    @Test
    fun `puts the hourly ceiling on the ceiling circle`() {
        assertEquals(Dial.CEILING_CIRCLE_RADIUS_FRACTION, radiusFractionAt(4.0))
    }

    @Test
    fun `takes the distance's non-default hourly ceiling as a speed`() {
        assertEquals(0.8, radiusFractionAt(5.0, HourlyCeilings(meters = 5000)))
    }

    @Test
    fun `puts a speed past the hourly ceiling in the overflow band, at half the scale`() {
        assertEquals(0.9, radiusFractionAt(5.0))
    }

    @Test
    fun `puts one and a half hourly ceilings on the dial's edge`() {
        assertEquals(1.0, radiusFractionAt(6.0))
    }

    @Test
    fun `keeps a speed past the overflow band's reach on the dial's edge`() {
        assertEquals(1.0, radiusFractionAt(8.0))
    }
}
