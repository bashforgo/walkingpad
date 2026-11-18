package dev.bashforgo.walkingpad.app.ui.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.Phase

/** [phase] formatted for the link notification. */
fun formatPhase(resources: Resources, phase: Phase): String = when (phase) {
    Phase.Standby -> resources.getString(R.string.link_phase_standby)

    Phase.Ready -> resources.getString(R.string.link_phase_ready)

    is Phase.Countdown ->
        resources.getString(R.string.link_phase_countdown, phase.numberOfSecondsToStart)

    Phase.Running -> resources.getString(R.string.link_phase_running)

    Phase.RampingDown -> resources.getString(R.string.link_phase_ramping_down)

    Phase.Stopped -> resources.getString(R.string.link_phase_stopped)

    Phase.Cooldown -> resources.getString(R.string.link_phase_cooldown)

    Phase.SafetyPinOut -> resources.getString(R.string.link_phase_safety_pin_out)

    Phase.Calibrating -> resources.getString(R.string.link_phase_calibrating)

    Phase.ChildLocked -> resources.getString(R.string.link_phase_child_locked)

    is Phase.Unknown -> resources.getString(R.string.link_phase_unknown, phase.beltState)
}
