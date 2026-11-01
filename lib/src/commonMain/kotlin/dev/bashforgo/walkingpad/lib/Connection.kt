package dev.bashforgo.walkingpad.lib

import kotlinx.coroutines.CoroutineScope

/**
 * One link to [walkingPad], from connecting until it drops or [WalkingPad.disconnect] ends it.
 * The capabilities (status, start, settings, …) are extensions on it.
 *
 * Once it has ended, every request on it fails with [DisconnectedException], and [status]
 * completes. A reconnect gives a new [Connection], so nothing sent on an old one reaches the
 * treadmill later.
 */
public class Connection internal constructor(
    public val walkingPad: WalkingPad,
    // Canceled when the connection ends.
    internal val scope: CoroutineScope,
    internal val transmitter: Transmitter,
    internal val listener: Listener
)

/** A request failed because its [Connection] ended before it was written. */
public class DisconnectedException internal constructor(cause: Throwable? = null) :
    IllegalStateException("Disconnected", cause)
