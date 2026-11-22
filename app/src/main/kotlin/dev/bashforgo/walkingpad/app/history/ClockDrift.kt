package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.ClockPair
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * The treadmill clock's drift: the clock is set by the first device info request after a power
 * cycle, then runs fast at a constant rate, which [clockPair], a later start on both clocks,
 * measures since [idleRecordId], most likely the power cycle.
 *
 * shortcut: off by a change of the rate since the clock pair; measure it around each record if
 * so.
 */
data class ClockDrift(val idleRecordId: Instant, val clockPair: ClockPair) {
    /**
     * [treadmillTime], a time on the treadmill's clock, without the drift: a rough guess at the
     * real time. As it is when the rate is unknown: [clockPair] isn't after [idleRecordId] on
     * both clocks. Every record comes after the device info request: none is stored before it.
     */
    fun withoutDrift(treadmillTime: Instant): Instant {
        val treadmillElapsed = clockPair.recordId - idleRecordId
        val phoneElapsed = clockPair.startedAt - idleRecordId
        val isRateUnknown = treadmillElapsed <= Duration.ZERO || phoneElapsed <= Duration.ZERO
        return if (isRateUnknown) {
            treadmillTime
        } else {
            idleRecordId + (treadmillTime - idleRecordId) * (phoneElapsed / treadmillElapsed)
        }
    }
}
