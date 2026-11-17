package dev.bashforgo.walkingpad.app.statistics

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class WorkoutDayTest {
    @Test
    fun `groups workouts by local day in the order given`() {
        val evening = workoutRow(Instant.parse("2026-11-12T19:56:00Z"))
        val afternoon = workoutRow(Instant.parse("2026-11-12T17:07:00Z"))
        val lunch = workoutRow(Instant.parse("2026-11-13T12:27:00Z"))

        val workoutDays = workoutDays(listOf(lunch, evening, afternoon))

        assertEquals(
            listOf(
                WorkoutDay(LocalDate.of(2026, 11, 13), listOf(lunch)),
                WorkoutDay(LocalDate.of(2026, 11, 12), listOf(evening, afternoon)),
            ),
            workoutDays,
        )
    }

    @Test
    fun `totals a day's workouts in a measure`() {
        val workoutDay = WorkoutDay(
            LocalDate.of(2026, 11, 12),
            listOf(
                workoutRow(Instant.parse("2026-11-12T19:56:00Z"), numberOfSteps = 2000u),
                workoutRow(Instant.parse("2026-11-12T17:07:00Z"), numberOfSteps = 700u),
            ),
        )

        assertEquals(Amount(Measure.Steps, 2700), workoutDay.totalOf(Measure.Steps))
    }

    @Test
    fun `puts a workout on the day at the zone offset it started in`() {
        val lateNight = workoutRow(
            Instant.parse("2026-11-12T23:30:00Z"),
            zoneOffset = ZoneOffset.ofHours(1),
        )

        assertEquals(LocalDate.of(2026, 11, 13), workoutDays(listOf(lateNight)).single().date)
        assertEquals(LocalDateTime.of(2026, 11, 13, 0, 30), localStartOf(lateNight))
    }
}
