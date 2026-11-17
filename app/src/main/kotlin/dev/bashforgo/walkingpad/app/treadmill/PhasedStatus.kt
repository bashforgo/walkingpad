package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.model.Status

/**
 * A [status] with the [phase] it put the belt in, folded from it and the ones before: one
 * means little without the other, so they travel together.
 */
data class PhasedStatus(val phase: Phase, val status: Status)
