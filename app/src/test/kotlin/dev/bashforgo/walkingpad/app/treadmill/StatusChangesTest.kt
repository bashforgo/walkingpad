@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.readyIdleFrame
import dev.bashforgo.walkingpad.lib.testing.readyManualFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.statusOf
import dev.bashforgo.walkingpad.lib.testing.walkingHourFrame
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

    private val walkingHour = statusOf(walkingHourFrame)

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
        val statuses = flowOf(readyWithWorkout, running, walkingHour)

        assertEquals(
            listOf(readyWithWorkout, running),
            deviceInfoDecidingStatuses(statuses).toList(),
        )
    }

    @Test
    fun `starts the belt at the first running status of each run`() = runTest {
        val statuses = flowOf(readyIdle, running, walkingHour, readyWithWorkout, walkingHour)

        assertEquals(listOf(running, walkingHour), beltStarts(statuses).toList())
    }

    @Test
    fun `starts the belt at the first status if it runs`() = runTest {
        assertEquals(listOf(walkingHour), beltStarts(flowOf(walkingHour, running)).toList())
    }
}
