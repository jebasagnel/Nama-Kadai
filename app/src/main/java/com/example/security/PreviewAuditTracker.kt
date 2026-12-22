package com.example.security

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class PreviewAuditEvent(
    val env: String = AuthEnvironmentGuard.ENV_AI_STUDIO_PREVIEW,
    val previewSessionId: String,
    val actionType: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val detail: String = ""
) {
    fun toFirestoreSessionDocument(serverTimestamp: Any): Map<String, Any> = buildMap {
        put("env", env)
        put("previewSessionId", previewSessionId)
        put("actionType", actionType.take(64))
        put("clientTimestampMillis", timestampMillis)
        put("timestamp", serverTimestamp)
        if (detail.isNotBlank()) {
            put("detail", detail.take(120))
        }
    }

    fun toFirestoreEventDocument(serverTimestamp: Any): Map<String, Any> = buildMap {
        put("env", env)
        put("previewSessionId", previewSessionId)
        put("actionType", actionType.take(64))
        put("clientTimestampMillis", timestampMillis)
        put("timestamp", serverTimestamp)
        if (detail.isNotBlank()) {
            put("detail", detail.take(120))
        }
    }
}

interface PreviewAuditTracker {
    fun recordAction(actionType: String, detail: String = "")
}

object NoOpPreviewAuditTracker : PreviewAuditTracker {
    override fun recordAction(actionType: String, detail: String) = Unit
}

/**
 * Records AI Studio preview sandbox actions strictly under `preview_audits/{sessionId}`
 * and never touches live `users/{uid}/orders` or `sales`.
 */
class FirestorePreviewAuditTracker(
    context: Context,
    private val sessionId: String,
    isAllowed: Boolean = AuthEnvironmentGuard.isCurrentBuildSandboxEnabled()
) : PreviewAuditTracker {

    init {
        require(isAllowed) {
            "FirestorePreviewAuditTracker is forbidden outside debug preview sandbox builds."
        }
        require(InputSanitizer.isValidDocumentId(sessionId)) {
            "Invalid previewSessionId for audit logging."
        }
    }

    private val appContext = context.applicationContext
    private val databaseId = appContext.getString(R.string.firestore_database_id)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun recordAction(actionType: String, detail: String) {
        if (!AuthEnvironmentGuard.isCurrentBuildSandboxEnabled()) return
        val cleanAction = InputSanitizer.sanitizeText(actionType, 64).ifBlank { "PREVIEW_ACTION" }
        val cleanDetail = InputSanitizer.sanitizeText(detail, 120)
        val event = PreviewAuditEvent(
            env = AuthEnvironmentGuard.ENV_AI_STUDIO_PREVIEW,
            previewSessionId = sessionId,
            actionType = cleanAction,
            timestampMillis = System.currentTimeMillis(),
            detail = cleanDetail
        )
        scope.launch {
            runCatching {
                val db = FirebaseFirestore.getInstance(databaseId)
                val sessionRef = db.collection(COLLECTION_PREVIEW_AUDITS).document(sessionId)
                withTimeoutOrNull(3000L) {
                    sessionRef.set(
                        event.toFirestoreSessionDocument(FieldValue.serverTimestamp()),
                        SetOptions.merge()
                    ).await()
                    sessionRef.collection(SUBCOLLECTION_EVENTS)
                        .add(event.toFirestoreEventDocument(FieldValue.serverTimestamp()))
                        .await()
                }
            }.onFailure { err ->
                Log.d("PreviewAudit", "Preview audit write skipped: ${err.javaClass.simpleName}")
            }
        }
    }

    companion object {
        const val COLLECTION_PREVIEW_AUDITS = "preview_audits"
        const val SUBCOLLECTION_EVENTS = "events"
    }
}
