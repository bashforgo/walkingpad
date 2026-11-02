package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.model.Status

/** What the [LinkService] is doing. */
sealed interface LinkState {
    data object Stopped : LinkState

    data object Connecting : LinkState

    /** The link is down for [cause]; the next attempt comes a second later. */
    data class Down(val cause: Throwable) : LinkState

    /** Connected; [status] is the latest poll, null until the first reply. */
    data class Up(val status: Status? = null) : LinkState

    val description: String
        get() = when (this) {
            Stopped -> "Not connected"

            Connecting -> "Connecting…"

            is Down -> "Link down (${cause.message}), retrying"

            is Up -> status?.let { status -> "${status.beltState}, ${status.speed}" }
                ?: "Connected"
        }
}
