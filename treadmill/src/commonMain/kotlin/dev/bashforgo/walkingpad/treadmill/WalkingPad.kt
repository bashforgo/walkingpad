package dev.bashforgo.walkingpad.treadmill

import com.juul.kable.Advertisement
import com.juul.kable.Peripheral
import com.juul.kable.Scanner
import com.juul.kable.State
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * A KingSmith WalkingPad treadmill reachable over BLE.
 *
 * Wraps a Kable [Peripheral]; protocol commands and status parsing are added on top of this.
 */
public class WalkingPad(
    advertisement: Advertisement,
) : AutoCloseable {
    private val peripheral = Peripheral(advertisement)

    public val name: String? = advertisement.name

    public val connectionState: StateFlow<State> = peripheral.state

    public suspend fun connect() {
        peripheral.connect()
    }

    public suspend fun disconnect() {
        peripheral.disconnect()
    }

    override fun close() {
        peripheral.close()
    }

    public companion object {
        /**
         * Advertisements from nearby BLE devices.
         *
         * Not yet filtered to WalkingPads; that needs the protocol.
         */
        public fun scan(): Flow<Advertisement> = Scanner().advertisements
    }
}
