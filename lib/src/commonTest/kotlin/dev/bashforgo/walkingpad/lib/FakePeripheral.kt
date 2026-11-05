package dev.bashforgo.walkingpad.lib

import com.juul.kable.Characteristic
import com.juul.kable.Descriptor
import com.juul.kable.DiscoveredService
import com.juul.kable.ExperimentalKableApi
import com.juul.kable.Identifier
import com.juul.kable.Peripheral
import com.juul.kable.State
import com.juul.kable.WriteType
import dev.bashforgo.walkingpad.lib.frames.Request
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

/**
 * A fake treadmill: each write gets the notifications [notificationsFor] gives on the notify
 * characteristic, later, as BLE does. A write [failure] picks fails instead. Without
 * [shouldStartNotifying], observing never starts. With [shouldFailToConnect], every connect fails.
 */
@OptIn(ExperimentalKableApi::class)
internal class FakePeripheral(
    context: CoroutineContext,
    private val failure: (ByteArray) -> Throwable? = { null },
    private val shouldStartNotifying: Boolean = true,
    private val shouldFailToConnect: Boolean = false,
    private val notificationsFor: (ByteArray) -> List<ByteArray>,
) : Peripheral {
    override val scope = CoroutineScope(context + SupervisorJob(context.job))
    override val state = MutableStateFlow<State>(State.Disconnected())
    override val services = MutableStateFlow<List<DiscoveredService>?>(null)
    override val identifier: Identifier get() = error("Not used")
    override val name: String? = null

    private val notifications = MutableSharedFlow<ByteArray>()
    private val written = mutableListOf<ByteArray>()
    var numberOfConnections = 0
        private set

    val writes: List<ByteArray> get() = written

    /** The frames written, to compare with [frames]. */
    val writtenFrames: List<List<Byte>> get() = written.map(ByteArray::asList)

    /** Runs [block] on a [Connection] through this fake. */
    suspend fun <T> withConnection(block: suspend Connection.() -> T): T =
        WalkingPad(this).withConnection { connection -> connection.block() }

    override suspend fun connect(): CoroutineScope {
        (state.value as? State.Connected)?.let { connected -> return connected.scope }
        numberOfConnections++
        check(!shouldFailToConnect) { "Connecting failed" }
        val connectionScope =
            CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext.job))
        state.value = State.Connected(connectionScope)
        return connectionScope
    }

    override suspend fun disconnect() {
        (state.value as? State.Connected)?.scope?.cancel()
        state.value = State.Disconnected()
    }

    override fun observe(
        characteristic: Characteristic,
        onSubscription: suspend () -> Unit,
    ): Flow<ByteArray> {
        require(characteristic == NOTIFY_CHARACTERISTIC) { "Observed $characteristic" }
        return if (shouldStartNotifying) {
            notifications.onSubscription { onSubscription() }
        } else {
            flow { awaitCancellation() }
        }
    }

    override suspend fun write(
        characteristic: Characteristic,
        data: ByteArray,
        writeType: WriteType,
    ) {
        require(characteristic == WRITE_CHARACTERISTIC) { "Wrote to $characteristic" }
        require(writeType == WriteType.WithoutResponse) { "Wrote $writeType" }
        val connectionScope =
            checkNotNull(state.value as? State.Connected) { "Not connected" }.scope
        failure(data)?.let { cause -> throw cause }
        written += data
        connectionScope.launch {
            notificationsFor(data).forEach { notification -> notifications.emit(notification) }
        }
    }

    override suspend fun maximumWriteValueLengthForType(writeType: WriteType): Int = 20

    override suspend fun rssi(): Int = error("Not used")

    override suspend fun read(characteristic: Characteristic): ByteArray = error("Not used")

    override suspend fun read(descriptor: Descriptor): ByteArray = error("Not used")

    override suspend fun write(descriptor: Descriptor, data: ByteArray) = error("Not used")

    override fun close() {
        scope.cancel()
    }
}

internal fun frames(vararg requests: Request) = requests.map { request -> request.frame.asList() }
