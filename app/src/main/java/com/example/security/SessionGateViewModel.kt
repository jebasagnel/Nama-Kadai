package com.example.security

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory (non-persisted) session lock state for the current app process.
 * Defaults to `false` on every fresh process launch and becomes `true` only
 * after successful Google sign-in or unlock verification.
 */
class SessionGateViewModel : ViewModel() {
    private val _isSessionUnlocked = MutableStateFlow(false)
    val isSessionUnlocked: StateFlow<Boolean> = _isSessionUnlocked.asStateFlow()

    private val _pendingPasswordResetPrompt = MutableStateFlow(false)
    val pendingPasswordResetPrompt: StateFlow<Boolean> = _pendingPasswordResetPrompt.asStateFlow()

    fun unlockSession(promptPasswordReset: Boolean = false) {
        _pendingPasswordResetPrompt.value = promptPasswordReset
        _isSessionUnlocked.value = true
    }

    fun dismissPasswordResetPrompt() {
        _pendingPasswordResetPrompt.value = false
    }

    fun lockSession() {
        _isSessionUnlocked.value = false
        _pendingPasswordResetPrompt.value = false
    }
}
