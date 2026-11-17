@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.readyIdleFrame
import dev.bashforgo.walkingpad.lib.testing.readyManualFrame
import dev.bashforgo.walkingpad.lib.testing.runningHourFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.statusOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class StatusChangesTest {
    private val readyIdle = statusOf(readyIdleFrame)

    /** Ready with a workout on the counters. */
    private val readyWithWorkout = statusOf(readyManualFrame)

    private val running = statusOf(statusFrame)

    private val runningHour = statusOf(runningHourFrame)

    @Test
    fun `decides the device info again once a workout is on the counters`() = runTest {
        val statuses = flowOf(readyIdle, readyIdle, readyWithWorkout)

        assertEquals(
            listOf(readyIdle, readyWithWorkout),
            deviceInfoDecidingStatuses(statuses).toList(),
        )
    }

    @Test
    fun `decides the device info again when the belt state changes`() = runTest {
        val statuses = flowOf(readyWithWorkout, running, runningHour)

        assertEquals(
            listOf(readyWithWorkout, running),
            deviceInfoDecidingStatuses(statuses).toList(),
        )
    }

    @Test
    fun `starts the belt at the first running status of each run`() = runTest {
        val statuses = flowOf(readyIdle, running, runningHour, readyWithWorkout, runningHour)

        assertEquals(listOf(running, runningHour), beltStarts(statuses).toList())
    }

    @Test
    fun `starts the belt at the first status if it runs`() = runTest {
        assertEquals(listOf(runningHour), beltStarts(flowOf(runningHour, running)).toList())
    }
}
