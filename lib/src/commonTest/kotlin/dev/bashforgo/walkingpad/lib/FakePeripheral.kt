package dev.bashforgo.walkingpad.lib

import com.juul.kable.Characteristic
import com.juul.kable.Descriptor
import com.juul.kable.DiscoveredCharacteristic
import com.juul.kable.DiscoveredDescriptor
import com.juul.kable.DiscoveredService
import com.juul.kable.ExperimentalKableApi
import com.juul.kable.Identifier
import com.juul.kable.Peripheral
import com.juul.kable.State
import com.juul.kable.WriteType
import dev.bashforgo.walkingpad.lib.frames.Request
import kotlin.coroutines.CoroutineContext
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

/**
 * A fake treadmill: each connection discovers the next of [discoveries] (the last one repeats),
 * and each write gets the notifications [reply] gives as its reply on the notify characteristic,
 * later, as BLE does. A write [failure] picks fails instead. Without [startsNotifying], observing
 * never starts, as when Kable's JVM backend only logs a failure to enable notifications. With
 * [connectHangs], connecting never ends, as BlueZ's can when the device went away.
 */
@OptIn(ExperimentalKableApi::class)
internal class FakePeripheral(
    context: CoroutineContext,
    private val discoveries: List<List<DiscoveredService>> = listOf(walkingPadServices),
    private val failure: (ByteArray) -> Throwable? = { null },
    private val startsNotifying: Boolean = true,
    private val connectHangs: Boolean = false,
    private val reply: (ByteArray) -> List<ByteArray>
) : Peripheral {
    override val scope = CoroutineScope(context + SupervisorJob(context.job))
    override val state = MutableStateFlow<State>(State.Disconnected())
    override val services = MutableStateFlow<List<DiscoveredService>?>(null)
    override val identifier: Identifier get() = error("Not used")
    override val name: String? = null

    private val notifications = MutableSharedFlow<ByteArray>()
    private val written = mutableListOf<ByteArray>()
    private var connectionCount = 0

    val writes: List<ByteArray> get() = written

    /** The frames written, to compare with [frames]. */
    val writtenFrames: List<List<Byte>> get() = written.map(ByteArray::asList)
    val connections: Int get() = connectionCount

    /** Runs [block] on a [Connection] through this fake. */
    suspend fun <T> withConnection(block: suspend Connection.() -> T): T =
        WalkingPad(this).withConnection { connection -> connection.block() }

    override suspend fun connect(): CoroutineScope {
        (state.value as? State.Connected)?.let { connected -> return connected.scope }
        val connectionScope =
            CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext.job))
        if (connectHangs) {
            connectionCount++
            awaitCancellation()
        }
        services.value = discoveries[minOf(connectionCount, discoveries.lastIndex)]
        connectionCount++
        state.value = State.Connected(connectionScope)
        return connectionScope
    }

    override suspend fun disconnect() {
        (state.value as? State.Connected)?.scope?.cancel()
        services.value = null
        state.value = State.Disconnected()
    }

    override fun observe(
        characteristic: Characteristic,
        onSubscription: suspend () -> Unit
    ): Flow<ByteArray> {
        require(characteristic == NOTIFY_CHARACTERISTIC) { "Observed $characteristic" }
        return if (startsNotifying) {
            notifications.onSubscription { onSubscription() }
        } else {
            flow { awaitCancellation() }
        }
    }

    override suspend fun write(
        characteristic: Characteristic,
        data: ByteArray,
        writeType: WriteType
    ) {
        require(characteristic == WRITE_CHARACTERISTIC) { "Wrote to $characteristic" }
        require(writeType == WriteType.WithoutResponse) { "Wrote $writeType" }
        val connectionScope =
            checkNotNull(state.value as? State.Connected) { "Not connected" }.scope
        failure(data)?.let { cause -> throw cause }
        written += data
        connectionScope.launch {
            reply(data).forEach { notification -> notifications.emit(notification) }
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

/** Both WalkingPad characteristics, as service discovery finds them. */
internal val walkingPadServices: List<DiscoveredService> = listOf(
    FakeService(
        WALKINGPAD_SERVICE,
        listOf(FakeCharacteristic(NOTIFY_CHARACTERISTIC), FakeCharacteristic(WRITE_CHARACTERISTIC))
    )
)

internal class FakeService(
    override val serviceUuid: Uuid,
    override val characteristics: List<DiscoveredCharacteristic>
) : DiscoveredService

@OptIn(ExperimentalKableApi::class)
internal class FakeCharacteristic(characteristic: Characteristic) :
    DiscoveredCharacteristic,
    Characteristic by characteristic {
    override val descriptors: List<DiscoveredDescriptor> = emptyList()
    override val properties = Characteristic.Properties(0)
}
