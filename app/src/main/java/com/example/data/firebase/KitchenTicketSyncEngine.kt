package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.local.KitchenDeltaEntity
import com.example.data.local.KitchenTicketCodec
import com.example.data.local.KitchenTicketDao
import com.example.data.local.KitchenTicketEntity
import com.example.data.local.OrderSyncErrorCode
import com.example.data.local.OrderSyncState
import com.example.kds.KitchenCancelReason
import com.example.kds.KitchenDelta
import com.example.kds.KitchenTicket
import com.example.kds.KitchenTicketItem
import com.example.kds.TicketItemStatus
import com.example.kds.TicketStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

sealed interface KitchenTicketRemoteOutcome {
    data object Synced : KitchenTicketRemoteOutcome
    data class PermissionDenied(val error: Throwable) : KitchenTicketRemoteOutcome
    data class TransientFailure(val error: Throwable) : KitchenTicketRemoteOutcome
    data class NonTransientFailure(val error: Throwable) : KitchenTicketRemoteOutcome
}

interface KitchenTicketRemoteGateway {
    fun currentUserId(): String?
    fun observeShopTickets(shopId: String): Flow<List<KitchenTicket>>
    suspend fun pushTicketAndDeltasIdempotently(
        shopId: String,
        ticket: KitchenTicket,
        deltas: List<KitchenDelta>
    ): KitchenTicketRemoteOutcome
}

data class KitchenSyncReplayResult(
    val attemptedCount: Int = 0,
    val syncedCount: Int = 0,
    val remainingPendingCount: Int = 0,
    val transientFailureCount: Int = 0,
    val permissionDenied: Boolean = false,
    val unauthenticated: Boolean = false,
    val lastErrorReason: String = ""
)

/**
 * Idempotent replay engine for KDS tickets and deltas under `shops/{shopId}/tickets/{ticketId}`.
 * Reuses `mutationId` as the delta document ID and `ticketId` as the ticket document ID so
 * manual per-item retries and Retry All never produce duplicate tickets or delta entries.
 */
object KitchenTicketSyncEngine {
    const val DEFAULT_BATCH_SIZE = 20
    private const val MSG_UNAUTH = "Sign in again to sync kitchen tickets"
    private const val MSG_PERMISSION_DENIED = "Kitchen sync permission denied. Sign in again"
    private const val MSG_TRANSIENT = "Offline. Kitchen ticket queued for retry"

    private val replayMutex = Mutex()

