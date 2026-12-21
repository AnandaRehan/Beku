package com.ehan.beku.data

/** What the watcher currently sees about an app it is waiting to re-freeze. */
data class AppPresence(
    val processAlive: Boolean,
    val inRecents: Boolean,
)

enum class RefreezeDecision { WAIT, FREEZE }

/**
 * Decides when an app opened from the frozen room should be frozen again.
 *
 * A short grace period after the watch starts keeps the app from being frozen
 * while it is still launching. After that it is frozen as soon as its process
 * dies or its task is removed from recent apps. If the app was never seen at
 * all (the launch failed), it is restored to frozen after [launchTimeoutMs].
 */
class RefreezeTracker(
    private val graceMs: Long = GRACE_MS,
    private val launchTimeoutMs: Long = LAUNCH_TIMEOUT_MS,
    private val maxWaitMs: Long = MAX_WAIT_MS,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val startedAt = clock()
    private var everSeen = false

    fun observe(presence: AppPresence): RefreezeDecision {
        val alive = presence.processAlive || presence.inRecents
        if (alive) everSeen = true
        val elapsed = clock() - startedAt
        return when {
            // The launch has not shown any trace yet: wait a little longer
            // before deciding it failed and restoring the frozen state.
            !everSeen -> if (elapsed >= launchTimeoutMs) {
                RefreezeDecision.FREEZE
            } else {
                RefreezeDecision.WAIT
            }

            // Give the app time to finish launching before watching for exit.
            elapsed < graceMs -> RefreezeDecision.WAIT

            // Still running and still in recents.
            presence.processAlive && presence.inRecents -> RefreezeDecision.WAIT

            // Process died or its card was removed from recents.
            else -> RefreezeDecision.FREEZE
        }
    }

    /** True once the watch has been running for too long and should be dropped. */
    fun isExpired(): Boolean = clock() - startedAt > maxWaitMs

    companion object {
        const val GRACE_MS = 10_000L
        const val LAUNCH_TIMEOUT_MS = 60_000L
        const val MAX_WAIT_MS = 6 * 60 * 60 * 1000L
    }
}
