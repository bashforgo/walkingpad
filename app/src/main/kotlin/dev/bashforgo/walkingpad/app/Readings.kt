package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.Status

/**
 * The latest [status] and [propertyValues] seen, kept while the link is down or not yet polled,
 * so what was last seen stays known. Each is null until the first one.
 */
data class Readings(val status: Status? = null, val propertyValues: PropertyValues? = null) {
    /** These readings after [linkState]: its status and property values, else these. */
    fun after(linkState: LinkState): Readings = if (linkState is LinkState.Up) {
        Readings(linkState.status ?: status, linkState.propertyValues ?: propertyValues)
    } else {
        this
    }
}
