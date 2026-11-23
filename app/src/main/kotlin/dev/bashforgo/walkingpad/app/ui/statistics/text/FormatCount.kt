package dev.bashforgo.walkingpad.app.ui.statistics.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R

/** A whole number of things, [value], grouped by the locale: a tile's value or a bar's count. */
fun formatCount(resources: Resources, value: Long): String =
    resources.getString(R.string.statistics_count, value)
