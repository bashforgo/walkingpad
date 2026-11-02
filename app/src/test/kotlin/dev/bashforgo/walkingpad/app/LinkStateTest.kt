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

class LinkStateTest {
    @Test
    fun describesADownLinkWithItsCause() {
        assertEquals(
            "Link down (No reply for 6s), retrying",
            LinkState.Down(IllegalStateException("No reply for 6s")).description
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
