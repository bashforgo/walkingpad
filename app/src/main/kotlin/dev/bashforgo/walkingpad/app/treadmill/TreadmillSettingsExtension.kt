package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.WritableProperty
import dev.bashforgo.walkingpad.lib.legacy.LegacyParameters
import dev.bashforgo.walkingpad.lib.legacy.legacyParameters
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.properties
import dev.bashforgo.walkingpad.lib.setProperty
import dev.bashforgo.walkingpad.lib.speedSettingLimits
import dev.bashforgo.walkingpad.lib.status
import dev.bashforgo.walkingpad.lib.then
import dev.bashforgo.walkingpad.lib.unchecked.unchecked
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
    val reply = request("Read settings") { connection ->
        connection.properties(SETTING_PROPERTIES)
    }
    if (reply !is Reply.Received) return reply
    mutableSettings.value = reply.value
    readSpeedSettingLimits()
    return reply
}

/**
 * Sets [property] to [value], a speed setting within [speedSettingLimits], and keeps the
 * treadmill's echo in [settings]; a speed setting also reads [speedSettingLimits] again, as they
 * depend on it. An echo of another value, or none, reads [settings] again instead.
 */
suspend fun <T> Treadmill.setSetting(property: WritableProperty<T>, value: T): Reply<T> {
    val reply = request("Set $property to $value") { connection ->
        connection.setProperty(property, value, mutableSpeedSettingLimits.value)
    }
    when (reply) {
        Reply.Received(value) -> {
            mutableSettings.update { settings -> settings?.with(property, value) }
            if (value is TreadmillSpeed) readSpeedSettingLimits()
        }

        else -> readSettings()
    }
    return reply
}

/**
 * Sets the child lock, then reads the status, whose mode shows it ([Mode.CHILD_LOCK] while on): the
 * treadmill often leaves the property out of reads. [Reply.NotSent], with no status read, while
 * the belt runs.
 */
suspend fun Treadmill.setChildLock(isChildLockOn: Boolean): Reply<Status> =
    setSetting(Property.CHILD_LOCK, isChildLockOn).then {
        requestStatus("Read status", Connection::status)
    }

suspend fun Treadmill.turnOffChildLock(): Reply<Status> = setChildLock(false)

/** Everything the treadmill gives about itself, each null if its request got no reply. */
data class TreadmillDump(
    val deviceInfo: DeviceInfo?,
    val propertyValues: PropertyValues?,
    val legacyParameters: LegacyParameters?,
)

/**
 * Reads every property and the legacy parameters, next to the [deviceInfo] already known. Made
 * to be polled: no retries, so what the treadmill leaves out shows as missing until a later read.
 */
suspend fun Treadmill.readDump(): TreadmillDump = TreadmillDump(
    deviceInfo.value,
    request("Read every property") { connection ->
        connection.properties(Property.entries.toSet(), numberOfRetries = 0)
    }.valueOrNull(),
    request("Read legacy parameters") { connection ->
        connection.unchecked.legacyParameters()
    }.valueOrNull(),
)

private fun <T> Reply<T>.valueOrNull(): T? = (this as? Reply.Received)?.value

private suspend fun Treadmill.readSpeedSettingLimits() {
    val deviceInfo = deviceInfo.value ?: return
    val reply = request("Read speed setting limits") { connection ->
        connection.speedSettingLimits(deviceInfo)
    }
    if (reply is Reply.Received) mutableSpeedSettingLimits.value = reply.value
}

/** Every setting the settings screens show, but the child lock: the status shows it. */
private val SETTING_PROPERTIES: Set<Property<*>> = setOf(
    Property.PANEL,
    Property.MAXIMUM_WALKING_SPEED,
    Property.STARTUP_SPEED,
    Property.SENSITIVITY,
    Property.UNIT_SYSTEM,
    Property.MAXIMUM_SPEED,
    Property.NO_LOAD_STOP,
)
