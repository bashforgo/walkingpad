package dev.bashforgo.walkingpad.lib

import com.juul.kable.State
import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

// flatMapLatest is experimental.
@OptIn(ExperimentalCoroutinesApi::class)
class LinkTest {
    private val links = mutableListOf<Link>()

    @Test
    fun connectsAndStaysUpWhileRepliesCome() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { listOf(statusReply) })

        collectStatus(walkingPad.link())
        advanceTimeBy(60.seconds)

        assertEquals(listOf("Connecting", "Up"), links.map(Link::toString))
    }

    @Test
    fun reconnectsAfterTheLinkDrops() = runTest {
        val peripheral = fakePeripheral { listOf(statusReply) }
        val walkingPad = WalkingPad(peripheral)

        collectStatus(walkingPad.link())
        runCurrent()
        walkingPad.disconnect()
        advanceTimeBy(1.5.seconds)

        assertEquals(listOf("Connecting", "Up", "Down", "Connecting", "Up"), links.map(::kind))
        assertEquals("Connection lost", down().cause.message)
        assertEquals(2, peripheral.numberOfConnections)
    }

    @Test
    fun neverAsksForDeviceInfoOnReconnect() = runTest {
        val peripheral = fakePeripheral { listOf(statusReply) }
        val walkingPad = WalkingPad(peripheral)

        collectStatus(walkingPad.link())
        runCurrent()
        walkingPad.disconnect()
        advanceTimeBy(5.seconds)

        assertEquals(
            setOf(STATUS_COMMAND_BYTE),
            peripheral.writes.map(ByteArray::command).toSet()
        )
    }

    @Test
    fun reconnectsWhenRequestsGetNoReply() = runTest {
        val peripheral = fakePeripheral { emptyList() }

        collectStatus(WalkingPad(peripheral).link())
        // Polls go out from 0 s on, nothing replies; the reconnect comes after 7 s.
        advanceTimeBy(6.5.seconds)

        assertEquals(listOf("Connecting", "Up", "Down"), links.map(::kind))
        assertEquals("No reply for 6s", down().cause.message)
    }

    @Test
    fun staysUpWithoutRequests() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { emptyList() })

        backgroundScope.launch { walkingPad.link().collect(links::add) }
        advanceTimeBy(60.seconds)

        assertEquals(listOf("Connecting", "Up"), links.map(Link::toString))
    }

    @Test
    fun retriesEverySecondWhileConnectingFails() = runTest {
        val peripheral = fakePeripheral(failsToConnect = true) { emptyList() }

        backgroundScope.launch { WalkingPad(peripheral).link().collect(links::add) }
        advanceTimeBy(2.5.seconds)

        assertEquals(
            listOf("Connecting", "Down", "Connecting", "Down", "Connecting", "Down"),
            links.map(::kind)
        )
        assertEquals("Connecting failed", down().cause.message)
        assertEquals(3, peripheral.numberOfConnections)
    }

    @Test
    fun disconnectsWhenCollectionStops() = runTest {
        val walkingPad = WalkingPad(fakePeripheral { listOf(statusReply) })

        val collecting = backgroundScope.launch { walkingPad.link().collect(links::add) }
        runCurrent()
        collecting.cancel()
        runCurrent()

        assertIs<State.Disconnected>(walkingPad.connectionState.value)
    }

    // Collects the status of each connection, noting each link state.
    private fun TestScope.collectStatus(link: Flow<Link>) {
        backgroundScope.launch {
            link.onEach(links::add)
                .filterIsInstance<Link.Up>()
                .flatMapLatest { up -> up.connection.status() }
                .collect {}
        }
    }

    private fun down() = links.filterIsInstance<Link.Down>().first()

    private fun kind(link: Link) = link.toString().substringBefore("(")

    private fun TestScope.fakePeripheral(
        failsToConnect: Boolean = false,
        reply: (ByteArray) -> List<ByteArray>
    ) = FakePeripheral(
        backgroundScope.coroutineContext,
        failsToConnect = failsToConnect,
        reply = reply
    )
}
