package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.linkChanged
import dev.bashforgo.walkingpad.app.treadmill.received
import dev.bashforgo.walkingpad.app.ui.treadmill.StartStopButtonState
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class NotifierTest {
    private val at = Instant.parse("2026-11-04T08:00:00Z")
    private val ready = Status(
        beltState = BeltState.READY,
        speed = Speed(0.0),
        mode = Mode.MANUAL,
        time = Duration.ZERO,
        distance = Distance(0u),
        numberOfSteps = 0u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )
    private val running = ready.copy(beltState = BeltState.RUNNING, speed = Speed(3.5))

    private fun seen(status: Status) = TreadmillState().received(status, at)

    @Test
    fun startsFromReadyInManual() {
        assertEquals(StartStopButtonState.Start, startStopAction(LinkState.Up, seen(ready)))
    }

    @Test
    fun stopsWhileRunningInAuto() {
        val treadmillState = seen(running.copy(mode = Mode.AUTO))

        assertEquals(StartStopButtonState.Stop, startStopAction(LinkState.Up, treadmillState))
    }

    @Test
    fun offersNothingWhileCountingDown() {
        val treadmillState = seen(ready.copy(beltState = BeltState.COUNTDOWN_3))

        assertNull(startStopAction(LinkState.Up, treadmillState))
    }

    @Test
    fun offersNothingInAutoWithTheBeltStill() {
        assertNull(startStopAction(LinkState.Up, seen(ready.copy(mode = Mode.AUTO))))
    }

    @Test
    fun offersNothingWithAnError() {
        val treadmillState = seen(ready.copy(errorCode = ErrorCode.LOW_VOLTAGE))

        assertNull(startStopAction(LinkState.Up, treadmillState))
    }

    @Test
    fun offersNothingWhileStale() {
        assertNull(startStopAction(LinkState.Up, seen(running).linkChanged()))
    }

    @Test
    fun offersNothingWithTheLinkDown() {
        assertNull(startStopAction(LinkState.Down(IllegalStateException()), seen(running)))
    }

    @Test
    fun ticksTheWorkoutTimeWhileRunning() {
        assertEquals(at - running.time, chronometerBase(seen(running)))
    }

    @Test
    fun holdsTheWorkoutTimeWhileStale() {
        assertNull(chronometerBase(seen(running).linkChanged()))
    }

    @Test
    fun promotesTheNotificationWhileRunning() {
        assertTrue(isPromoted(seen(running)))
    }

    @Test
    fun doesNotPromoteTheNotificationDuringTheCooldown() {
        val countdown1 = ready.copy(beltState = BeltState.COUNTDOWN_1)
        val treadmillState = seen(countdown1).received(countdown1, at + 5.seconds)

        assertFalse(isPromoted(treadmillState))
    }

    @Test
    fun doesNotPromoteTheNotificationInStandbyOrWithoutAStatus() {
        assertFalse(isPromoted(seen(ready.copy(mode = Mode.STANDBY))))
        assertFalse(isPromoted(TreadmillState()))
    }
}
