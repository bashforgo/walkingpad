package dev.bashforgo.walkingpad.app.ui.statistics.utilities

import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class LocalDatesTest {
    @Test
    fun `moves today on at each midnight`() = runTest {
        val dates = localDates(clockFrom("2026-11-13T23:59:00Z[UTC]")).take(3).toList()

        assertEquals(
            listOf(
                LocalDate.parse("2026-11-13"),
                LocalDate.parse("2026-11-14"),
                LocalDate.parse("2026-11-15"),
            ),
            dates,
        )
        assertEquals((1.days + 1.minutes).inWholeMilliseconds, currentTime)
    }

    @Test
    fun `moves today on at the midnight after clocks go forward`() = runTest {
        val now = clockFrom("2026-03-28T23:00:00Z[Europe/London]")

        val dates = localDates(now).take(3).toList()

        assertEquals(LocalDate.parse("2026-03-30"), dates.last())
        assertEquals((1.hours + 23.hours).inWholeMilliseconds, currentTime)
    }

    /** The phone's clock from [start], running on virtual time. */
    private fun TestScope.clockFrom(start: String): () -> ZonedDateTime = {
        ZonedDateTime.parse(start).plusNanos(currentTime * NANOSECONDS_PER_MILLISECOND)
    }
}

private const val NANOSECONDS_PER_MILLISECOND = 1_000_000L
