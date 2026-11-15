package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Instant

/**
 * Everything folded into [TreadmillState] ([TreadmillState.next]): what the treadmill said, and
 * the one thing the app keeps of its own requests, the speed it asked for.
 */
sealed interface TreadmillInput {
    /** A status, polled or as a reply, received at [at]. */
    data class StatusReceived(val status: Status, val at: Instant) : TreadmillInput

    data class PropertiesPolled(val propertyValues: PropertyValues) : TreadmillInput

    /** The link went down, or came up again. */
    data object LinkChanged : TreadmillInput

    /** The app sent [speed]. */
    data class SpeedRequested(val speed: TreadmillSpeed) : TreadmillInput
}
