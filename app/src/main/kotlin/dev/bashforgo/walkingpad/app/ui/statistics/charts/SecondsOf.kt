package dev.bashforgo.walkingpad.app.ui.statistics.charts

import kotlin.time.Duration
import kotlin.time.DurationUnit

/** Returns [span] in seconds, the speed trace chart's x unit. */
fun secondsOf(span: Duration): Double = span.toDouble(DurationUnit.SECONDS)
