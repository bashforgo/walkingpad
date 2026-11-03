package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Instant

/** What the treadmill is doing, as the main screen shows it, and whether that's current. */
sealed interface TreadmillUiState {
    /** No status yet. */
    data object Unknown : TreadmillUiState

    /** Current: the controls work. */
    data class Live(val belt: Belt) : TreadmillUiState

    /** The last readings before the link went down: dimmed, the controls off. */
    data class LastSeen(val belt: Belt) : TreadmillUiState

    companion object {
        /**
         * From the latest [readings], [Live] while [linkState] is live. No speed change while
         * [isRampingDown] (see [isRampingDownAt]). [selectedSpeed] goes to [Belt.Awake].
         */
        fun fromReadings(
            linkState: LinkState,
            readings: Readings,
            isRampingDown: Boolean,
            limits: Limits?,
            selectedSpeed: Speed?,
        ): TreadmillUiState {
            val status = readings.status ?: return Unknown
            val belt = if (status.mode == Mode.STANDBY) {
                Belt.Standby
            } else {
                val propertyValues = readings.propertyValues
                Belt.Awake(
                    status,
                    calories = propertyValues?.get(Property.CALORIES),
                    voltage = propertyValues?.get(Property.VOLTAGE),
                    electricCurrent = propertyValues?.get(Property.ELECTRIC_CURRENT),
                    recordId = propertyValues?.get(Property.RECORD_ID),
                    startStop = StartStop.fromStatus(status, isRampingDown),
                    canChangeSpeed = !isRampingDown && limits != null && status.takesSpeed,
                    selectedSpeed = selectedSpeed,
                )
            }
            return if (linkState.isLive) Live(belt) else LastSeen(belt)
        }
    }
}

/** What the treadmill's readings show. */
sealed interface Belt {
    /** Soft powered off; waking it is the only action. */
    data object Standby : Belt

    /**
     * Awake. The polled properties are null until the treadmill reports them; [selectedSpeed] is
     * the speed a long press is moving, not sent yet, or else the last one sent while the belt
     * still follows it.
     */
    data class Awake(
        val status: Status,
        val calories: Energy?,
        val voltage: UInt?,
        val electricCurrent: UInt?,
        val recordId: Instant?,
        val startStop: StartStop,
        val canChangeSpeed: Boolean,
        val selectedSpeed: Speed?,
    ) : Belt
}

/** What the start/stop button shows, and what a press on it does. */
sealed interface StartStop {
    data object Start : StartStop

    data object Stop : StartStop

    data class Countdown(val numberOfSecondsToStart: Int) : StartStop

    /** The belt slows down after a stop, still running. */
    data object Stopping : StartStop

    /** A press does nothing, as in auto mode with the belt still. */
    data object Unavailable : StartStop

    /** Whether the belt is starting or stopping: no press until it's done. */
    val isBusy: Boolean get() = this is Countdown || this == Stopping

    companion object {
        fun fromStatus(status: Status, isRampingDown: Boolean): StartStop {
            val numberOfSecondsToStart = NUMBERS_OF_SECONDS_TO_START[status.beltState]
            return when {
                numberOfSecondsToStart != null -> Countdown(numberOfSecondsToStart)
                isRampingDown -> Stopping
                status.canStop -> Stop
                status.canStart -> Start
                else -> Unavailable
            }
        }
    }
}

// The countdown steps once a second: 3, 2, 1, 0, then the belt runs.
private val NUMBERS_OF_SECONDS_TO_START = mapOf(
    BeltState.COUNTDOWN_3 to 3,
    BeltState.COUNTDOWN_2 to 2,
    BeltState.COUNTDOWN_1 to 1,
    BeltState.COUNTDOWN_0 to 0,
)
