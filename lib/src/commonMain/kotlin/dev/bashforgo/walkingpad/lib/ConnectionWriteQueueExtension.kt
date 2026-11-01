package dev.bashforgo.walkingpad.lib

import com.juul.kable.NotConnectedException
import com.juul.kable.WriteType
import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.utilities.hex
import io.github.oshai.kotlinlogging.KLogger
import java.util.PriorityQueue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

/**
 * The default [WalkingPad.throttleInterval]. One frame per 1000 ms tick is known to
 * work; frames a few milliseconds apart can get lost.
 */
public val WalkingPad.Companion.DEFAULT_THROTTLE_INTERVAL: Duration get() = 200.milliseconds

/**
 * Queues [request] and suspends until it's written. Fails with [DisconnectedException] when the
 * connection has ended, or ends before it's written.
 */
internal suspend fun Connection.enqueue(request: Request) {
    transmitter.enqueue(request)
}

/** Hands a connection's requests to its sender; [writes] emits each request once written. */
internal class Transmitter(
    private val pendingWrites: SendChannel<PendingWrite>,
    val writes: SharedFlow<Request>
) {
    suspend fun enqueue(request: Request) {
        val written = CompletableDeferred<Unit>()
        try {
            pendingWrites.send(PendingWrite(request, written))
            written.await()
        } finally {
            // Tells the sender this caller gave up; does nothing once written.
            written.cancel()
        }
    }
}

/**
 * Writes what is enqueued on the returned [Transmitter] while [connectionScope] lasts, one request
 * at a time with a throttle interval after each: belt control first, then settings, then reads,
 * each in the order they came. A request equal to one already queued joins it; one whose callers
 * all gave up isn't written. When the connection ends, fails whatever is still queued.
 */
internal fun transmit(walkingPad: WalkingPad, connectionScope: CoroutineScope): Transmitter {
    // A cancelled receive can drop the pending write it took; its caller mustn't wait forever.
    val pendingWrites =
        Channel<PendingWrite>(Channel.UNLIMITED) { pendingWrite ->
            pendingWrite.written.completeExceptionally(DisconnectedException())
        }
    // Never holds up the sender: a listener that falls behind only misses writes.
    val writes = MutableSharedFlow<Request>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val writeQueue = WriteQueue(walkingPad.logger)
    connectionScope.launch {
        while (true) {
            if (writeQueue.isEmpty()) writeQueue.add(pendingWrites.receive())
            // What came during the last throttle interval competes for this write too.
            drainPendingWrites(pendingWrites, writeQueue)
            writeQueue.poll()?.let { item ->
                if (walkingPad.maybeWrite(item, writes)) delay(walkingPad.throttleInterval)
            }
        }
    }.invokeOnCompletion {
        // Also runs when the connection ended before the loop started. Closed first, so nothing
        // gets in after the drain.
        pendingWrites.close(DisconnectedException())
        drainPendingWrites(pendingWrites, writeQueue)
        generateSequence(writeQueue::poll).forEach { item -> item.fail(DisconnectedException()) }
    }
    return Transmitter(pendingWrites, writes)
}

/** A caller's [request] handed to the sender, which completes [written] once it's written. */
internal class PendingWrite(val request: Request, val written: CompletableDeferred<Unit>)

private fun drainPendingWrites(
    pendingWrites: ReceiveChannel<PendingWrite>,
    writeQueue: WriteQueue
) {
    generateSequence { pendingWrites.tryReceive().getOrNull() }.forEach(writeQueue::add)
}

// Returns whether it tried to write: a request all its callers gave up on is dropped. A written
// request goes to [writes]. A failed write fails its callers only; the connection decides whether
// it goes on.
private suspend fun WalkingPad.maybeWrite(
    item: WriteQueue.Item,
    writes: MutableSharedFlow<Request>
): Boolean {
    if (item.waiters.all { waiter -> waiter.isCancelled }) return false
    logger.atDebug {
        message = "Sent"
        payload = mapOf("hex" to hex(item.request.frame))
    }
    // FE02 only supports write without response.
    runCatching {
        peripheral.write(WRITE_CHARACTERISTIC, item.request.frame, WriteType.WithoutResponse)
    }.onSuccess {
        item.waiters.forEach { waiter -> waiter.complete(Unit) }
        writes.tryEmit(item.request)
    }.onFailure { cause ->
        // The link can drop before Kable ends the connection.
        item.fail(
            if (cause is NotConnectedException) {
                DisconnectedException(cause)
            } else {
                IllegalStateException("Not written: ${item.request}", cause)
            }
        )
        if (cause is CancellationException) throw cause
    }
    return true
}

// That many requests queued means falling that many throttle intervals behind.
private const val NUMBER_OF_REQUESTS_TO_WARN = 5

// Owned by the sender alone, so it needs no locking.
private class WriteQueue(private val logger: KLogger) {
    /** A [request] waiting to be written, [sequence]th in line, for the callers in [waiters]. */
    class Item(val request: Request, val sequence: Long) {
        val waiters = mutableListOf<CompletableDeferred<Unit>>()

        fun fail(cause: Throwable) = waiters.forEach { waiter ->
            waiter.completeExceptionally(cause)
        }
    }

    private val heap =
        PriorityQueue(compareBy<Item>({ item -> item.request.priority.rank }, Item::sequence))
    private val itemsByRequest = HashMap<Request, Item>()
    private var nextSequence = 0L

    fun isEmpty(): Boolean = heap.isEmpty()

    fun add(pendingWrite: PendingWrite) {
        itemsByRequest.getOrPut(pendingWrite.request) {
            Item(pendingWrite.request, nextSequence++).also(heap::add)
        }.waiters += pendingWrite.written
        if (heap.size >= NUMBER_OF_REQUESTS_TO_WARN) {
            logger.warn { "${heap.size} requests queued; sending falls behind" }
        }
    }

    fun poll(): Item? = heap.poll()?.also { item -> itemsByRequest -= item.request }
}
