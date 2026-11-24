package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.units.Speed
import java.time.LocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds

/**
 * The data of a workout's speed trace, the workout screen's chart of speed over its span, from its
 * [SpeedProfile]: its [traceLines], one per bout with a span, each a step function drawn in one
 * stroke, its [pauses], shaded, and its [gaps], hatched, those two only with a span, over its
 * [span]. A pause or a gap with no speed leaves a break between two trace lines, as a bout ends
 * there; a gap walked through at one speed has its trace line drawn across the gap hatching. The
 * speed axis runs from 0 to [speedAxisTop], with the ceiling line at [hourlyCeiling], the
 * distance's hourly ceiling as a speed.
 */
@ConsistentCopyVisibility
data class SpeedTrace private constructor(
    val traceLines: List<TraceLine>,
    val pauses: List<PlacedSegment>,
    val gaps: List<PlacedSegment>,
    val span: Duration,
    val hourlyCeiling: Speed,
) {
    /** The fastest speed of its trace lines. */
    val fastestSpeed: Speed get() = speeds.maxBy(Speed::kmh)

    /** The slowest speed of its trace lines. */
    val slowestSpeed: Speed get() = speeds.minBy(Speed::kmh)

    private val speeds: List<Speed>
        get() = traceLines.flatMap { traceLine -> traceLine.tracePoints.map(TracePoint::speed) }

    /**
     * The top of the speed axis: the speed reach, [HourlyCeilings.SPEED_REACH_IN_HOURLY_CEILINGS]
     * times [hourlyCeiling], or the fastest speed where that's faster, so no trace line runs off
     * the chart.
     */
    val speedAxisTop: Speed
        get() = Speed(
            maxOf(
                hourlyCeiling.kmh * HourlyCeilings.SPEED_REACH_IN_HOURLY_CEILINGS,
                fastestSpeed.kmh,
            ),
        )

    /**
     * The time between two labels on its time axes: the shortest of [TIME_LABEL_INTERVALS] that
     * fits its span at most [MAXIMUM_NUMBER_OF_TIME_LABEL_INTERVALS] times, else the longest.
     */
    val timeLabelInterval: Duration
        get() = TIME_LABEL_INTERVALS.firstOrNull { interval ->
            span / interval <= MAXIMUM_NUMBER_OF_TIME_LABEL_INTERVALS
        } ?: TIME_LABEL_INTERVALS.last()

    /**
     * Returns how long after [localStart], the workout's local start, the first time of day on a
     * whole [timeLabelInterval] comes: zero when the workout starts on one. The times of day it
     * labels are [localStart] plus the span, so after a jump back of the phone's clock they run
     * ahead of the clock, never out of order.
     */
    fun firstTimeOfDayLabelAfter(localStart: LocalDateTime): Duration {
        val intervalNanoseconds = timeLabelInterval.inWholeNanoseconds
        val sinceMidnightNanoseconds = localStart.toLocalTime().toNanoOfDay()
        val pastLastLabelNanoseconds = sinceMidnightNanoseconds % intervalNanoseconds
        return ((intervalNanoseconds - pastLastLabelNanoseconds) % intervalNanoseconds).nanoseconds
    }

    companion object {
        /**
         * The time label intervals to pick from, shortest first: a label at least every 30 min,
         * also past 2 h of span, where a workout's pauses take its span past the 2 h after which
         * the cooldown starts.
         */
        private val TIME_LABEL_INTERVALS = listOf(5.minutes, 10.minutes, 15.minutes, 30.minutes)

        /**
         * How many time label intervals a span may take before the next longer one is picked, so
         * the labels stay well apart on the phone's width; past 2 h, 30 min takes more.
         */
        private const val MAXIMUM_NUMBER_OF_TIME_LABEL_INTERVALS = 4

        /**
         * Returns the speed trace of [speedProfile], with [bestBout], its workout's, drawn thicker,
         * and the ceiling line at the distance's hourly ceiling in [hourlyCeilings] as a speed;
         * null without a segment with a speed to draw. A bout is matched to [bestBout] by its
         * start.
         */
        fun of(
            speedProfile: SpeedProfile,
            bestBout: Bout?,
            hourlyCeilings: HourlyCeilings,
        ): SpeedTrace? {
            val traceLines = speedProfile.boutSegments.mapNotNull { boutSegments ->
                val isBestBout = boutSegments.first().segment.startedAt == bestBout?.startedAt
                TraceLine.of(boutSegments, isBestBout)
            }
            if (traceLines.isEmpty()) return null
            val placedSegmentsWithSpan = speedProfile.placedSegments.filter { placedSegment ->
                placedSegment.endedAfter > placedSegment.startedAfter
            }
            val pauses = placedSegmentsWithSpan.filter { placedSegment ->
                placedSegment.segment.kind == SegmentKind.PAUSE
            }
            val gaps = placedSegmentsWithSpan.filter { placedSegment ->
                placedSegment.segment.kind == SegmentKind.GAP
            }
            val hourlyCeiling = hourlyCeilings.distanceCeilingAsSpeed
            return SpeedTrace(traceLines, pauses, gaps, speedProfile.span, hourlyCeiling)
        }
    }
}

/**
 * A trace line of a [SpeedTrace], one bout's placed segments drawn in one stroke, gaps walked
 * through included, as its [tracePoints]: one where each segment with a span starts, and one where
 * the last ends. A segment across a jump back of the phone's clock, which takes no span, gives way
 * to the one after it; at the bout's end, it's left out. [isBestBout] for the best bout's, drawn
 * thicker.
 */
@ConsistentCopyVisibility
data class TraceLine private constructor(
    val tracePoints: List<TracePoint>,
    val isBestBout: Boolean,
) {
    companion object {
        /** Returns the trace line of [boutSegments], one bout's; null when none has a span. */
        fun of(boutSegments: List<PlacedSegment>, isBestBout: Boolean): TraceLine? {
            val endedAfter = boutSegments.last().endedAfter
            val startTracePoints = boutSegments
                .map { placedSegment ->
                    TracePoint(placedSegment.startedAfter, speedOf(placedSegment))
                }
                .filter { tracePoint -> tracePoint.after < endedAfter }
                .asReversed()
                .distinctBy(TracePoint::after)
                .asReversed()
            return if (startTracePoints.isEmpty()) {
                null
            } else {
                val endTracePoint = TracePoint(endedAfter, startTracePoints.last().speed)
                TraceLine(startTracePoints + endTracePoint, isBestBout)
            }
        }

        private fun speedOf(placedSegment: PlacedSegment): Speed =
            checkNotNull(placedSegment.segment.speed) { "A bout's segment has a speed" }
    }
}

/** A trace point of a [TraceLine]: [speed] from [after] the workout's start until the next. */
data class TracePoint(val after: Duration, val speed: Speed)
