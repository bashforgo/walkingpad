package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class LinkServiceTest {
    private val idle = Status(
        beltState = BeltState.READY,
        speed = Speed(0.0),
        mode = Mode.MANUAL,
        time = Duration.ZERO,
        distance = Distance(0u),
        numberOfSteps = 0u,
        errorCode = 0u,
        remoteKey = RemoteKey.NONE,
    )
    private val paused = idle.copy(
        time = 45.minutes,
        distance = Distance(2320u),
        numberOfSteps = 3534u,
    )

    @Test
    fun keepsRunningWhileTheAppIsVisible() {
        assertNull(stopAfter(isAppVisible = true, isLinkUp = false, lastStatus = idle))
    }

    @Test
    fun stopsAtOnceWhenHiddenAndIdle() {
        assertEquals(Duration.ZERO, stopAfter(isAppVisible = false, isLinkUp = true, idle))
    }

    @Test
    fun keepsRunningWhenHiddenDuringAPause() {
        assertNull(stopAfter(isAppVisible = false, isLinkUp = true, lastStatus = paused))
    }

    @Test
    fun keepsRunningWhenHiddenDuringTheCountdown() {
        val countdown = idle.copy(beltState = BeltState.COUNTDOWN_2)

        assertNull(stopAfter(isAppVisible = false, isLinkUp = true, lastStatus = countdown))
    }

    @Test
    fun keepsRunningWhenHiddenBeforeTheFirstStatus() {
        assertNull(stopAfter(isAppVisible = false, isLinkUp = true, lastStatus = null))
    }

    @Test
    fun stopsAfterTheReconnectTimeoutWhenHiddenWithTheLinkDown() {
        assertEquals(
            HIDDEN_RECONNECT_TIMEOUT,
            stopAfter(isAppVisible = false, isLinkUp = false, lastStatus = paused),
        )
    }
}
