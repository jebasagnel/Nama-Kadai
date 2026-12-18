package com.example.data.firebase

import com.example.data.local.OrderRecordDao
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
    val unauthenticated: Boolean = false
) {
    val isCaughtUp: Boolean
        get() = !unauthenticated &&
            !permissionDenied &&
            transientFailureCount == 0 &&
            remainingPendingCount == 0
}

/**
 * Coordinates durable, idempotent replay of locally settled Room orders (`syncPending = 1`)
 * without overwriting local state or issuing unbounded auth token refreshes.
 */
object OrderReplaySyncEngine {
    const val DEFAULT_BATCH_SIZE = 20

    private val replayMutex = Mutex()

    suspend fun replayPendingOrders(
        dao: OrderRecordDao,
        gateway: PendingOrderRemoteGateway,
        batchSize: Int = DEFAULT_BATCH_SIZE
    ): ReplaySyncResult {
        val initialUid = gateway.currentUserId()?.trim().orEmpty()
        if (initialUid.isEmpty()) {
            return ReplaySyncResult(unauthenticated = true)
        }

        return replayMutex.withLock {
            val uid = gateway.currentUserId()?.trim().orEmpty()
            if (uid.isEmpty()) {
                return@withLock ReplaySyncResult(unauthenticated = true)
            }

            val safeLimit = batchSize.coerceIn(1, 50)
            val pendingRows = dao.getPendingSyncOrders(uid, safeLimit)
            if (pendingRows.isEmpty()) {
                return@withLock ReplaySyncResult(remainingPendingCount = 0)
            }

            var attempted = 0
            var synced = 0
            var transientFailures = 0
            var nonTransientFailures = 0
            var permissionDenied = false
            var hasRetriedAuthThisPass = false

            for (entity in pendingRows) {
                val localOrder = entity.toRestaurantOrder()
                if (localOrder.id.isBlank() || localOrder.statusEnum != OrderStatus.COMPLETED) {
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
                        permissionDenied = true
                        break
                    }
                    is PendingOrderUpsertOutcome.TransientFailure -> {
                        transientFailures++
                        break
                    }
                    is PendingOrderUpsertOutcome.NonTransientFailure -> {
                        nonTransientFailures++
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
                unauthenticated = false
            )
        }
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
