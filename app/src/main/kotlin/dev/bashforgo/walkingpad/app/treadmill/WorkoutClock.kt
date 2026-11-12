package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The treadmill's workout time while the belt runs, ticking by the phone's clock between
 * statuses, which come in whole seconds about twice a second. [zeroAt] is when the time was zero
 * by the phone's clock. The treadmill's time is the truth, though it runs about 0.5 % fast against
 * the phone's: a status the clock disagrees with resets it ([after]).
 */
data class WorkoutClock(val zeroAt: Instant) {
    /** The workout time at [now], in whole seconds. */
    fun timeAt(now: Instant): Duration = (now - zeroAt).inWholeSeconds.seconds

    /** How long after [now] the workout time next turns a second. */
    fun untilNextTick(now: Instant): Duration = zeroAt + timeAt(now) + 1.seconds - now

    /**
     * This clock after a status with [time], received at [at]. It holds while it shows [time] at
     * [at], or a second more by then, as the status is a round trip old. Otherwise [time] began at
     * [at]: the earliest arrival seen for each second is the closest to its tick.
     */
    private fun after(time: Duration, at: Instant): WorkoutClock {
        val elapsed = at - zeroAt
        val isBehind = elapsed < time
        val isAhead = elapsed >= time + 1.seconds + MAX_STATUS_AGE
        return if (isBehind || isAhead) WorkoutClock(at - time) else this
    }

    companion object {
        /**
         * The clock at [status], received at [at] in [phase], after [previous]: only while
         * [Phase.Running], from the status's time at first.
         */
        fun at(status: Status, at: Instant, phase: Phase, previous: WorkoutClock?): WorkoutClock? =
            when {
                phase != Phase.Running -> null
                previous == null -> WorkoutClock(at - status.time)
                else -> previous.after(status.time, at)
            }
    }
}

/** A status arrives 170–200 ms after its request is written. */
private val MAX_STATUS_AGE = 250.milliseconds
