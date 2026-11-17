package dev.bashforgo.walkingpad.lib

import com.juul.kable.NotConnectedException
import com.juul.kable.Peripheral
import com.juul.kable.WriteType
import dev.bashforgo.walkingpad.lib.frames.Request
import io.github.oshai.kotlinlogging.KotlinLogging
import java.util.PriorityQueue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

/** Hands a connection's requests to its sender. */
internal class Transmitter(private val pendingWrites: SendChannel<PendingWrite>) {
    /**
     * Queues [request] and suspends until it's written, then replies with the number of frames
     * received before that: the ones that can't answer it. A caller that gives up tells the
     * sender so; that does nothing once the request is written.
     */
    suspend fun enqueue(request: Request): Reply<Int> {
        val waiter = CompletableDeferred<Reply<Int>>()
        try {
            /** The channel is unlimited, so only a closed one refuses. */
            val isClosed = pendingWrites.trySend(PendingWrite(request, waiter)).isClosed
            return if (isClosed) Reply.Disconnected else waiter.await()
        } finally {
            waiter.cancel()
        }
    }
}

/**
 * Writes what is enqueued on the returned [Transmitter] while [connectionScope] lasts, one request
 * at a time with a throttle interval after each: belt control first, then settings, then reads,
 * each in the order they came. A request equal to one already queued joins it; one whose callers
 * all gave up isn't written. Marks a request in flight in [traffic] before each write, and replies
 * to it with the number of frames as it was then. When the connection ends, replies
 * [Reply.Disconnected] to whatever is still queued; this also runs when the connection ended
 * before the loop started. The channel is closed first, so nothing gets in after the drain. What
 * came during the last throttle interval competes for each write too.
 */
internal fun transmitter(
    walkingPad: WalkingPad,
    connectionScope: CoroutineScope,
    traffic: MutableStateFlow<Traffic>,
): Transmitter {
    /** A canceled receive can drop the pending write it took; its caller must not wait forever. */
    val pendingWrites =
        Channel<PendingWrite>(Channel.UNLIMITED) { pendingWrite ->
            pendingWrite.waiter.complete(Reply.Disconnected)
        }
    val writeQueue = WriteQueue()
    connectionScope.launch {
        while (true) {
            if (writeQueue.isEmpty()) writeQueue.add(pendingWrites.receive())
            drainPendingWrites(pendingWrites, writeQueue)
            writeQueue.poll()?.let { item ->
                val wasWritten = maybeWrite(walkingPad.peripheral, item, traffic)
                if (wasWritten) delay(walkingPad.throttleInterval)
            }
        }
    }.invokeOnCompletion {
        pendingWrites.close()
        drainPendingWrites(pendingWrites, writeQueue)
        val numberOfFailedRequests = generateSequence(writeQueue::poll)
            .onEach { item -> item.complete(Reply.Disconnected) }
            .count()
        logger.debug { "Stopped sending; failed $numberOfFailedRequests queued requests" }
    }
    return Transmitter(pendingWrites)
}

/** A caller's [request] handed to the sender, which completes [waiter] once it's written. */
internal class PendingWrite(val request: Request, val waiter: CompletableDeferred<Reply<Int>>)

private fun drainPendingWrites(
    pendingWrites: ReceiveChannel<PendingWrite>,
    writeQueue: WriteQueue,
) {
    generateSequence { pendingWrites.tryReceive().getOrNull() }.forEach(writeQueue::add)
}

/**
 * Returns whether it tried to write: a request all its callers gave up on is dropped. Marks a
 * request in flight in [traffic] before writing, so a quick frame can't come before it, and takes
 * the number of frames in the same step. A failed write leaves it marked and replies
 * [Reply.NoReply] to its callers only; the connection decides whether it goes on. Writes without
 * response, as FE02 only supports that. A write that fails because the link dropped replies
 * [Reply.Disconnected] instead, as the link can drop before Kable ends the connection.
 */
private suspend fun maybeWrite(
    peripheral: Peripheral,
    item: WriteQueue.Item,
    traffic: MutableStateFlow<Traffic>,
): Boolean {
    if (item.waiters.all { waiter -> waiter.isCancelled }) {
        logger.atDebug {
            message = "Dropped; no caller waits for it any more"
            payload = item.request.logPayload()
        }
        return false
    }
    logger.atDebug {
        message = "Sent"
        payload = item.request.logPayload() + ("numberOfCallers" to item.waiters.size)
    }
    val numberOfEarlierFrames = traffic
        .updateAndGet { earlierTraffic -> earlierTraffic.copy(isRequestInFlight = true) }
        .numberOfFrames
    runCatching {
        peripheral.write(WRITE_CHARACTERISTIC, item.request.frame, WriteType.WithoutResponse)
    }.onSuccess {
        item.complete(Reply.Received(numberOfEarlierFrames))
    }.onFailure { cause ->
        logger.atWarn {
            message = "Not written"
            payload = item.request.logPayload()
            this.cause = cause
        }
        item.complete(if (cause is NotConnectedException) Reply.Disconnected else Reply.NoReply)
        if (cause is CancellationException) throw cause
    }
    return true
}

/** That many requests queued means falling that many throttle intervals behind. */
private const val NUMBER_OF_REQUESTS_TO_WARN = 5

/** Owned by the sender alone, so it needs no locking. */
private class WriteQueue {
    /** A [request] waiting to be written, [sequence]th in line, for the callers in [waiters]. */
    class Item(val request: Request, val sequence: Long) {
        val waiters = mutableListOf<CompletableDeferred<Reply<Int>>>()

        fun complete(reply: Reply<Int>) = waiters.forEach { waiter -> waiter.complete(reply) }
    }

    private val priorityQueue =
        PriorityQueue(compareBy<Item>({ item -> item.request.priority.rank }, Item::sequence))
    private val itemsByRequest = HashMap<Request, Item>()
    private var nextSequence = 0L

    fun isEmpty(): Boolean = priorityQueue.isEmpty()

    fun add(pendingWrite: PendingWrite) {
        val joined = pendingWrite.request in itemsByRequest
        itemsByRequest.getOrPut(pendingWrite.request) {
            Item(pendingWrite.request, nextSequence++).also(priorityQueue::add)
        }.waiters += pendingWrite.waiter
        logger.atTrace {
            message = if (joined) "Joined an equal queued request" else "Queued"
            payload = pendingWrite.request.logPayload() +
                ("numberOfQueuedRequests" to priorityQueue.size)
        }
        if (priorityQueue.size >= NUMBER_OF_REQUESTS_TO_WARN) {
            logger.warn { "${priorityQueue.size} requests queued; sending falls behind" }
        }
    }

    fun poll(): Item? = priorityQueue.poll()?.also { item -> itemsByRequest -= item.request }
}
