package com.example.security

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

/**
 * Compile-time and defense-in-depth guard ensuring preview auth bypass can ONLY
 * activate in debug AI Studio preview builds and is impossible in `release` APKs.
 */
object AuthEnvironmentGuard {
    const val ENV_AI_STUDIO_PREVIEW = "ai_studio_preview"
    const val PREVIEW_SANDBOX_UID = "preview_sandbox_user"
    const val PREVIEW_SANDBOX_EMAIL = "preview@kadaiorder.local"
    const val PREVIEW_SANDBOX_DISPLAY_NAME = "Preview Owner"

    fun isSandboxAllowed(
        isDebugBuild: Boolean,
        sandboxFlagEnabled: Boolean
    ): Boolean = isDebugBuild && sandboxFlagEnabled

    fun isCurrentBuildSandboxEnabled(): Boolean =
        isSandboxAllowed(
            isDebugBuild = BuildConfig.DEBUG,
            sandboxFlagEnabled = BuildConfig.PREVIEW_SANDBOX_AUTH
        )
}

sealed interface AuthSession {
    data object SignedOut : AuthSession

    data class RealUser(
        val uid: String,
        val email: String,
        val displayName: String
    ) : AuthSession

    data class PreviewSandboxUser(
        val uid: String,
        val email: String,
        val displayName: String,
        val sessionId: String
    ) : AuthSession

    val uidOrNull: String?
        get() = when (this) {
            SignedOut -> null
            is RealUser -> uid
            is PreviewSandboxUser -> uid
        }

    val emailOrEmpty: String
        get() = when (this) {
            SignedOut -> ""
            is RealUser -> email
            is PreviewSandboxUser -> email
        }

    val displayNameOrEmpty: String
        get() = when (this) {
            SignedOut -> ""
            is RealUser -> displayName
            is PreviewSandboxUser -> displayName
        }

    val isPreviewSandbox: Boolean
        get() = this is PreviewSandboxUser
}

interface AuthGateway {
    val isSandboxMode: Boolean
    fun currentSession(): AuthSession
    fun observeSession(): Flow<AuthSession>
    fun currentPreviewSessionId(): String?
    suspend fun signOut(
        credentialManager: CredentialManager,
        context: Context,
        onBeforeFirebaseSignOut: suspend () -> Unit
    )
}

class RealFirebaseAuthGateway(
    private val auth: FirebaseAuth = Firebase.auth
) : AuthGateway {
    override val isSandboxMode: Boolean = false

    override fun currentSession(): AuthSession = auth.currentUser.toRealSession()

    override fun observeSession(): Flow<AuthSession> = callbackFlow {
        trySend(auth.currentUser.toRealSession())
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser.toRealSession())
        }
        auth.addAuthStateListener(listener)
        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    override fun currentPreviewSessionId(): String? = null

    override suspend fun signOut(
        credentialManager: CredentialManager,
        context: Context,
        onBeforeFirebaseSignOut: suspend () -> Unit
    ) {
        withContext(NonCancellable) {
            runCatching { onBeforeFirebaseSignOut() }
            runCatching {
                withTimeoutOrNull(1500L) {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                }
            }
            try {
                auth.signOut()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private fun FirebaseUser?.toRealSession(): AuthSession =
        if (this == null) {
            AuthSession.SignedOut
        } else {
            AuthSession.RealUser(
                uid = uid,
                email = email.orEmpty(),
                displayName = displayName.orEmpty()
            )
        }
}

/**
 * Debug/AI Studio preview-only gateway that skips the Google login gate cleanly while
 * recording session-scoped audit events and preventing writes to live Firestore collections.
 */
class PreviewSandboxAuthGateway internal constructor(
    initialSessionId: String = newSandboxSessionId(),
    private val auditTracker: PreviewAuditTracker = NoOpPreviewAuditTracker,
    isAllowed: Boolean = AuthEnvironmentGuard.isCurrentBuildSandboxEnabled()
) : AuthGateway {

    init {
        require(isAllowed) {
            "PreviewSandboxAuthGateway is forbidden in release builds."
        }
    }

    override val isSandboxMode: Boolean = true
    private var activeSessionId: String = initialSessionId
    private val sessionFlow = MutableStateFlow<AuthSession>(buildUser(initialSessionId))

    init {
        auditTracker.recordAction("PREVIEW_SESSION_START", "AI Studio preview auth bypass active")
    }

    override fun currentSession(): AuthSession = sessionFlow.value

    override fun observeSession(): Flow<AuthSession> = sessionFlow.asStateFlow()

    override fun currentPreviewSessionId(): String = activeSessionId

    override suspend fun signOut(
        credentialManager: CredentialManager,
        context: Context,
        onBeforeFirebaseSignOut: suspend () -> Unit
    ) {
        withContext(Dispatchers.Main.immediate + NonCancellable) {
            auditTracker.recordAction("PREVIEW_SESSION_RESET", "Reset preview sandbox session")
            runCatching { onBeforeFirebaseSignOut() }
            val nextSessionId = newSandboxSessionId()
            activeSessionId = nextSessionId
            sessionFlow.value = buildUser(nextSessionId)
        }
    }

    private fun buildUser(sessionId: String): AuthSession.PreviewSandboxUser =
        AuthSession.PreviewSandboxUser(
            uid = AuthEnvironmentGuard.PREVIEW_SANDBOX_UID,
            email = AuthEnvironmentGuard.PREVIEW_SANDBOX_EMAIL,
            displayName = AuthEnvironmentGuard.PREVIEW_SANDBOX_DISPLAY_NAME,
            sessionId = sessionId
        )

    companion object {
        fun newSandboxSessionId(): String =
            "preview_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    }
}

object AuthGatewayFactory {
    fun create(
        context: Context,
        isDebugBuild: Boolean = BuildConfig.DEBUG,
        sandboxFlagEnabled: Boolean = BuildConfig.PREVIEW_SANDBOX_AUTH,
        auth: FirebaseAuth = Firebase.auth
    ): Pair<AuthGateway, PreviewAuditTracker> {
        return if (AuthEnvironmentGuard.isSandboxAllowed(isDebugBuild, sandboxFlagEnabled)) {
            val sessionId = PreviewSandboxAuthGateway.newSandboxSessionId()
            val tracker = FirestorePreviewAuditTracker(
                context = context.applicationContext,
                sessionId = sessionId,
                isAllowed = true
            )
            PreviewSandboxAuthGateway(
                initialSessionId = sessionId,
                auditTracker = tracker,
                isAllowed = true
            ) to tracker
        } else {
            RealFirebaseAuthGateway(auth = auth) to NoOpPreviewAuditTracker
        }
    }
}
