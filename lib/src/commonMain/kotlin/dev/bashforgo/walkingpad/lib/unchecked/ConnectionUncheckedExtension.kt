package dev.bashforgo.walkingpad.lib.unchecked

import dev.bashforgo.walkingpad.lib.Connection

/**
 * The requests on this connection that skip the checks: the escape hatch from the checked
 * requests on [Connection], which check the treadmill's status or the value's limits before they
 * send. Each one's KDoc says what the treadmill then does.
 */
public val Connection.unchecked: UncheckedConnection get() = UncheckedConnection(this)

/** A [Connection]'s unchecked requests, as extensions. See [unchecked]. */
public class UncheckedConnection internal constructor(internal val connection: Connection)
