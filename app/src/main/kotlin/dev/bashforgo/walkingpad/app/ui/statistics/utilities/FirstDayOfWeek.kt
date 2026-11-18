package dev.bashforgo.walkingpad.app.ui.statistics.utilities

import androidx.core.text.util.LocalePreferences
import androidx.core.text.util.LocalePreferences.FirstDayOfWeek
import java.time.DayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale

/** The first day of the week by the phone's regional preferences, else its locale's. */
fun firstDayOfWeek(): DayOfWeek = when (LocalePreferences.getFirstDayOfWeek(true)) {
    FirstDayOfWeek.MONDAY -> DayOfWeek.MONDAY
    FirstDayOfWeek.TUESDAY -> DayOfWeek.TUESDAY
    FirstDayOfWeek.WEDNESDAY -> DayOfWeek.WEDNESDAY
    FirstDayOfWeek.THURSDAY -> DayOfWeek.THURSDAY
    FirstDayOfWeek.FRIDAY -> DayOfWeek.FRIDAY
    FirstDayOfWeek.SATURDAY -> DayOfWeek.SATURDAY
    FirstDayOfWeek.SUNDAY -> DayOfWeek.SUNDAY
    else -> WeekFields.of(Locale.getDefault()).firstDayOfWeek
}
