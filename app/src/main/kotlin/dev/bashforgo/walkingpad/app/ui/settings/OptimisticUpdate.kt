package dev.bashforgo.walkingpad.app.ui.settings

import dev.bashforgo.walkingpad.lib.Reply
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * A written value shown over what was read, from the change until the treadmill's reply.
 * [asWriting] gives a screen state as it looks during a write. Writes launch in [scope].
 */
internal class OptimisticUpdate<T>(
    private val scope: CoroutineScope,
    private val asWriting: T.() -> T,
) {
    /** The latest write's update, until its reply. */
    private val pendingUpdate = MutableStateFlow<(T.() -> T)?>(null)

    /** Each of [states], with the pending update over it while a write is on. */
    fun over(states: Flow<T>): Flow<T> = states.combine(pendingUpdate) { state, pendingUpdate ->
        pendingUpdate?.invoke(state)?.asWriting() ?: state
    }

    /**
     * Shows [update] from the frame it was changed in, then [send]s it. Every outcome ends it: a
     * reply, never an exception. A later write's update outlasts this one's reply.
     */
    fun write(update: T.() -> T, send: suspend () -> Reply<*>) {
        pendingUpdate.value = update
        scope.launch {
            send()
            pendingUpdate.compareAndSet(update, null)
        }
    }
}
