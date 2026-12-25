package com.example.data.firebase

import com.example.data.local.OrderRecordDao
import com.example.data.local.OrderSyncErrorCode
import com.example.data.local.OrderSyncState
import com.example.data.model.OrderStatus
import com.example.data.model.RestaurantOrder
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface PendingOrderUpsertOutcome {
    data object Synced : PendingOrderUpsertOutcome
    data class PermissionDenied(val error: Throwable) : PendingOrderUpsertOutcome
    data class TransientFailure(val error: Throwable) : PendingOrderUpsertOutcome
    data class NonTransientFailure(val error: Throwable) : PendingOrderUpsertOutcome
}

interface PendingOrderRemoteGateway {
    fun currentUserId(): String?
    suspend fun refreshAuthSession(forceTokenRefresh: Boolean): Result<Unit>
    suspend fun upsertCompletedOrderIdempotently(
        uid: String,
        order: RestaurantOrder
    ): PendingOrderUpsertOutcome
}

data class ReplaySyncResult(
    val attemptedCount: Int = 0,
    val syncedCount: Int = 0,
    val remainingPendingCount: Int = 0,
    val transientFailureCount: Int = 0,
    val nonTransientFailureCount: Int = 0,
    val permissionDenied: Boolean = false,
    val unauthenticated: Boolean = false,
    val lastErrorCode: String = OrderSyncErrorCode.NONE,
    val lastErrorReason: String = ""
) {
    val isCaughtUp: Boolean
        get() = !unauthenticated &&
            !permissionDenied &&
            transientFailureCount == 0 &&
            nonTransientFailureCount == 0 &&
            remainingPendingCount == 0

    val needsAttention: Boolean
        get() = unauthenticated ||
            permissionDenied ||
            (remainingPendingCount > 0 && syncedCount == 0 && transientFailureCount == 0)
}

/**
 * Coordinates durable, idempotent replay of locally settled Room orders (`syncPending = 1`)
 * without overwriting local state, dropping failures silently, or issuing unbounded auth refreshes.
 */
object OrderReplaySyncEngine {
    const val DEFAULT_BATCH_SIZE = 20
    private const val MAX_ERROR_REASON_LEN = 200
    private const val MSG_UNAUTHENTICATED = "Sign in again to resume syncing pending bills"
    private const val MSG_PERMISSION_DENIED = "Cloud permission denied. Please sign in again"
    private const val MSG_TRANSIENT_DEFAULT = "Network unavailable. Will retry automatically"
    private const val MSG_NON_TRANSIENT_DEFAULT = "Could not sync this bill. Review and retry"

    private val replayMutex = Mutex()

