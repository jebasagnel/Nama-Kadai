package com.example.data.firebase

import android.os.SystemClock

enum class SyncTrigger {
    APP_OPEN,
    FOREGROUND_RESUME,
    NETWORK_RECONNECT,
    MANUAL
}

/**
 * Coordinates automatic cloud sync verification + auth session refresh triggers
 * without making redundant network requests when the session is already synced and fresh.
 */
class SyncFreshnessPolicy(
    private val clockMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS
) {
    private val lock = Any()
    private var inFlight: Boolean = false
    private var needsVerification: Boolean = true
    private var hasVerifiedOnce: Boolean = false
    private var lastVerifiedAtMs: Long = -1L

    fun markDirty() {
        synchronized(lock) {
            needsVerification = true
        }
    }

    fun tryBegin(
        trigger: SyncTrigger,
        isOnline: Boolean,
        hasLocalPendingOrCached: Boolean = false
    ): Boolean {
        synchronized(lock) {
            if (inFlight) return false
            if (!isOnline && trigger != SyncTrigger.MANUAL) {
                needsVerification = true
                return false
            }
            if (trigger != SyncTrigger.MANUAL) {
                val forceForReconnect = trigger == SyncTrigger.NETWORK_RECONNECT
                val elapsed = if (lastVerifiedAtMs >= 0L) clockMs() - lastVerifiedAtMs else Long.MAX_VALUE
                val withinCooldown = hasVerifiedOnce && elapsed >= 0L && elapsed < cooldownMs
                if (!forceForReconnect && !hasLocalPendingOrCached && !needsVerification && withinCooldown) {
                    return false
                }
            }
            inFlight = true
            return true
        }
    }

    fun finish(success: Boolean) {
        synchronized(lock) {
            inFlight = false
            if (success) {
                hasVerifiedOnce = true
                needsVerification = false
                lastVerifiedAtMs = clockMs()
            } else {
                needsVerification = true
            }
        }
    }

    fun reset() {
        synchronized(lock) {
            inFlight = false
            needsVerification = true
            hasVerifiedOnce = false
            lastVerifiedAtMs = -1L
        }
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS: Long = 5L * 60L * 1000L
    }
}
