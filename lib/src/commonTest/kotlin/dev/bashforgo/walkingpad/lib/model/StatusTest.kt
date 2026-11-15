@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.speedOf
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class StatusTest {
    private val zero = Status(
        beltState = BeltState.READY,
        speed = speedOf(0.0),
        mode = Mode.MANUAL,
        duration = Duration.ZERO,
        distance = Distance(0u),
        numberOfSteps = 0u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )

    @Test
    fun `starts only from ready in manual`() {
        assertTrue(zero.canStart)
        assertFalse(zero.copy(mode = Mode.AUTO).canStart)
    }

    @Test
    fun `stops a running belt in either mode`() {
        val running = zero.copy(beltState = BeltState.RUNNING)

        assertTrue(running.canStop)
        assertTrue(running.copy(mode = Mode.AUTO).canStop)
        assertFalse(zero.canStop)
    }

    @Test
    fun `takes only standby in child lock`() {
        val childLock = zero.copy(mode = Mode.CHILD_LOCK)

        assertFalse(childLock.canSetMode(Mode.MANUAL))
        assertFalse(childLock.canSetMode(Mode.AUTO))
        assertTrue(childLock.canSetMode(Mode.STANDBY))
        assertTrue(zero.canSetMode(Mode.AUTO))
    }

    @Test
    fun `takes standby whatever the workout`() {
        assertTrue(zero.canSetMode(Mode.STANDBY))
        assertTrue(zero.copy(duration = 1.seconds).canSetMode(Mode.STANDBY))
    }

    @Test
    fun `takes the child lock only while the belt is not running`() {
        assertTrue(zero.canSetChildLock)
        assertFalse(zero.copy(beltState = BeltState.RUNNING).canSetChildLock)
    }

    @Test
    fun `the handrail up refuses only auto mode`() {
        assertFalse(Handrail.UP.canSetMode(Mode.AUTO))
        assertTrue(Handrail.UP.canSetMode(Mode.MANUAL))
        assertTrue(Handrail.DOWN.canSetMode(Mode.AUTO))
    }
}
