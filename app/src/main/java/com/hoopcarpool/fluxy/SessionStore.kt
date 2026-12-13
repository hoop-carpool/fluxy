package com.hoopcarpool.fluxy

/** Starts a session with the full TTL. */
data class StartSessionAction(val accountName: String) : BaseAction

/** Recomputes the remaining time from the session deadline. */
object TickSessionAction : BaseAction

/** Ends the session right now. */
object ExpireSessionAction : BaseAction

data class SessionState(
    val active: Boolean = false,
    val expiresAtMillis: Long = 0L,
    val remainingSeconds: Int = 0,
    val accountName: String = ""
)

/**
 * Store that holds a session with a time to live (TTL).
 *
 * The session stores an absolute deadline ([expiresAtMillis]). Every
 * [TickSessionAction] recomputes the remaining time from that deadline, so
 * emitting the tick many times at once is harmless: they all compute the same
 *remaining value. When the remaining time reaches zero, the session is no
* longer active.
 */
class SessionStore : FluxyStore<SessionState>(SessionState()) {

    override fun init() {
        reduce<StartSessionAction> {
            val now = System.currentTimeMillis()
            state.copy(
                active = true,
                expiresAtMillis = now + SESSION_TTL_SECONDS * 1000L,
                remainingSeconds = SESSION_TTL_SECONDS,
                accountName = it.accountName
            ).asNewState()
        }

        reduce<TickSessionAction> {
            if (state.active) {
                val now = System.currentTimeMillis()
                val remaining = ((state.expiresAtMillis - now) / 1000L).toInt().coerceAtLeast(0)
                if (remaining <= 0) {
                    state.copy(active = false, remainingSeconds = 0).asNewState()
                } else {
                    state.copy(remainingSeconds = remaining).asNewState()
                }
            }
        }

        reduce<ExpireSessionAction> {
            state.copy(active = false, remainingSeconds = 0).asNewState()
        }
    }

    companion object {
        const val SESSION_TTL_SECONDS = 30
    }
}