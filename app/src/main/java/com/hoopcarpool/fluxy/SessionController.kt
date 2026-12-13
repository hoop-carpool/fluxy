package com.hoopcarpool.fluxy

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Owns the session lifecycle.
 *
 * [start] begins a session with the full TTL and runs the countdown in the
 * given [scope]: one tick is emitted every second. The tick is idempotent —
 * the store recomputes the remaining time from the session deadline — so even
 * if several ticks are emitted at once, the result is correct. When the time
 * reaches zero, the logged account is removed. Views only observe the store,
 * they never dispatch the tick themselves.
 */
class SessionController(
    private val dispatcher: Dispatcher,
    private val sessionStore: SessionStore
) {

    private var tickJob: Job? = null

    /** Starts a session and runs the countdown until it expires. */
    fun start(scope: CoroutineScope, accountName: String) {
        dispatcher.dispatch(StartSessionAction(accountName))

        // Best effort to keep a single countdown. Even if several loops run,
        // the store recomputes the remaining time from the deadline, so the
        // state stays correct.
        tickJob?.cancel()
        tickJob = scope.launch {
            while (sessionStore.state.active) {
                delay(1_000)
                dispatcher.dispatch(TickSessionAction)
            }
            // The session expired: remove the logged account.
            dispatcher.dispatch(ClearAccountAction)
        }
    }

    /** Stops the countdown. */
    fun stop() {
        tickJob?.cancel()
        tickJob = null
    }
}