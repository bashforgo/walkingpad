package dev.bashforgo.walkingpad.lib

import kotlin.time.Duration

/** The state of the link [WalkingPad.link] keeps up. */
public sealed interface Link {
    /** Connecting. */
    public data object Connecting : Link

    /** Connected: send through [connection] until the next [Link]. */
    public class Up internal constructor(public val connection: Connection) : Link {
        override fun toString(): String = "Up"
    }

    /**
     * Down for [cause]: connecting failed, or the link dropped or went silent. The next attempt
     * comes in [retryIn]. [numberOfFailures] counts the [Down]s in a row since the last [Up].
     */
    @ConsistentCopyVisibility
    public data class Down internal constructor(
        val cause: Throwable,
        val numberOfFailures: Int,
        val retryIn: Duration
    ) : Link
}