    suspend fun replayPendingOrders(
        dao: OrderRecordDao,
        gateway: PendingOrderRemoteGateway,
        batchSize: Int = DEFAULT_BATCH_SIZE,
        targetOrderId: String? = null,
        expectedUid: String? = null,
        nowMillis: () -> Long = { System.currentTimeMillis() }
    ): ReplaySyncResult {
        val fallbackUid = expectedUid?.trim().orEmpty()
        val initialUid = gateway.currentUserId()?.trim().orEmpty()
        if (initialUid.isEmpty()) {
            val remaining = if (fallbackUid.isNotEmpty()) {
                val attemptAt = nowMillis()
                dao.markUserPendingOrdersFailure(
                    uid = fallbackUid,
                    syncState = OrderSyncState.NEEDS_ATTENTION,
                    errorCode = OrderSyncErrorCode.UNAUTHENTICATED,
                    errorReason = MSG_UNAUTHENTICATED,
                    attemptedAtMillis = attemptAt
                )
                dao.countPendingSyncOrders(fallbackUid)
            } else {
                0
            }
            return ReplaySyncResult(
                remainingPendingCount = remaining,
                unauthenticated = true,
                lastErrorCode = OrderSyncErrorCode.UNAUTHENTICATED,
                lastErrorReason = MSG_UNAUTHENTICATED
            )
        }

        return replayMutex.withLock {
            val uid = gateway.currentUserId()?.trim().orEmpty()
            if (uid.isEmpty()) {
                val attemptAt = nowMillis()
                val scopedUid = fallbackUid.ifEmpty { initialUid }
                dao.markUserPendingOrdersFailure(
                    uid = scopedUid,
                    syncState = OrderSyncState.NEEDS_ATTENTION,
                    errorCode = OrderSyncErrorCode.UNAUTHENTICATED,
                    errorReason = MSG_UNAUTHENTICATED,
                    attemptedAtMillis = attemptAt
                )
                return@withLock ReplaySyncResult(
                    remainingPendingCount = dao.countPendingSyncOrders(scopedUid),
                    unauthenticated = true,
                    lastErrorCode = OrderSyncErrorCode.UNAUTHENTICATED,
                    lastErrorReason = MSG_UNAUTHENTICATED
                )
            }

            val pendingRows = if (!targetOrderId.isNullOrBlank()) {
                val row = dao.getById(targetOrderId.trim())
                if (row != null && row.uid == uid && row.syncPending) listOf(row) else emptyList()
            } else {
                val safeLimit = batchSize.coerceIn(1, 50)
                dao.getPendingSyncOrders(uid, safeLimit)
            }

            if (pendingRows.isEmpty()) {
                val remaining = dao.countPendingSyncOrders(uid)
                return@withLock ReplaySyncResult(remainingPendingCount = remaining)
            }

            var attempted = 0
            var synced = 0
            var transientFailures = 0
            var nonTransientFailures = 0
            var permissionDenied = false
            var lastErrorCode = OrderSyncErrorCode.NONE
            var lastErrorReason = ""
            var hasRetriedAuthThisPass = false

            for (index in pendingRows.indices) {
                val entity = pendingRows[index]
                val localOrder = entity.toRestaurantOrder()
                if (localOrder.id.isBlank() || localOrder.statusEnum != OrderStatus.COMPLETED) {
                    val reason = "Pending bill is not in a settled state"
                    dao.markSyncFailure(
                        orderId = entity.orderId,
                        syncState = OrderSyncState.NON_TRANSIENT_ERROR,
                        errorCode = OrderSyncErrorCode.NON_TRANSIENT,
                        errorReason = reason,
                        attemptedAtMillis = nowMillis()
                    )
                    nonTransientFailures++
                    lastErrorCode = OrderSyncErrorCode.NON_TRANSIENT
                    lastErrorReason = reason
                    continue
                }

                attempted++
                var outcome = gateway.upsertCompletedOrderIdempotently(uid, localOrder)

                if (outcome is PendingOrderUpsertOutcome.PermissionDenied && !hasRetriedAuthThisPass) {
                    hasRetriedAuthThisPass = true
                    val refreshResult = gateway.refreshAuthSession(true)
                    if (refreshResult.isSuccess) {
                        outcome = gateway.upsertCompletedOrderIdempotently(uid, localOrder)
                    } else {
                        val refreshErr = refreshResult.exceptionOrNull()
                        outcome = if (refreshErr != null && isTransientNetworkOrServerError(refreshErr)) {
                            PendingOrderUpsertOutcome.TransientFailure(refreshErr)
                        } else {
                            PendingOrderUpsertOutcome.PermissionDenied(refreshErr ?: outcome.error)
                        }
                    }
                }

                when (outcome) {
                    PendingOrderUpsertOutcome.Synced -> {
                        dao.markSynced(entity.orderId)
                        synced++
                    }
                    is PendingOrderUpsertOutcome.PermissionDenied -> {
                        val reason = sanitizeErrorReason(outcome.error, MSG_PERMISSION_DENIED)
                        val attemptAt = nowMillis()
                        if (!targetOrderId.isNullOrBlank()) {
                            dao.markSyncFailure(
                                orderId = entity.orderId,
                                syncState = OrderSyncState.NEEDS_ATTENTION,
                                errorCode = OrderSyncErrorCode.PERMISSION_DENIED,
                                errorReason = reason,
                                attemptedAtMillis = attemptAt
                            )
                        } else {
                            dao.markUserPendingOrdersFailure(
                                uid = uid,
                                syncState = OrderSyncState.NEEDS_ATTENTION,
                                errorCode = OrderSyncErrorCode.PERMISSION_DENIED,
                                errorReason = reason,
                                attemptedAtMillis = attemptAt
                            )
                        }
                        permissionDenied = true
                        lastErrorCode = OrderSyncErrorCode.PERMISSION_DENIED
                        lastErrorReason = reason
                        break
                    }
                    is PendingOrderUpsertOutcome.TransientFailure -> {
                        val reason = sanitizeErrorReason(outcome.error, MSG_TRANSIENT_DEFAULT)
                        dao.markSyncFailure(
                            orderId = entity.orderId,
                            syncState = OrderSyncState.PENDING_RETRY,
                            errorCode = OrderSyncErrorCode.TRANSIENT,
                            errorReason = reason,
                            attemptedAtMillis = nowMillis()
                        )
                        transientFailures++
                        lastErrorCode = OrderSyncErrorCode.TRANSIENT
                        lastErrorReason = reason
                        break
                    }
                    is PendingOrderUpsertOutcome.NonTransientFailure -> {
                        val reason = sanitizeErrorReason(outcome.error, MSG_NON_TRANSIENT_DEFAULT)
                        dao.markSyncFailure(
                            orderId = entity.orderId,
                            syncState = OrderSyncState.NON_TRANSIENT_ERROR,
                            errorCode = OrderSyncErrorCode.NON_TRANSIENT,
                            errorReason = reason,
                            attemptedAtMillis = nowMillis()
                        )
                        nonTransientFailures++
                        lastErrorCode = OrderSyncErrorCode.NON_TRANSIENT
                        lastErrorReason = reason
                    }
                }
            }

            val remaining = dao.countPendingSyncOrders(uid)
            ReplaySyncResult(
                attemptedCount = attempted,
                syncedCount = synced,
                remainingPendingCount = remaining,
                transientFailureCount = transientFailures,
                nonTransientFailureCount = nonTransientFailures,
                permissionDenied = permissionDenied,
                unauthenticated = false,
                lastErrorCode = lastErrorCode,
                lastErrorReason = lastErrorReason
            )
        }
    }

    fun sanitizeErrorReason(error: Throwable?, fallback: String): String {
        val raw = error?.message
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()
        if (raw.isEmpty()) return fallback
        return if (raw.length > MAX_ERROR_REASON_LEN) raw.take(MAX_ERROR_REASON_LEN - 1) + "…" else raw
    }

    fun isTransientNetworkOrServerError(error: Throwable): Boolean {
        if (error is CancellationException && error !is TimeoutCancellationException) return false
        if (error is TimeoutCancellationException) return true
        val causeChain = generateSequence(error) { it.cause }.toList()
        val fsErr = causeChain.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fsErr != null) {
            return when (fsErr.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                FirebaseFirestoreException.Code.ABORTED,
                FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED,
                FirebaseFirestoreException.Code.INTERNAL,
                FirebaseFirestoreException.Code.UNKNOWN -> true
                else -> false
            }
        }
        return causeChain.any { it is FirebaseNetworkException || it is IOException }
    }
}
