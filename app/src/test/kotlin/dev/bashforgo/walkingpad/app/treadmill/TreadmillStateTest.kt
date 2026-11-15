@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.rampDownStoppedFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.statusOf
import dev.bashforgo.walkingpad.lib.testing.walkingVoltage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TreadmillStateTest {
    private val start = Instant.parse("2026-11-03T08:00:00Z")
    private val walking = Status(
        beltState = BeltState.RUNNING,
        speed = speedOf(3.5),
        mode = Mode.MANUAL,
        duration = 12.minutes,
        distance = TreadmillDistance(70u),
        numberOfSteps = 1100u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )
    private val countdown2 = walking.copy(beltState = BeltState.COUNTDOWN_2, speed = speedOf(0.0))
    private val countdown1 = countdown2.copy(beltState = BeltState.COUNTDOWN_1)

    @Test
    fun `runs`() {
        assertEquals(Phase.Running, phases(walking).last())
    }

    @Test
    fun `keeps the speed requested`() {
        val treadmillState = TreadmillState().received(walking, start)

        val afterInput = treadmillState.next(TreadmillInput.SpeedRequested(speedOf(4.0)))

        assertEquals(treadmillState.copy(requestedSpeed = speedOf(4.0)), afterInput)
    }

    @Test
    fun `ramps down from the stop key`() {
        assertEquals(Phase.RampingDown, phases(walking.copy(remoteKey = RemoteKey.STOP)).last())
    }

    @Test
    fun `keeps ramping down while the belt runs`() {
        val stop = walking.copy(remoteKey = RemoteKey.STOP)
        val phases = phases(stop, walking.copy(speed = speedOf(1.7)))

        assertEquals(Phase.RampingDown, phases.last())
    }

    @Test
    fun `stops ramping down once the belt stops`() {
        val phases = phases(
            walking.copy(remoteKey = RemoteKey.STOP),
            walking.copy(beltState = BeltState.READY),
            walking,
        )

        assertEquals(listOf(Phase.RampingDown, Phase.Ready, Phase.Running), phases)
    }

    @Test
    fun `keeps ramping down through a stopped status while the belt still moves`() {
        val phases = phases(
            walking.copy(remoteKey = RemoteKey.STOP),
            statusOf(rampDownStoppedFrame),
            walking.copy(beltState = BeltState.READY, speed = speedOf(0.0)),
        )

        assertEquals(listOf(Phase.RampingDown, Phase.RampingDown, Phase.Ready), phases)
    }

    @Test
    fun `keeps ramping down through a paused status while the belt still moves`() {
        val phases = phases(
            walking.copy(remoteKey = RemoteKey.STOP),
            walking.copy(beltState = BeltState.PAUSED, speed = speedOf(0.8)),
        )

        assertEquals(Phase.RampingDown, phases.last())
    }

    @Test
    fun `takes a stopped status with the belt still as stopped`() {
        val phases = phases(
            walking.copy(remoteKey = RemoteKey.STOP),
            walking.copy(beltState = BeltState.STOPPED, speed = speedOf(0.0)),
        )

        assertEquals(Phase.Stopped, phases.last())
    }

    @Test
    fun `counts down`() {
        val phases = phases(
            walking.copy(beltState = BeltState.COUNTDOWN_3),
            countdown2,
            countdown1,
            walking.copy(beltState = BeltState.COUNTDOWN_0),
        )

        assertEquals((3 downTo 0).map(Phase::Countdown), phases)
    }

    @Test
    fun `keeps counting down for a step of countdown 1`() {
        val treadmillState = TreadmillState()
            .received(countdown2, start)
            .received(countdown1, start + 1.seconds)
            .received(countdown1, start + 2.seconds)

        assertEquals(Phase.Countdown(1), treadmillState.phase)
    }

    @Test
    fun `cools down at countdown 1, not reached from countdown 2`() {
        val treadmillState = TreadmillState().received(countdown1, start)

        assertEquals(Phase.Cooldown, treadmillState.phase)
    }

    @Test
    fun `keeps cooling down while countdown 1 is held`() {
        val treadmillState = TreadmillState()
            .received(countdown1, start)
            .received(countdown1, start + 5.minutes)

        assertEquals(Phase.Cooldown, treadmillState.phase)
    }

    @Test
    fun `cools down when countdown 1 from countdown 2 is held`() {
        val treadmillState = TreadmillState()
            .received(countdown2, start)
            .received(countdown1, start + 1.seconds)
            .received(countdown1, start + 5.seconds)

        assertEquals(Phase.Cooldown, treadmillState.phase)
    }

    @Test
    fun `calibrates in calibration mode`() {
        assertEquals(Phase.Calibrating, phases(walking.copy(mode = Mode.CALIBRATION)).last())
    }

    @Test
    fun `is child locked in child lock mode`() {
        val locked = walking.copy(beltState = BeltState.READY, mode = Mode.CHILD_LOCK)

        assertEquals(Phase.ChildLocked, phases(locked).last())
    }

    @Test
    fun `keeps cooling down in standby mode`() {
        val treadmillState = TreadmillState()
            .received(countdown1, start)
            .received(countdown1.copy(mode = Mode.STANDBY), start + 5.seconds)

        assertEquals(Phase.Cooldown, treadmillState.phase)
    }

    @Test
    fun `times countdown 1 afresh each time`() {
        val treadmillState = TreadmillState()
            .received(countdown2, start)
            .received(countdown1, start + 1.seconds)
            .received(walking, start + 2.seconds)
            .received(countdown2, start + 10.minutes)
            .received(countdown1, start + 10.minutes + 1.seconds)

        assertEquals(Phase.Countdown(1), treadmillState.phase)
    }

    @Test
    fun `forgets the countdown on a link change`() {
        val treadmillState = TreadmillState()
            .received(countdown2, start)
            .linkChanged()
            .received(countdown1, start + 1.seconds)

        assertEquals(Phase.Cooldown, treadmillState.phase)
    }

    @Test
    fun `forgets the ramp-down on a link change`() {
        val treadmillState = TreadmillState()
            .received(walking.copy(remoteKey = RemoteKey.STOP), start)
            .linkChanged()
            .received(walking, start + 10.minutes)

        assertEquals(Phase.Running, treadmillState.phase)
    }

    @Test
    fun `forgets the requested speed on a link change`() {
        val treadmillState = TreadmillState(requestedSpeed = speedOf(4.0))
            .linkChanged()
            .received(walking, start)

        assertNull(treadmillState.requestedSpeed)
    }

    @Test
    fun `keeps what was last seen until the first status on a link change`() {
        val treadmillState = TreadmillState().received(walking, start).linkChanged()

        assertEquals(walking, treadmillState.status)
        assertEquals(Phase.Running, treadmillState.phase)
    }

    @Test
    fun `keeps the property values on a link change`() {
        val propertyValues = propertyValuesOf(Property.VOLTAGE to walkingVoltage)
        val treadmillState = TreadmillState()
            .received(walking, start)
            .polled(propertyValues)
            .linkChanged()
            .received(walking, start)

        assertEquals(propertyValues, treadmillState.propertyValues)
    }

    @Test
    fun `starts stale`() {
        assertTrue(TreadmillState().isStale)
    }

    @Test
    fun `is current once a status comes`() {
        assertFalse(TreadmillState().received(walking, start).isStale)
    }

    @Test
    fun `is stale after a link change`() {
        assertTrue(TreadmillState().received(walking, start).linkChanged().isStale)
    }

    @Test
    fun `takes standby from the mode`() {
        val standby = walking.copy(beltState = BeltState.READY, mode = Mode.STANDBY)

        assertEquals(Phase.Standby, phases(standby).last())
    }

    @Test
    fun `takes an unexpected belt state as unknown`() {
        val sleeping = walking.copy(beltState = BeltState.SLEEP)

        assertEquals(Phase.Unknown(BeltState.SLEEP), phases(sleeping).last())
    }

    @Test
    fun `keeps the requested speed while walking in manual`() {
        assertEquals(speedOf(4.0), requestedSpeedAfter(walking))
    }

    @Test
    fun `drops the requested speed when the remote changes it`() {
        assertNull(requestedSpeedAfter(walking.copy(remoteKey = RemoteKey.UP)))
    }

    @Test
    fun `drops the requested speed once the belt stops`() {
        assertNull(requestedSpeedAfter(walking.copy(beltState = BeltState.READY)))
    }

    @Test
    fun `drops the requested speed in auto mode`() {
        assertNull(requestedSpeedAfter(walking.copy(mode = Mode.AUTO)))
    }

    @Test
    fun `ticks the workout duration while running`() {
        val treadmillState = TreadmillState().received(walking, start)

        assertEquals(WorkoutClock(start - walking.duration), treadmillState.workoutClock)
    }

    @Test
    fun `holds the workout duration once the stop key ramps down`() {
        val treadmillState = TreadmillState()
            .received(walking, start)
            .received(walking.copy(remoteKey = RemoteKey.STOP), start + 1.seconds)

        assertNull(treadmillState.workoutClock)
    }

    @Test
    fun `holds the workout duration after a link change`() {
        assertNull(TreadmillState().received(walking, start).linkChanged().workoutClock)
    }

    /** One status a second, as polled. */
    private fun phases(vararg statuses: Status): List<Phase?> = statuses
        .withIndex()
        .runningFold(TreadmillState()) { treadmillState, (index, status) ->
            treadmillState.received(status, start + index.seconds)
        }
        .drop(1)
        .map(TreadmillState::phase)

    private fun requestedSpeedAfter(status: Status): TreadmillSpeed? =
        TreadmillState(requestedSpeed = speedOf(4.0), isStale = false)
            .received(status, start)
            .requestedSpeed
}