    suspend fun replayPendingTickets(
        dao: KitchenTicketDao,
        gateway: KitchenTicketRemoteGateway,
        expectedShopId: String,
        batchSize: Int = DEFAULT_BATCH_SIZE,
        targetTicketId: String? = null,
        nowMillis: () -> Long = { System.currentTimeMillis() }
    ): KitchenSyncReplayResult {
        val shopId = expectedShopId.trim()
        val authUid = gateway.currentUserId()?.trim().orEmpty()
        if (authUid.isEmpty()) {
            if (shopId.isNotEmpty()) {
                dao.markShopPendingTicketsFailure(
                    shopId = shopId,
                    syncState = OrderSyncState.NEEDS_ATTENTION,
                    errorCode = OrderSyncErrorCode.UNAUTHENTICATED,
                    errorReason = MSG_UNAUTH,
                    attemptedAtMillis = nowMillis()
                )
            }
            val remaining = if (shopId.isNotEmpty()) dao.countPendingSyncTickets(shopId) else 0
            return KitchenSyncReplayResult(
                remainingPendingCount = remaining,
                unauthenticated = true,
                lastErrorReason = MSG_UNAUTH
            )
        }

        return replayMutex.withLock {
            val rows = if (!targetTicketId.isNullOrBlank()) {
                val single = dao.getById(targetTicketId.trim())
                if (single != null && single.shopId == authUid && single.syncPending) listOf(single) else emptyList()
            } else {
                dao.getPendingSyncTickets(authUid, batchSize.coerceIn(1, 50))
            }

            if (rows.isEmpty()) {
                return@withLock KitchenSyncReplayResult(
                    remainingPendingCount = dao.countPendingSyncTickets(authUid)
                )
            }

            var attempted = 0
            var synced = 0
            var transientFailures = 0
            var permissionDenied = false
            var lastErrorReason = ""

            for (entity in rows) {
                attempted++
                val ticket = entity.toDomain()
                val deltas = dao.getPendingDeltasForTicket(entity.ticketId).map { it.toDomain() }
                when (val outcome = gateway.pushTicketAndDeltasIdempotently(authUid, ticket, deltas)) {
                    KitchenTicketRemoteOutcome.Synced -> {
                        dao.markTicketSynced(entity.ticketId, entity.revisionSeq)
                        dao.markDeltasSynced(entity.ticketId, entity.revisionSeq)
                        synced++
                    }
                    is KitchenTicketRemoteOutcome.PermissionDenied -> {
                        val reason = OrderReplaySyncEngine.sanitizeErrorReason(outcome.error, MSG_PERMISSION_DENIED)
                        val at = nowMillis()
                        if (!targetTicketId.isNullOrBlank()) {
                            dao.markTicketSyncFailure(
                                ticketId = entity.ticketId,
                                syncState = OrderSyncState.NEEDS_ATTENTION,
                                errorCode = OrderSyncErrorCode.PERMISSION_DENIED,
                                errorReason = reason,
                                attemptedAtMillis = at
                            )
                        } else {
                            dao.markShopPendingTicketsFailure(
                                shopId = authUid,
                                syncState = OrderSyncState.NEEDS_ATTENTION,
                                errorCode = OrderSyncErrorCode.PERMISSION_DENIED,
                                errorReason = reason,
                                attemptedAtMillis = at
                            )
                        }
                        permissionDenied = true
                        lastErrorReason = reason
                        break
                    }
                    is KitchenTicketRemoteOutcome.TransientFailure -> {
                        val reason = OrderReplaySyncEngine.sanitizeErrorReason(outcome.error, MSG_TRANSIENT)
                        dao.markTicketSyncFailure(
                            ticketId = entity.ticketId,
                            syncState = OrderSyncState.PENDING_RETRY,
                            errorCode = OrderSyncErrorCode.TRANSIENT,
                            errorReason = reason,
                            attemptedAtMillis = nowMillis()
                        )
                        transientFailures++
                        lastErrorReason = reason
                        break
                    }
                    is KitchenTicketRemoteOutcome.NonTransientFailure -> {
                        val reason = OrderReplaySyncEngine.sanitizeErrorReason(
                            outcome.error,
                            "Could not sync kitchen ticket"
                        )
                        dao.markTicketSyncFailure(
                            ticketId = entity.ticketId,
                            syncState = OrderSyncState.NON_TRANSIENT_ERROR,
                            errorCode = OrderSyncErrorCode.NON_TRANSIENT,
                            errorReason = reason,
                            attemptedAtMillis = nowMillis()
                        )
                        lastErrorReason = reason
                    }
                }
            }

            KitchenSyncReplayResult(
                attemptedCount = attempted,
                syncedCount = synced,
                remainingPendingCount = dao.countPendingSyncTickets(authUid),
                transientFailureCount = transientFailures,
                permissionDenied = permissionDenied,
                unauthenticated = false,
                lastErrorReason = lastErrorReason
            )
        }
    }

    /**
     * Revision-safe projection merge from remote Firestore snapshot into Room cache.
     * Local unsynced revisions with a strictly higher `revisionSeq` are preserved until uploaded.
     */
    suspend fun mergeRemoteTicketIntoLocal(
        dao: KitchenTicketDao,
        remote: KitchenTicket
    ) {
        if (remote.ticketId.isBlank() || remote.shopId.isBlank()) return
        val local = dao.getById(remote.ticketId)
        if (local != null && local.syncPending && local.revisionSeq > remote.revisionSeq) {
            return
        }
        if (local != null && local.revisionSeq == remote.revisionSeq && local.syncPending && local.mutationId == remote.mutationId) {
            dao.markTicketSynced(remote.ticketId, remote.revisionSeq)
            return
        }
        dao.upsertTicket(
            KitchenTicketEntity.fromDomain(
                ticket = remote,
                syncPending = false,
                syncState = OrderSyncState.SYNCED
            )
        )
    }
}

