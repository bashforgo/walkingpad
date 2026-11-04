package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.Property
import kotlin.time.Duration
import kotlin.time.Instant

/** A workout the treadmill stored, as it reports it in a record sync. */
public data class WorkoutRecord(
    /**
     * When the workout started, on the treadmill's clock, which the last device info request set
     * to UTC. The same as [Property.RECORD_ID] during the workout.
     */
    val startedAt: Instant,
    val duration: Duration,
    val distance: Distance,
    val numberOfSteps: UInt,
    val energy: Energy,
)
