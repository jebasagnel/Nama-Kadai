package com.example.security

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SettingsAuthSession(
    val uid: String,
    val grantedAtElapsedMs: Long
)

/**
 * Manages the temporary 15-minute Settings authorization window.
 *
 * Rules:
 * - Bound strictly to a Firebase `uid`.
 * - Fixed 15-minute validity measured using monotonic elapsed time (`elapsedRealtime()`),
 *   immune to wall-clock manipulation and not extended by clicks, navigation, or backgrounding.
 * - Immediately invalidated on explicit logout, account switch, or auth invalidation.
 */
class SettingsSessionManager(
    private val clockMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val timeoutMs: Long = SETTINGS_TIMEOUT_MS
) {
    private val lock = Any()
    private val _session = MutableStateFlow<SettingsAuthSession?>(null)
    val session: StateFlow<SettingsAuthSession?> = _session.asStateFlow()

    fun grant(uid: String) {
        if (uid.isBlank()) return
        synchronized(lock) {
            _session.value = SettingsAuthSession(
                uid = uid,
                grantedAtElapsedMs = clockMs()
            )
        }
    }

    fun isAuthorized(uid: String?): Boolean {
        if (uid.isNullOrBlank()) return false
        synchronized(lock) {
            val current = _session.value ?: return false
            if (current.uid != uid) {
                _session.value = null
                return false
            }
            val elapsed = clockMs() - current.grantedAtElapsedMs
            if (elapsed < 0L || elapsed >= timeoutMs) {
                _session.value = null
                return false
            }
            return true
        }
    }

    fun remainingMillis(uid: String?): Long {
        if (uid.isNullOrBlank()) return 0L
        synchronized(lock) {
            val current = _session.value ?: return 0L
            if (current.uid != uid) return 0L
            val elapsed = clockMs() - current.grantedAtElapsedMs
            if (elapsed < 0L || elapsed >= timeoutMs) {
                _session.value = null
                return 0L
            }
            return (timeoutMs - elapsed).coerceAtLeast(0L)
        }
    }

    fun invalidate() {
        synchronized(lock) {
            _session.value = null
        }
    }

    fun onAuthUidChanged(currentUid: String?) {
        synchronized(lock) {
            val existing = _session.value
            if (currentUid.isNullOrBlank() || (existing != null && existing.uid != currentUid)) {
                _session.value = null
            }
        }
    }

    companion object {
        const val SETTINGS_TIMEOUT_MS: Long = 15L * 60L * 1000L
    }
}

val AppSettingsSessionManager: SettingsSessionManager by lazy { SettingsSessionManager() }

/**
 * Ensures explicit logout disables silent one-tap auto-select on the next login attempt
 * so switching or re-authenticating the same Google account requires fresh authentication.
 */
object AuthSessionCoordinator {
    @Volatile
    private var requireInteractiveLogin: Boolean = false

    fun markExplicitLogout() {
        requireInteractiveLogin = true
        AppSettingsSessionManager.invalidate()
    }

    fun onInteractiveSignInSucceeded() {
        requireInteractiveLogin = false
    }

    fun shouldSkipAutoSignIn(): Boolean = requireInteractiveLogin

    internal fun resetForTest() {
        requireInteractiveLogin = false
    }
}
