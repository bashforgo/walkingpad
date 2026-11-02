package dev.bashforgo.walkingpad.lib

import com.juul.kable.Peripheral
import kotlin.time.Duration

/**
 * The WalkingPad with this [macAddress] (`AA:BB:CC:DD:EE:FF`, any case), without a scan, e.g.
 * from a stored companion device association.
 *
 * @throws IllegalStateException if the device has no Bluetooth.
 */
public fun WalkingPad.Companion.fromMacAddress(
    macAddress: String,
    throttleInterval: Duration = DEFAULT_THROTTLE_INTERVAL
): WalkingPad = WalkingPad(Peripheral(macAddress, configurePeripheral), throttleInterval)
