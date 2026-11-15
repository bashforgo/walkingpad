package dev.bashforgo.walkingpad.app.ui.treadmill

import dev.bashforgo.walkingpad.app.treadmill.WorkoutClock
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import kotlin.time.Duration

/** What the treadmill shows. */
sealed interface TreadmillView {
    /** Soft powered off; powering it on is the only action. */
    data object Standby : TreadmillView

    /** The child lock is on; turning it off is the only action. */
    data object ChildLocked : TreadmillView

    /** The belt calibrates; stopping the calibration is the only action. */
    data object Calibrating : TreadmillView

    /** The treadmill reports an error, [errorCode]; nothing to do but show it. */
    data class Error(val errorCode: ErrorCode) : TreadmillView

    /**
     * Awake: the workout's readouts and the belt controls, whatever the belt does. The belt's
     * [speed] and the workout's counters come from the latest status; [calories] is null until
     * the treadmill reports it; [selectedSpeed] is the speed a long press is moving, not sent
     * yet, or else the last one sent while the belt still follows it. Speeds and distances show
     * in [unitSystem]'s units. The [duration] ticks by [workoutClock] while it runs.
     */
    data class Normal(
        val speed: Speed,
        val duration: Duration,
        val distance: Distance,
        val numberOfSteps: UInt,
        val calories: Energy?,
        val startStopButtonState: StartStopButtonState,
        val canChangeSpeed: Boolean,
        val selectedSpeed: Speed?,
        val unitSystem: UnitSystem,
        val workoutClock: WorkoutClock?,
    ) : TreadmillView
}
