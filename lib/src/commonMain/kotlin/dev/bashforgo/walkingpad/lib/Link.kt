package dev.bashforgo.walkingpad.lib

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
     * comes a second later.
     */
    @ConsistentCopyVisibility
    public data class Down internal constructor(val cause: Throwable) : Link
}
