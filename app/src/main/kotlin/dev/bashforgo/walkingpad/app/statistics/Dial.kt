package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * The data of a workout's dial chart, its [SpeedProfile] in degrees and fractions of the dial's
 * radius, so it draws at any size: its dial [arcs], in order, one per segment with a speed. A pause
 * or a gap with no speed leaves a blank between two of them.
 */
@ConsistentCopyVisibility
data class Dial private constructor(val arcs: List<DialArc>) {
    companion object {
        /** The ceiling circle's radius, as a fraction of the dial's. */
        const val CEILING_CIRCLE_RADIUS_FRACTION = 0.8

        /** The span of a full turn: the 2 h a workout runs before the cooldown. */
        private val FULL_TURN_SPAN = 2.hours

        /**
         * Returns the dial of [speedProfile] against the distance's hourly ceiling in
         * [hourlyCeilings], taken as a speed (4 km is 4 km/h). A full turn is 2 h; a speed profile
         * with a longer span is scaled down to one full turn.
         */
        fun of(speedProfile: SpeedProfile, hourlyCeilings: HourlyCeilings): Dial {
            val hourlyCeiling =
                Speed.fromMetersPerHour(Measure.Distance.hourlyCeilingOf(hourlyCeilings))
            val fullTurnSpan = maxOf(speedProfile.span, FULL_TURN_SPAN)
            return Dial(
                speedProfile.placedSegments.mapNotNull { placedSegment ->
                    placedSegment.segment.speed?.let { speed ->
                        DialArc(
                            degreesOf(placedSegment.startedAfter, fullTurnSpan),
                            degreesOf(placedSegment.endedAfter, fullTurnSpan),
                            radiusFractionOf(speed, hourlyCeiling),
                        )
                    }
                },
            )
        }

        private const val DEGREES_PER_TURN = 360.0

        /** Returns the angle from 12 o'clock after [span], [fullTurnSpan] being a full turn. */
        private fun degreesOf(span: Duration, fullTurnSpan: Duration): Double =
            span / fullTurnSpan * DEGREES_PER_TURN

        /** The speed at the overflow band's outer edge, in hourly ceilings: faster stays there. */
        private const val OVERFLOW_BAND_REACH_IN_HOURLY_CEILINGS = 1.5

        /**
         * Returns where [speed] sits, as a fraction of the dial's radius: up to [hourlyCeiling], in
         * proportion out to the ceiling circle; past it, across the overflow band at a smaller
         * scale, out to the dial's edge at [OVERFLOW_BAND_REACH_IN_HOURLY_CEILINGS].
         */
        private fun radiusFractionOf(speed: Speed, hourlyCeiling: Speed): Double {
            val speedInHourlyCeilings = speed.kmh / hourlyCeiling.kmh
            val fractionOfOverflowBand =
                (speedInHourlyCeilings.coerceIn(1.0, OVERFLOW_BAND_REACH_IN_HOURLY_CEILINGS) - 1) /
                    (OVERFLOW_BAND_REACH_IN_HOURLY_CEILINGS - 1)
            return speedInHourlyCeilings.coerceAtMost(1.0) * CEILING_CIRCLE_RADIUS_FRACTION +
                fractionOfOverflowBand * (1 - CEILING_CIRCLE_RADIUS_FRACTION)
        }
    }
}

/**
 * A segment with a speed, drawn on a [Dial]: from [startDegrees] to [endDegrees], clockwise from
 * 12 o'clock, at [radiusFraction] of the dial's radius.
 */
data class DialArc(val startDegrees: Double, val endDegrees: Double, val radiusFraction: Double)
