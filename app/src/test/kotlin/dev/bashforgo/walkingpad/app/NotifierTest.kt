@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.linkChanged
import dev.bashforgo.walkingpad.app.treadmill.received
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.speedOf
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
        speed = speedOf(0.0),
        mode = Mode.MANUAL,
        duration = Duration.ZERO,
        distance = TreadmillDistance(0u),
        numberOfSteps = 0u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )
    private val running = ready.copy(beltState = BeltState.RUNNING, speed = speedOf(3.5))

    private fun seen(status: Status) = TreadmillState().received(status, at)

    @Test
    fun `starts from ready in manual`() {
        assertEquals(StartStopButtonState.Start, startStopAction(LinkState.Up, seen(ready)))
    }

    @Test
    fun `stops while running in auto`() {
        val treadmillState = seen(running.copy(mode = Mode.AUTO))

        assertEquals(StartStopButtonState.Stop, startStopAction(LinkState.Up, treadmillState))
    }

    @Test
    fun `offers nothing while counting down`() {
        val treadmillState = seen(ready.copy(beltState = BeltState.COUNTDOWN_3))

        assertNull(startStopAction(LinkState.Up, treadmillState))
    }

    @Test
    fun `offers nothing in auto with the belt still`() {
        assertNull(startStopAction(LinkState.Up, seen(ready.copy(mode = Mode.AUTO))))
    }

    @Test
    fun `offers nothing with an error`() {
        val treadmillState = seen(ready.copy(errorCode = ErrorCode.LOW_VOLTAGE))

        assertNull(startStopAction(LinkState.Up, treadmillState))
    }

    @Test
    fun `offers nothing while stale`() {
        assertNull(startStopAction(LinkState.Up, seen(running).linkChanged()))
    }

    @Test
    fun `offers nothing with the link down`() {
        assertNull(startStopAction(LinkState.Down(IllegalStateException()), seen(running)))
    }

    @Test
    fun `ticks the workout duration while running`() {
        assertEquals(at - running.duration, workoutClockZeroAt(seen(running)))
    }

    @Test
    fun `holds the workout duration while stale`() {
        assertNull(workoutClockZeroAt(seen(running).linkChanged()))
    }

    @Test
    fun `promotes the notification while running`() {
        assertTrue(isPromoted(seen(running)))
    }

    @Test
    fun `does not promote the notification during the countdown`() {
        val countdown1 = ready.copy(beltState = BeltState.COUNTDOWN_1)
        val treadmillState = seen(countdown1).received(countdown1, at + 5.seconds)

        assertFalse(isPromoted(treadmillState))
    }

    @Test
    fun `does not promote the notification in standby or without a status`() {
        assertFalse(isPromoted(seen(ready.copy(mode = Mode.STANDBY))))
        assertFalse(isPromoted(TreadmillState()))
    }
}
