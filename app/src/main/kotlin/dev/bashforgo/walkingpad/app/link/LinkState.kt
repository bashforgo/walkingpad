package dev.bashforgo.walkingpad.app.link

import dev.bashforgo.walkingpad.app.treadmill.Treadmill

/** What [Treadmill]'s link is doing. */
sealed interface LinkState {
    data object Stopped : LinkState

    data object Connecting : LinkState

    /** The link is down for [cause]; the next attempt comes a second later. */
    data class Down(val cause: Throwable) : LinkState

    /** Connected: polled, and requests can be sent. */
    data object Up : LinkState
}
