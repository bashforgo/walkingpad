package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.Link

/** What [Treadmill]'s link is doing. */
sealed interface LinkState {
    data object NotRunning : LinkState

    data object Connecting : LinkState

    /** The link is down for [cause]; the next attempt comes a second later. */
    data class Down(val cause: Throwable) : LinkState

    /** Connected: polled, and requests can be sent. */
    data object Up : LinkState

    companion object {
        fun fromLink(link: Link): LinkState = when (link) {
            Link.Connecting -> Connecting
            is Link.Down -> Down(link.cause)
            is Link.Up -> Up
        }
    }
}