class FirestoreKitchenGateway(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : KitchenTicketRemoteGateway {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    override fun currentUserId(): String? = auth.currentUser?.uid

    private fun ticketsCol(shopId: String) =
        db.collection("shops").document(shopId).collection("tickets")

    override fun observeShopTickets(shopId: String): Flow<List<KitchenTicket>> = callbackFlow {
        if (shopId.isBlank() || auth.currentUser?.uid != shopId) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = ticketsCol(shopId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "shops/$shopId/tickets")
                    // Do not crash UI; Room cache stays visible while offline or pending rules deploy.
                    return@addSnapshotListener
                }
                val parsed = snap?.documents?.mapNotNull { parseTicket(shopId, it) }.orEmpty()
                trySend(parsed)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun pushTicketAndDeltasIdempotently(
        shopId: String,
        ticket: KitchenTicket,
        deltas: List<KitchenDelta>
    ): KitchenTicketRemoteOutcome {
        if (shopId.isBlank() || auth.currentUser?.uid != shopId) {
            return KitchenTicketRemoteOutcome.PermissionDenied(
                IllegalStateException("Shop authentication mismatch")
            )
        }
        return try {
            withTimeout(8_000L) {
                val ticketRef = ticketsCol(shopId).document(ticket.ticketId)
                val batch = db.batch()
                val ticketMap = mapOf(
                    "shopId" to shopId,
                    "orderId" to ticket.orderId,
                    "orderNumberLabel" to ticket.orderNumberLabel,
                    "tableName" to ticket.tableName,
                    "orderType" to ticket.orderType,
                    "businessDate" to ticket.businessDate,
                    "status" to ticket.status.name,
                    "receiptSeq" to ticket.receiptSeq,
                    "revisionSeq" to ticket.revisionSeq,
                    "mutationId" to ticket.mutationId,
                    "deviceId" to ticket.deviceId,
                    "itemsJson" to KitchenTicketCodec.encodeItems(ticket.items),
                    "cancelReason" to (ticket.cancelReason?.name.orEmpty()),
                    "hasUnackedChefCancellation" to ticket.hasUnackedChefCancellation,
                    "hasUnreadDelta" to ticket.hasUnreadDelta,
                    "deltaBadgeSummary" to ticket.deltaBadgeSummary,
                    "createdAtMillis" to ticket.createdAtMillis,
                    "updatedAtMillis" to ticket.updatedAtMillis,
                    "serverTimestamp" to FieldValue.serverTimestamp()
                )
                batch.set(ticketRef, ticketMap, SetOptions.merge())

                for (delta in deltas.take(25)) {
                    val deltaDocId = delta.deltaId.ifBlank { continue }
                    val deltaRef = ticketRef.collection("deltas").document(deltaDocId)
                    batch.set(
                        deltaRef,
                        mapOf(
                            "ticketId" to ticket.ticketId,
                            "shopId" to shopId,
                            "orderId" to delta.orderId,
                            "deltaType" to delta.deltaType.name,
                            "itemId" to delta.itemId,
                            "itemName" to delta.itemName,
                            "deltaQty" to delta.deltaQty,
                            "note" to delta.note,
                            "reasonCode" to (delta.reasonCode?.name.orEmpty()),
                            "revisionSeq" to delta.revisionSeq,
                            "deviceId" to delta.deviceId,
                            "createdAtMillis" to delta.createdAtMillis,
                            "acknowledged" to delta.acknowledged,
                            "serverTimestamp" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                }
                batch.commit().await()
            }
            KitchenTicketRemoteOutcome.Synced
        } catch (ce: CancellationException) {
            if (OrderReplaySyncEngine.isTransientNetworkOrServerError(ce)) {
                KitchenTicketRemoteOutcome.TransientFailure(ce)
            } else {
                throw ce
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "shops/$shopId/tickets/${ticket.ticketId}")
            val fsErr = generateSequence(e as Throwable) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            when {
                fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    fsErr?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    KitchenTicketRemoteOutcome.PermissionDenied(e)
                OrderReplaySyncEngine.isTransientNetworkOrServerError(e) ->
                    KitchenTicketRemoteOutcome.TransientFailure(e)
                else ->
                    KitchenTicketRemoteOutcome.NonTransientFailure(e)
            }
        }
    }

    private fun parseTicket(shopId: String, doc: DocumentSnapshot): KitchenTicket? {
        val data = doc.data ?: return null
        val orderId = (data["orderId"] as? String).orEmpty()
        if (orderId.isBlank()) return null
        val itemsJson = (data["itemsJson"] as? String).orEmpty()
        val serverTs = doc.getTimestamp("serverTimestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val serverTsMs = serverTs?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: 0L
        return KitchenTicket(
            ticketId = doc.id,
            shopId = (data["shopId"] as? String).orEmpty().ifBlank { shopId },
            orderId = orderId,
            orderNumberLabel = (data["orderNumberLabel"] as? String).orEmpty(),
            tableName = (data["tableName"] as? String).orEmpty(),
            orderType = (data["orderType"] as? String).orEmpty(),
            businessDate = (data["businessDate"] as? String).orEmpty(),
            status = TicketStatus.fromRaw(data["status"] as? String),
            receiptSeq = (data["receiptSeq"] as? Number)?.toLong() ?: 0L,
            revisionSeq = (data["revisionSeq"] as? Number)?.toLong() ?: 1L,
            mutationId = (data["mutationId"] as? String).orEmpty(),
            deviceId = (data["deviceId"] as? String).orEmpty(),
            items = KitchenTicketCodec.decodeItems(itemsJson),
            cancelReason = KitchenCancelReason.fromRaw(data["cancelReason"] as? String),
            hasUnackedChefCancellation = data["hasUnackedChefCancellation"] as? Boolean ?: false,
            hasUnreadDelta = data["hasUnreadDelta"] as? Boolean ?: false,
            deltaBadgeSummary = (data["deltaBadgeSummary"] as? String).orEmpty(),
            createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong() ?: 0L,
            serverTimestampMillis = serverTsMs,
            updatedAtMillis = (data["updatedAtMillis"] as? Number)?.toLong() ?: 0L
        )
    }
}
