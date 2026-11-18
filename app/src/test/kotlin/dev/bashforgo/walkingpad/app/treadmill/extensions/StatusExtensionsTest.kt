@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.treadmill.extensions

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.rampDownStoppedFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.statusOf
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class StatusExtensionsTest {
    private val zero = Status(
        beltState = BeltState.READY,
        speed = speedOf(0.0),
        mode = Mode.MANUAL,
        duration = Duration.ZERO,
        distance = TreadmillDistance(0u),
        numberOfSteps = 0u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )

    private val running = zero.copy(beltState = BeltState.RUNNING)

    private val paused = zero.copy(duration = 1.seconds)

    @Test
    fun `has no workout with duration, distance and steps at 0`() {
        assertFalse(zero.hasWorkout)
    }

    @Test
    fun `any counter above 0 is a workout`() {
        assertTrue(paused.hasWorkout)
        assertTrue(zero.copy(distance = TreadmillDistance(1u)).hasWorkout)
        assertTrue(zero.copy(numberOfSteps = 1u).hasWorkout)
    }

    @Test
    fun `is idle when ready with no workout`() {
        assertTrue(zero.isIdle)
    }

    @Test
    fun `is not idle while the belt counts down`() {
        assertFalse(zero.copy(beltState = BeltState.COUNTDOWN_1).isIdle)
    }

    @Test
    fun `is not idle during a pause`() {
        assertFalse(paused.isIdle)
    }

    @Test
    fun `belt moves while it runs and in a ramp-down's last step`() {
        assertTrue(running.isBeltMoving)
        assertTrue(statusOf(rampDownStoppedFrame).isBeltMoving)
        assertTrue(zero.copy(beltState = BeltState.PAUSED, speed = speedOf(0.8)).isBeltMoving)
    }

    @Test
    fun `belt is still when STOPPED or PAUSED at 0, or READY`() {
        assertFalse(zero.copy(beltState = BeltState.STOPPED).isBeltMoving)
        assertFalse(zero.copy(beltState = BeltState.PAUSED).isBeltMoving)
        assertFalse(zero.isBeltMoving)
    }

    @Test
    fun `has an error with any code but none`() {
        assertFalse(zero.hasError)
        assertTrue(zero.copy(errorCode = ErrorCode.LOW_VOLTAGE).hasError)
    }

    @Test
    fun `applies the max speed settings immediately only while the belt is not running`() {
        assertTrue(zero.canApplyMaximumSpeedSettings)
        assertFalse(running.canApplyMaximumSpeedSettings)
    }

    @Test
    fun `takes a speed only while running in manual`() {
        assertTrue(running.canTakeSpeed)
        assertFalse(running.copy(mode = Mode.AUTO).canTakeSpeed)
        assertFalse(zero.canTakeSpeed)
    }

    @Test
    fun `requests the device info while the belt runs, workout or not`() {
        assertTrue(running.copy(duration = 1.seconds).canRequestDeviceInfo)
    }

    @Test
    fun `requests the device info with no workout to end`() {
        assertTrue(zero.canRequestDeviceInfo)
    }

    @Test
    fun `doesn't request the device info when it would end a stopped workout`() {
        assertFalse(paused.canRequestDeviceInfo)
    }
}
