package com.example.security

import android.os.SystemClock

/**
 * Lightweight client-side brute-force throttle for local PIN verification flows.
 */
class PinAttemptLimiter(
    private val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
    private val cooldownMillis: Long = DEFAULT_COOLDOWN_MS,
    private val elapsedRealtimeMs: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private var consecutiveFailures = 0
    private var lockedUntilElapsedMs = 0L

    fun isLockedOut(): Boolean {
        val now = elapsedRealtimeMs()
        if (lockedUntilElapsedMs > now) return true
        if (lockedUntilElapsedMs > 0L && now >= lockedUntilElapsedMs) {
            lockedUntilElapsedMs = 0L
            consecutiveFailures = 0
        }
        return false
    }

    fun remainingCooldownSeconds(): Int {
        val remainingMs = (lockedUntilElapsedMs - elapsedRealtimeMs()).coerceAtLeast(0L)
        return if (remainingMs <= 0L) 0 else ((remainingMs + 999L) / 1000L).toInt()
    }

    fun recordFailure(): Boolean {
        consecutiveFailures += 1
        if (consecutiveFailures >= maxAttempts) {
            lockedUntilElapsedMs = elapsedRealtimeMs() + cooldownMillis
            return true
        }
        return false
    }

    fun reset() {
        consecutiveFailures = 0
        lockedUntilElapsedMs = 0L
    }

    companion object {
        const val DEFAULT_MAX_ATTEMPTS = 5
        const val DEFAULT_COOLDOWN_MS = 30_000L
    }
}
