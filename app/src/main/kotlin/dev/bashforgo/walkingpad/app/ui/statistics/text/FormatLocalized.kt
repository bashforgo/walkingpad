package dev.bashforgo.walkingpad.app.ui.statistics.text

import android.text.format.DateFormat
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale

/** [temporal] in [locale]'s best pattern for [skeleton]'s fields. */
internal fun formatLocalized(temporal: TemporalAccessor, skeleton: String, locale: Locale): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return DateTimeFormatter.ofPattern(pattern, locale).format(temporal)
}
