package dev.bashforgo.walkingpad.app.history

import kotlin.time.Duration

/** The total span of [segments], by the phone's clock. */
fun spanOf(segments: List<Segment>): Duration =
    segments.fold(Duration.ZERO) { span, segment -> span + segment.span }
