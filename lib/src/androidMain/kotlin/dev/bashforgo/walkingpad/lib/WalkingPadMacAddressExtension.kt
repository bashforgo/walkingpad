package dev.bashforgo.walkingpad.lib

import com.juul.kable.Peripheral
import kotlin.time.Duration

/**
 * The WalkingPad with this [macAddress] (`AA:BB:CC:DD:EE:FF`, any case), without a scan, e.g.
 * from a stored companion device association. It connects with Android's autoConnect: connecting
 * waits, with no time limit, until the treadmill is in range.
 *
 * Once services are discovered, it requests the largest MTU: Android starts at the default MTU, 20
 * bytes per notification, and the treadmill puts several frames into one notification, so
 * everything past byte 20 would be lost.
 *
 * @throws IllegalStateException if the device has no Bluetooth.
 */
public fun WalkingPad.Companion.fromMacAddress(
    macAddress: String,
    throttleInterval: Duration = DEFAULT_THROTTLE_INTERVAL,
): WalkingPad = WalkingPad(
    Peripheral(macAddress) {
        configurePeripheral()
        autoConnectIf { true }
        onServicesDiscovered { requestMtu(MAXIMUM_MTU) }
    },
    throttleInterval,
)

/** The most Android asks for; the treadmill answers with its own maximum. */
private const val MAXIMUM_MTU = 517
