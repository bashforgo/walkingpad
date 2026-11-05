package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.WritableProperty
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.properties
import dev.bashforgo.walkingpad.lib.setProperty
import dev.bashforgo.walkingpad.lib.speedSettingLimits
import dev.bashforgo.walkingpad.lib.status
import dev.bashforgo.walkingpad.lib.then
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The treadmill's settings: the latest [readSettings] that got a reply, and the writes since. */
val Treadmill.settings: StateFlow<PropertyValues?> get() = mutableSettings.asStateFlow()

/** What the speed settings can be set to, read with [settings] once the device info is known. */
val Treadmill.speedSettingLimits: StateFlow<SpeedSettingLimits?>
    get() = mutableSpeedSettingLimits.asStateFlow()

private val mutableSettings = MutableStateFlow<PropertyValues?>(null)

private val mutableSpeedSettingLimits = MutableStateFlow<SpeedSettingLimits?>(null)

/** Reads [settings], and [speedSettingLimits] if the device info is known. */
suspend fun Treadmill.readSettings(): Reply<PropertyValues> {
    val reply = request { connection -> connection.properties(SETTING_PROPERTIES) }
    if (reply is Reply.Received) {
        mutableSettings.value = reply.value
        readSpeedSettingLimits()
    }
    return reply
}

/**
 * Sets [property] to [value], a speed setting within [speedSettingLimits], and keeps the
 * treadmill's echo in [settings]; a speed setting also reads [speedSettingLimits] again, as they
 * depend on it. An echo of another value, or none, reads [settings] again instead.
 */
suspend fun <T> Treadmill.setSetting(property: WritableProperty<T>, value: T): Reply<T> {
    val reply = request { connection ->
        connection.setProperty(property, value, mutableSpeedSettingLimits.value)
    }
    if (reply == Reply.Received(value)) {
        mutableSettings.update { settings -> settings?.with(property, value) }
        if (value is Speed) readSpeedSettingLimits()
    } else {
        readSettings()
    }
    return reply
}

/**
 * Sets the child lock, then reads the status, which shows it as [Mode.CHILD_LOCK]: the treadmill
 * often leaves the property out of reads.
 */
suspend fun Treadmill.setChildLock(childLock: Boolean): Reply<Status> =
    setSetting(Property.CHILD_LOCK, childLock).then { requestStatus(Connection::status) }

suspend fun Treadmill.turnOffChildLock(): Reply<Status> = setChildLock(false)

private suspend fun Treadmill.readSpeedSettingLimits() {
    val deviceInfo = deviceInfo.value ?: return
    val reply = request { connection -> connection.speedSettingLimits(deviceInfo) }
    if (reply is Reply.Received) mutableSpeedSettingLimits.value = reply.value
}

// Every setting the settings screen shows, but the child lock: the status shows it.
private val SETTING_PROPERTIES: Set<Property<*>> = setOf(
    Property.PANEL,
    Property.MAX_WALKING_SPEED,
    Property.STARTUP_SPEED,
    Property.SENSITIVITY,
    Property.UNIT_SYSTEM,
    Property.MAX_SPEED,
)
