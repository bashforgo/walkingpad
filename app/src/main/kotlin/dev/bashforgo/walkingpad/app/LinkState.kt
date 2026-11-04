package dev.bashforgo.walkingpad.app

import android.content.res.Resources
import dev.bashforgo.walkingpad.lib.model.Status

/** What [Treadmill]'s link is doing. */
sealed interface LinkState {
    data object Stopped : LinkState

    data object Connecting : LinkState

    /** The link is down for [cause]; the next attempt comes a second later. */
    data class Down(val cause: Throwable) : LinkState

    /** Connected: polled, and requests can be sent. */
    data object Up : LinkState

    /** The text for the UI and the notification, with the current [status] if there is one. */
    fun description(resources: Resources, status: Status? = null): String = when (this) {
        Stopped -> resources.getString(R.string.link_stopped)

        Connecting -> resources.getString(R.string.link_connecting)

        is Down -> resources.getString(R.string.link_down, cause.message)

        Up -> if (status == null) {
            resources.getString(R.string.link_up)
        } else {
            resources.getString(R.string.link_up_status, status.beltState, status.speed.toString())
        }
    }
}
