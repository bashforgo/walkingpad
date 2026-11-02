package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration

/** What the [LinkService] is doing. */
sealed interface LinkState {
    data object Stopped : LinkState

    data object Connecting : LinkState

    /** The link is down for [cause]; the next attempt comes in [retryIn]. */
    data class Down(val cause: Throwable, val retryIn: Duration) : LinkState

    /** Connected; [status] is the latest poll, null until the first reply. */
    data class Up(val status: Status? = null) : LinkState

    val description: String
        get() = when (this) {
            Stopped -> "Not connected"

            Connecting -> "Connecting…"

            is Down -> "Link down (${cause.message}), retrying in $retryIn"

            is Up -> status?.let { status -> "${status.beltState}, ${status.speed}" }
                ?: "Connected"
        }
}
