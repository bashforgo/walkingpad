package dev.bashforgo.walkingpad.lib

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * One link to [walkingPad], from connecting until it drops or [WalkingPad.disconnect] ends it.
 * The capabilities (status, start, settings, …) are extensions on it.
 *
 * Once it has ended, every request on it returns [Reply.Disconnected]. A reconnect gives a new
 * [Connection], so nothing sent on an old one reaches the treadmill later.
 */
public class Connection internal constructor(
    public val walkingPad: WalkingPad,
    /** Canceled when the connection ends. */
    internal val scope: CoroutineScope,
    internal val transmitter: Transmitter,
    internal val listener: Listener,
    /**
     * The frames received and whether a request was written since the last one came. Set at the
     * source, so no write or frame is missed, however late someone starts watching.
     */
    internal val traffic: StateFlow<Traffic>,
)

/** Connecting failed because the link dropped before the [Connection] was up. */
public class DisconnectedException internal constructor(cause: Throwable? = null) :
    IllegalStateException("Disconnected", cause)
