@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.PhasedStatus
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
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
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class MainServiceTest {
    private val idle = Status(
        beltState = BeltState.READY,
        speed = speedOf(0.0),
        mode = Mode.MANUAL,
        duration = Duration.ZERO,
        distance = TreadmillDistance(0u),
        numberOfSteps = 0u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )
    private val idleState = TreadmillState(PhasedStatus(Phase.Ready, idle))
    private val linkDown = LinkState.Down(IllegalStateException())
    private val paused = idle.copy(
        duration = 45.minutes,
        distance = TreadmillDistance(232u),
        numberOfSteps = 3534u,
    )

    @Test
    fun `keeps running while the app is visible`() {
        assertNull(stopAfter(isAppVisible = true, linkDown, idleState, isSyncPending = false))
    }

    @Test
    fun `stops immediately when hidden and idle`() {
        assertEquals(
            Duration.ZERO,
            stopAfter(isAppVisible = false, LinkState.Up, idleState, isSyncPending = false),
        )
    }

    @Test
    fun `keeps running when hidden and idle while the sync after a workout is pending`() {
        assertNull(stopAfter(isAppVisible = false, LinkState.Up, idleState, isSyncPending = true))
    }

    @Test
    fun `stops after the reconnect timeout when a pending sync has the link down`() {
        assertEquals(
            HIDDEN_RECONNECT_TIMEOUT,
            stopAfter(isAppVisible = false, linkDown, idleState, isSyncPending = true),
        )
    }

    @Test
    fun `keeps running when hidden during a pause`() {
        val treadmillState = TreadmillState(PhasedStatus(Phase.Ready, paused))

        assertNull(
            stopAfter(isAppVisible = false, LinkState.Up, treadmillState, isSyncPending = false),
        )
    }

    @Test
    fun `keeps running when hidden during the countdown`() {
        val countdown = idle.copy(beltState = BeltState.COUNTDOWN_2)
        val treadmillState = TreadmillState(PhasedStatus(Phase.Countdown(2), countdown))

        assertNull(
            stopAfter(isAppVisible = false, LinkState.Up, treadmillState, isSyncPending = false),
        )
    }

    @Test
    fun `keeps running when hidden before the first status`() {
        assertNull(
            stopAfter(isAppVisible = false, LinkState.Up, TreadmillState(), isSyncPending = false),
        )
    }

    @Test
    fun `stops after the reconnect timeout when hidden with the link down`() {
        assertEquals(
            HIDDEN_RECONNECT_TIMEOUT,
            stopAfter(
                isAppVisible = false,
                linkDown,
                TreadmillState(PhasedStatus(Phase.Ready, paused)),
                isSyncPending = false,
            ),
        )
    }
}
