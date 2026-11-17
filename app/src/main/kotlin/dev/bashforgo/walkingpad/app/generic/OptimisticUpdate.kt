package dev.bashforgo.walkingpad.app.generic

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * A written value shown over what was read, from its write until its send returns.
 * [asWriting] gives a screen state as it looks during a write. Writes launch in [scope].
 */
class OptimisticUpdate<T>(private val scope: CoroutineScope, private val asWriting: T.() -> T) {
    /** The latest write's update, until its send returns. */
    private val pendingUpdate = MutableStateFlow<(T.() -> T)?>(null)

    /** Each of [states], with the pending update over it while a write is on. */
    fun over(states: Flow<T>): Flow<T> = states.combine(pendingUpdate) { state, pendingUpdate ->
        pendingUpdate?.invoke(state)?.asWriting() ?: state
    }

    /**
     * Shows [update] from now on, then [send]s it, until [send] returns. [send] must not throw:
     * it returns whatever comes of it, as a request's reply does. A later write's update outlasts
     * this one's send.
     */
    fun write(update: T.() -> T, send: suspend () -> Unit) {
        pendingUpdate.value = update
        scope.launch {
            send()
            pendingUpdate.compareAndSet(update, null)
        }
    }
}
