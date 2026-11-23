package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val WORKOUT_STARTED_AT = Instant.parse("2026-11-20T10:00:00Z")

/**
 * Returns a segment of [kind] at [speed] from the first of [minutes] after a workout's start to
 * the last, with no counters, for what reads only its kind, speed and span.
 */
fun minuteSegment(kind: SegmentKind, speed: Speed?, minutes: IntProgression) = Segment(
    kind,
    speed,
    WORKOUT_STARTED_AT + minutes.first.minutes,
    WORKOUT_STARTED_AT + minutes.last.minutes,
    Counters.ZERO,
)

/** Returns a running [minuteSegment] at [kmh]. */
fun runningMinuteSegment(kmh: Double, minutes: IntProgression) =
    minuteSegment(SegmentKind.RUNNING, Speed(kmh), minutes)
