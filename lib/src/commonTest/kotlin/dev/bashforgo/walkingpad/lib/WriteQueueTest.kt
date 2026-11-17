@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import com.juul.kable.NotConnectedException
import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.modeRequest
import dev.bashforgo.walkingpad.lib.frames.propertiesRequest
import dev.bashforgo.walkingpad.lib.frames.propertyWriteRequest
import dev.bashforgo.walkingpad.lib.frames.speedRequest
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

private val speedRequest = speedRequest(speedOf(2.0))
private val modeRequest = modeRequest(Mode.MANUAL)
private val unitSystemWriteRequest = propertyWriteRequest(Property.UNIT_SYSTEM, 0u)
private val modeReadRequest = propertiesRequest(setOf(Property.MODE))
private val speedReadRequest = propertiesRequest(setOf(Property.SPEED))

/** The test scheduler's clock and runCurrent are experimental test APIs. */
@OptIn(ExperimentalCoroutinesApi::class)
class WriteQueueTest {
    private val writtenAt = mutableListOf<Long>()

    // Order

    @Test
    fun `sends control, then settings, then reads, each in the order they came`() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(statusRequest)
            enqueueAll(
                connection,
                modeReadRequest,
                unitSystemWriteRequest,
                speedRequest,
                speedReadRequest,
                modeRequest,
            )
        }

        assertEquals(
            frames(
                statusRequest,
                speedRequest,
                modeRequest,
                unitSystemWriteRequest,
                modeReadRequest,
                speedReadRequest,
            ),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun `keeps the order they came within a priority`() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)
        val reads = Property.entries.take(3).map { property -> propertiesRequest(setOf(property)) }

        walkingPad.withConnection { connection ->
            connection.enqueue(statusRequest)
            enqueueAll(connection, *reads.toTypedArray())
        }

        assertEquals(frames(statusRequest, *reads.toTypedArray()), peripheral.writtenFrames)
    }

    @Test
    fun `lets control overtake reads that came earlier`() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(statusRequest)
            coroutineScope {
                launch { connection.enqueue(modeReadRequest) }
                launch { connection.enqueue(speedReadRequest) }
                delay(100.milliseconds)
                launch { connection.enqueue(speedRequest) }
            }
        }

        assertEquals(
            frames(statusRequest, speedRequest, modeReadRequest, speedReadRequest),
            peripheral.writtenFrames,
        )
    }

    // Pacing

    @Test
    fun `sends at most one frame per throttle interval`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection { connection ->
            repeat(3) { index -> connection.enqueue(speedRequest(speedOf(2.0 + index))) }
        }

        assertEquals(listOf(0L, 200L, 400L), writtenAt)
    }

    @Test
    fun `uses the throttle interval it is given`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral(), 500.milliseconds)

        walkingPad.withConnection { connection ->
            repeat(3) { index -> connection.enqueue(speedRequest(speedOf(2.0 + index))) }
        }

        assertEquals(listOf(0L, 500L, 1000L), writtenAt)
    }

    @Test
    fun `sends at once after being idle`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection { connection ->
            connection.enqueue(speedRequest)
            delay(1000.milliseconds)
            connection.enqueue(modeRequest)
        }

        assertEquals(listOf(0L, 1000L), writtenAt)
    }

    @Test
    fun `spends no throttle interval on a dropped request`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection { connection ->
            connection.enqueue(speedRequest)
            val gaveUp = launch { connection.enqueue(statusRequest) }
            runCurrent()
            gaveUp.cancel()
            connection.enqueue(unitSystemWriteRequest)
            connection.enqueue(modeRequest)
        }

        assertEquals(listOf(0L, 200L, 400L), writtenAt)
    }

    // Merging

    @Test
    fun `sends a request queued twice once`() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(speedRequest)
            List(2) { async { connection.enqueue(statusRequest) } }.awaitAll()
        }

        assertEquals(frames(speedRequest, statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `sends a request again once the first was written`() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(statusRequest)
            connection.enqueue(statusRequest)
        }

        assertEquals(frames(statusRequest, statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `sends a merged request while one of its callers still waits`() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(speedRequest)
            val gaveUp = launch { connection.enqueue(statusRequest) }
            val waits = async { connection.enqueue(statusRequest) }
            runCurrent()
            gaveUp.cancel()
            waits.await()
        }

        assertEquals(frames(speedRequest, statusRequest), peripheral.writtenFrames)
    }

    // Giving up

    @Test
    fun `drops a request all its callers gave up on`() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            connection.enqueue(speedRequest)
            val gaveUp = List(2) { launch { connection.enqueue(statusRequest) } }
            runCurrent()
            gaveUp.forEach(Job::cancel)
            connection.enqueue(modeRequest)
        }

        assertEquals(frames(speedRequest, modeRequest), peripheral.writtenFrames)
    }

    // Failures

    @Test
    fun `replies NoReply only to the callers of a failed write`() = runTest {
        val peripheral = fakePeripheral { frame ->
            IllegalStateException("BLE").takeIf { frame.contentEquals(speedRequest.frame) }
        }
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            assertEquals(Reply.NoReply, connection.enqueue(speedRequest))
            assertEquals(Reply.Received(Unit), connection.enqueue(modeRequest))
        }

        assertEquals(frames(modeRequest), peripheral.writtenFrames)
    }

    @Test
    fun `replies Disconnected to what is queued on disconnect`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        walkingPad.withConnection { connection ->
            connection.enqueue(speedRequest)
            val queued = List(3) { async { connection.enqueue(modeReadRequest) } }
            runCurrent()
            walkingPad.disconnect()
            assertEquals(List(3) { Reply.Disconnected }, queued.awaitAll())
        }
    }

    @Test
    fun `replies Disconnected when the connection ended before sending started`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())
        val endedConnectionScope =
            CoroutineScope(StandardTestDispatcher(testScheduler) + Job()).apply { cancel() }

        val transmitter =
            transmitter(
                walkingPad,
                endedConnectionScope,
                MutableStateFlow(false),
                MutableStateFlow(0),
            )

        assertEquals(Reply.Disconnected, transmitter.enqueue(statusRequest))
    }

    @Test
    fun `awaits a reply from before the write`() = runTest {
        lateinit var connection: Connection
        val isRequestInFlightDuringWrites = mutableListOf<Boolean>()
        val peripheral = FakePeripheral(
            backgroundScope.coroutineContext,
            failure = {
                isRequestInFlightDuringWrites += connection.isRequestInFlight.value
                null
            },
        ) { listOf(statusFrame) }

        WalkingPad(peripheral).withConnection { connected ->
            connection = connected
            connected.status()
        }

        assertEquals(listOf(true), isRequestInFlightDuringWrites)
    }

    @Test
    fun `replies Disconnected at once on an ended connection`() = runTest {
        val walkingPad = WalkingPad(fakePeripheral())

        val ended = walkingPad.withConnection { connection ->
            connection.enqueue(speedRequest)
            connection
        }
        runCurrent()

        assertEquals(Reply.Disconnected, ended.enqueue(statusRequest))
    }

    @Test
    fun `sends on the next connection nothing queued on an ended one`() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        val ended = walkingPad.withConnection { connection ->
            connection.enqueue(speedRequest)
            connection
        }
        runCurrent()
        walkingPad.withConnection { connection ->
            ended.enqueue(unitSystemWriteRequest)
            connection.enqueue(modeRequest)
        }

        assertEquals(frames(speedRequest, modeRequest), peripheral.writtenFrames)
    }

    @Test
    fun `replies Disconnected when the link drops during a write`() = runTest {
        val peripheral = fakePeripheral { frame ->
            NotConnectedException().takeIf { frame.contentEquals(speedRequest.frame) }
        }

        peripheral.withConnection {
            assertEquals(Reply.Disconnected, enqueue(speedRequest))
        }
    }

    // Concurrency

    @Test
    fun `sends each of many requests from many threads once`() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral, 1.milliseconds)
        val requests = (0 until 100).map { tenths -> speedRequest(Speed(tenths.toUInt())) }

        walkingPad.withConnection { connection ->
            withContext(Dispatchers.Default) {
                requests.map { request -> async { connection.enqueue(request) } }.awaitAll()
            }
        }

        assertEquals(requests.size, peripheral.writes.size)
        assertEquals(frames(*requests.toTypedArray()).toSet(), peripheral.writtenFrames.toSet())
    }

    /** Sends no notifications; notes the virtual time of each written frame. */
    private fun TestScope.fakePeripheral(failure: (ByteArray) -> Throwable? = { null }) =
        FakePeripheral(backgroundScope.coroutineContext, failure = failure) {
            writtenAt += currentTime
            emptyList()
        }

    /** Queues all of [requests] at once and waits until they're written. */
    private suspend fun enqueueAll(connection: Connection, vararg requests: Request) =
        coroutineScope { requests.forEach { request -> launch { connection.enqueue(request) } } }
}
