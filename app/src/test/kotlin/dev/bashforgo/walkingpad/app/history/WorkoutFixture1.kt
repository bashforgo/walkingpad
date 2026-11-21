package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.lib.model.BeltState.READY
import dev.bashforgo.walkingpad.lib.model.BeltState.RUNNING
import dev.bashforgo.walkingpad.lib.model.BeltState.STANDBY
import kotlin.time.Instant

/** Workout 1 from the phone's history. Under a minute, only short segments. */
val workoutFixture1 = workoutFixture(
    name = "only short segments",
    startedAt = at("00:08:08"),
    lastCountedAt = at("00:08:42"),
    totals = counters(seconds = 34, meters = 30, numberOfSteps = 35),
    snapshots = listOf(
        snapshot(at("00:08:09"), RUNNING, 23, counters(1, 0, 0)),
        snapshot(at("00:08:10"), RUNNING, 33, counters(1, 0, 0)),
        snapshot(at("00:08:10"), RUNNING, 38, counters(2, 0, 0)),
        snapshot(at("00:08:11"), RUNNING, 39, counters(2, 0, 0)),
        snapshot(at("00:08:20"), RUNNING, 40, counters(11, 10, 9)),
        snapshot(at("00:08:26"), RUNNING, 35, counters(17, 10, 18)),
        snapshot(at("00:08:32"), RUNNING, 33, counters(24, 20, 27)),
        snapshot(at("00:08:33"), RUNNING, 30, counters(24, 20, 27)),
        snapshot(at("00:08:40"), RUNNING, 26, counters(31, 30, 35)),
        snapshot(at("00:08:40"), RUNNING, 22, counters(32, 30, 35)),
        snapshot(at("00:08:41"), RUNNING, 14, counters(32, 30, 35)),
        snapshot(at("00:08:42"), RUNNING, 10, counters(33, 30, 35)),
        snapshot(at("00:08:42"), RUNNING, 9, counters(34, 30, 35)),
        snapshot(at("00:08:43"), READY, 8, counters(34, 30, 35)),
        snapshot(at("00:08:43"), READY, 0, counters(34, 30, 35)),
        snapshot(at("00:08:46"), STANDBY, 0, counters(34, 30, 35)),
    ),
)

/** [time] on the workout's day, UTC. */
private fun at(time: String): Instant = Instant.parse("2026-11-07T${time}Z")
