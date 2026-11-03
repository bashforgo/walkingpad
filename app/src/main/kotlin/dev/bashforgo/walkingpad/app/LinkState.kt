package dev.bashforgo.walkingpad.app

import android.content.res.Resources
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.Status

/** What the [LinkService] is doing. */
sealed interface LinkState {
    data object Stopped : LinkState

    data object Connecting : LinkState

    /** The link is down for [cause]; the next attempt comes a second later. */
    data class Down(val cause: Throwable) : LinkState

    /**
     * Connected; [status] and [propertyValues] are the latest polls, null until the first reply.
     * A property the treadmill left out of the latest reply is missing.
     */
    data class Up(val status: Status? = null, val propertyValues: PropertyValues? = null) :
        LinkState

    /** Whether the link is up and polled: the status is current, and requests can be sent. */
    val isLive: Boolean get() = this is Up && status != null

    /** The text for the UI and the notification. */
    fun description(resources: Resources): String = when (this) {
        Stopped -> resources.getString(R.string.link_stopped)

        Connecting -> resources.getString(R.string.link_connecting)

        is Down -> resources.getString(R.string.link_down, cause.message)

        is Up -> status?.let { status ->
            resources.getString(R.string.link_up_status, status.beltState, status.speed.toString())
        } ?: resources.getString(R.string.link_up)
    }
}
