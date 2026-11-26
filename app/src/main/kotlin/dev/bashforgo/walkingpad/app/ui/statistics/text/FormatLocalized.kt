package dev.bashforgo.walkingpad.app.ui.statistics.text

import android.text.format.DateFormat
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * [temporal] in [locale]'s best pattern for [skeleton]'s fields. The formatter is built once per
 * locale and skeleton; a skeleton names its hours as `H` or `h`, so the 24-hour setting is part of
 * it.
 */
fun formatLocalized(temporal: TemporalAccessor, skeleton: String, locale: Locale): String =
    localizedFormatters
        .computeIfAbsent(LocalizedSkeleton(skeleton, locale)) { localizedSkeleton ->
            val pattern = DateFormat.getBestDateTimePattern(
                localizedSkeleton.locale,
                localizedSkeleton.skeleton,
            )
            DateTimeFormatter.ofPattern(pattern, localizedSkeleton.locale)
        }
        .format(temporal)

/** A [skeleton] in a [locale], the key of its formatter. */
private data class LocalizedSkeleton(val skeleton: String, val locale: Locale)

/**
 * Every formatter [formatLocalized] has built, by its skeleton and locale: a handful of skeletons
 * per locale, so it stays small.
 */
private val localizedFormatters = ConcurrentHashMap<LocalizedSkeleton, DateTimeFormatter>()
