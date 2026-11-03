package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

class ReadingsTest {
    private val walking = Status(
        beltState = BeltState.RUNNING,
        speed = Speed(3.5),
        mode = Mode.MANUAL,
        time = 12.minutes,
        distance = Distance(700u),
        numberOfSteps = 1100u,
        errorCode = 0u,
        remoteKey = RemoteKey.NONE,
    )

    @Test
    fun keepsTheReadingsWhileTheLinkIsDown() {
        val readings = Readings(walking)

        assertEquals(readings, readings.after(LinkState.Down(IllegalStateException())))
    }

    @Test
    fun keepsTheStatusUntilTheFirstPollAfterAReconnect() {
        assertEquals(walking, Readings(walking).after(LinkState.Up()).status)
    }

    @Test
    fun takesTheNewStatus() {
        val stopped = walking.copy(beltState = BeltState.READY)

        assertEquals(stopped, Readings(walking).after(LinkState.Up(stopped)).status)
    }
}
