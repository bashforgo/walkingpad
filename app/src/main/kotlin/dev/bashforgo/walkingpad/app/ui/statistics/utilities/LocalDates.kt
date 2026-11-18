package dev.bashforgo.walkingpad.app.ui.statistics.utilities

import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.time.toKotlinDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Today's date by [now], the phone's clock: immediately, then at each midnight in its time zone,
 * across a daylight saving change too. A new time zone shows from the next midnight.
 */
fun localDates(now: () -> ZonedDateTime = ZonedDateTime::now): Flow<LocalDate> = flow {
    while (true) {
        val dateTime = now()
        val today = dateTime.toLocalDate()
        emit(today)
        val midnight = today.plusDays(1).atStartOfDay(dateTime.zone)
        delay(Duration.between(dateTime, midnight).toKotlinDuration())
    }
}
