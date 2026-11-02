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
import kotlin.time.Duration.Companion.seconds

class LinkStateTest {
    @Test
    fun describesADownLinkWithItsCauseAndRetryDelay() {
        assertEquals(
            "Link down (No reply for 6s), retrying in 2s",
            LinkState.Down(IllegalStateException("No reply for 6s"), 2.seconds).description
        )
    }

    @Test
    fun describesAnUpLinkWithoutStatusAsConnected() {
        assertEquals("Connected", LinkState.Up().description)
    }

    @Test
    fun describesAnUpLinkByBeltStateAndSpeed() {
        val status = Status(
            beltState = BeltState.RUNNING,
            speed = Speed(3.0),
            mode = Mode.MANUAL,
            time = 45.minutes,
            distance = Distance(2320u),
            numberOfSteps = 3534u,
            errorCode = 0u,
            remoteKey = RemoteKey.NONE
        )

        assertEquals("RUNNING, 3.0 km/h", LinkState.Up(status).description)
    }
}
