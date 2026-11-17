package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.treadmill.extensions.canTakeSpeed
import dev.bashforgo.walkingpad.app.treadmill.extensions.isBeltMoving
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * What the treadmill is doing, folded from what it sends ([next]) and kept while the link is
 * down. [phasedStatus] and [propertyValues] are the latest, each null until the first; a property
 * the treadmill left out of the latest property values is missing. [requestedSpeed] is the last
 * speed the app sent, while the belt still follows it.
 * [countdown1Since] is when the belt state turned [BeltState.COUNTDOWN_1], to tell a cooldown that
 * holds it from the countdown. [isStale] from a link change (down, or up again) until the next
 * status: this state then only shows what was last seen, and requests can't be sent.
 * [workoutState] is folded from the same changes, and outlives staleness. [workoutClock] ticks the
 * duration only while [Phase.Running] and live.
 */
data class TreadmillState(
    val phasedStatus: PhasedStatus? = null,
    val propertyValues: PropertyValues? = null,
    val requestedSpeed: TreadmillSpeed? = null,
    val countdown1Since: Instant? = null,
    val isStale: Boolean = true,
    val workoutState: WorkoutState = WorkoutState.None(idleRecordId = null),
    val workoutClock: WorkoutClock? = null,
) {
    /** The latest status, of [phasedStatus]. */
    val status: Status? get() = phasedStatus?.status

    /** The latest phase, of [phasedStatus]. */
    val phase: Phase? get() = phasedStatus?.phase

    /** [phasedStatus] while live; null while stale, when it's only last seen. */
    val livePhasedStatus: PhasedStatus? get() = phasedStatus.takeUnless { isStale }

    /** [status] while live; null while stale, when it's only last seen. */
    val liveStatus: Status? get() = livePhasedStatus?.status

    /** The units the panel shows, from the latest property poll; metric until known. */
    val unitSystem: UnitSystem
        get() = propertyValues?.get(Property.UNIT_SYSTEM)
            ?.let(UnitSystem::fromTreadmillUnitSystem)
            ?: UnitSystem.METRIC

    /** The state next after [input]. */
    fun next(input: TreadmillInput): TreadmillState = when (input) {
        is TreadmillInput.StatusReceived -> afterStatus(input.status, input.at)
        is TreadmillInput.PropertiesPolled -> afterPropertyValues(input.propertyValues)
        TreadmillInput.LinkChanged -> afterLinkChange()
        is TreadmillInput.SpeedRequested -> copy(requestedSpeed = input.speed)
    }

    /**
     * This state after the link changed. Nothing from before it holds once the next status comes:
     * the belt may have stopped and started again unseen. Until then, it stays to show.
     */
    private fun afterLinkChange(): TreadmillState = copy(
        isStale = true,
        workoutState = workoutState.afterLinkChange(),
        workoutClock = null,
    )

    /** This state after [status], received at [at]. */
    private fun afterStatus(status: Status, at: Instant): TreadmillState {
        val seen = if (isStale) {
            TreadmillState(propertyValues = propertyValues, workoutState = workoutState)
        } else {
            this
        }
        val isCountdown1 = status.beltState == BeltState.COUNTDOWN_1
        val countdown1Since = if (isCountdown1) seen.countdown1Since ?: at else null
        val isOutsideCountdown = seen.phase !in COUNTDOWN_TO_1
        val isHeld = at - (countdown1Since ?: at) > COUNTDOWN_STEP_LIMIT
        val isCooldown = isCountdown1 && (isOutsideCountdown || isHeld)
        val phase = Phase.at(status, seen.phase, isCooldown)
        return TreadmillState(
            phasedStatus = PhasedStatus(phase, status),
            propertyValues = seen.propertyValues,
            requestedSpeed = seen.requestedSpeed?.takeIf { keepsRequestedSpeed(status) },
            countdown1Since = countdown1Since,
            isStale = false,
            workoutState = seen.workoutState.after(Consecutive(seen.status, status), at),
            workoutClock = WorkoutClock.at(status, at, phase, seen.workoutClock),
        )
    }

    /** This state after a property poll that returned [propertyValues]. */
    private fun afterPropertyValues(propertyValues: PropertyValues): TreadmillState = copy(
        propertyValues = propertyValues,
        workoutState = workoutState.after(propertyValues, status),
    )
}

