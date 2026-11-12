package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Instant

/** The state next after [status], received at [at]. */
internal fun TreadmillState.received(status: Status, at: Instant): TreadmillState =
    next(TreadmillInput.StatusReceived(status, at))

/** The state next after a property poll that returned [propertyValues]. */
internal fun TreadmillState.polled(propertyValues: PropertyValues): TreadmillState =
    next(TreadmillInput.PropertiesPolled(propertyValues))

/** The state next after a link change. */
internal fun TreadmillState.linkChanged(): TreadmillState = next(TreadmillInput.LinkChanged)