/** The countdown always reaches 1 from 2; countdown 1 reached any other way is the cooldown. */
private val COUNTDOWN_TO_1 = setOf(Phase.Countdown(2), Phase.Countdown(1))

/**
 * A countdown step lasts a second; the cooldown holds the step for minutes, should it ever
 * follow countdown 2.
 */
private val COUNTDOWN_STEP_LIMIT = 3.seconds

/** Only while the belt runs in manual mode and the remote doesn't change the speed. */
private fun keepsRequestedSpeed(status: Status): Boolean =
    status.canTakeSpeed && !isRemoteChangingSpeed(status)

private fun isRemoteChangingSpeed(status: Status): Boolean = status.remoteKey in REMOTE_SPEED_KEYS

/** MODE switches a running belt to auto mode, where the user's position sets the speed. */
private val REMOTE_SPEED_KEYS = setOf(RemoteKey.UP, RemoteKey.DOWN, RemoteKey.MODE)

/** What the belt is doing: its [BeltState], told apart further where one status can't. */
sealed interface Phase {
    data object Standby : Phase

    data object Ready : Phase

    /** The countdown before the belt starts: 3, 2, 1, 0, then [Running]. */
    data class Countdown(val numberOfSecondsToStart: Int) : Phase

    data object Running : Phase

    /**
     * Slowing down after a stop. The status doesn't say: the belt keeps running while it slows,
     * so this follows the stop key ([RemoteKey.STOP], from the remote or the toggle) until the
     * belt no longer moves ([isBeltMoving]), including a last stopped or `PAUSED` status at
     * 0.8 km/h.
     */
    data object RampingDown : Phase

    /** Stopped with the belt still, as held after a stop in auto mode. */
    data object Stopped : Phase

    /**
     * The cooldown after a long workout, which looks like a held [BeltState.COUNTDOWN_1]: one not
     * reached from [BeltState.COUNTDOWN_2], or held longer than a countdown step.
     */
    data object Cooldown : Phase

    /** The safety pin is out. */
    data object SafetyPinOut : Phase

    /** The belt calibrates ([Mode.CALIBRATION]); only a calibration stop ends it. */
    data object Calibrating : Phase

    /** The child lock is on ([Mode.CHILD_LOCK]): the remote and the toggle are ignored. */
    data object ChildLocked : Phase

    /** A belt state the app doesn't expect. */
    data class Unknown(val beltState: BeltState) : Phase

    companion object {
        /**
         * The phase at [status], after [previous]; [isCooldown] if countdown 1 is the cooldown. The
         * cooldown wins over standby mode, so nothing offers to power on the treadmill during it.
         */
        fun at(status: Status, previous: Phase?, isCooldown: Boolean): Phase {
            val isStopping = previous == RampingDown || status.remoteKey == RemoteKey.STOP
            return when {
                isCooldown -> Cooldown
                status.mode == Mode.STANDBY -> Standby
                status.mode == Mode.CALIBRATION -> Calibrating
                status.mode == Mode.CHILD_LOCK -> ChildLocked
                status.isBeltMoving && isStopping -> RampingDown
                else -> of(status.beltState)
            }
        }

        private fun of(beltState: BeltState): Phase = when (beltState) {
            BeltState.READY -> Ready

            BeltState.COUNTDOWN_3 -> Countdown(numberOfSecondsToStart = 3)

            BeltState.COUNTDOWN_2 -> Countdown(numberOfSecondsToStart = 2)

            BeltState.COUNTDOWN_1 -> Countdown(numberOfSecondsToStart = 1)

            BeltState.COUNTDOWN_0 -> Countdown(numberOfSecondsToStart = 0)

            BeltState.RUNNING -> Running

            BeltState.STOPPED -> Stopped

            BeltState.STANDBY -> Standby

            BeltState.SAFETY_PIN_OUT -> SafetyPinOut

            BeltState.PAUSED, BeltState.SLEEP, BeltState.OTHER, BeltState.UNKNOWN ->
                Unknown(beltState)
        }
    }
}
