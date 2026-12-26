package com.example.kds

import com.example.data.firebase.KitchenSyncReplayResult
import com.example.data.firebase.KitchenTicketRemoteGateway
import com.example.data.firebase.KitchenTicketRemoteOutcome
import com.example.data.firebase.KitchenTicketSyncEngine
import com.example.data.local.KitchenDeltaEntity
import com.example.data.local.KitchenTicketDao
import com.example.data.local.KitchenTicketEntity
import com.example.data.local.OrderSyncErrorCode
import com.example.data.local.OrderSyncState
import com.example.data.model.OrderLine
import com.example.data.model.RestaurantOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Coordinates local Room projection writes + idempotent Firestore sync for Counter <-> Kitchen Display Mode.
 * Safe when offline: every mutation persists durably in Room first with `syncPending = true` and a unique
 * `mutationId` before attempting remote sync.
 */
class KdsCoordinator(
    private val shopId: String,
    private val dao: KitchenTicketDao,
    private val remoteGateway: KitchenTicketRemoteGateway?,
    private val deviceIdProvider: () -> String,
    private val isOnlineProvider: () -> Boolean,
    private val onEnqueueBackgroundSync: (() -> Unit)? = null,
    private val nowMillis: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun emitTicketForOrder(
        order: RestaurantOrder,
        kdsEnabled: Boolean,
        isQuickCheckout: Boolean
    ): KitchenTicket? = withContext(Dispatchers.IO) {
        if (!KdsStateMachine.canCreateTicket(kdsEnabled = kdsEnabled, isQuickCheckout = isQuickCheckout)) {
            return@withContext null
        }
        val existing = dao.getByOrderId(order.id)
        if (existing != null) {
            return@withContext existing.toDomain()
        }
        val maxSeq = dao.getMaxReceiptSeqForDate(shopId, order.businessDate)
        val created = KdsStateMachine.createTicketForOrder(
            shopId = shopId,
            order = order,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = maxSeq + 1L,
            deviceId = deviceIdProvider(),
            nowMillis = nowMillis()
        ) ?: return@withContext null

        persistAndPush(created)
        created.ticket
    }

    suspend fun getTicketByOrderId(orderId: String): KitchenTicket? = withContext(Dispatchers.IO) {
        dao.getByOrderId(orderId)?.toDomain()
    }

    suspend fun emitOrderLineDelta(
        orderId: String,
        nextLines: List<OrderLine>,
        kdsEnabled: Boolean
    ): KitchenTicket? = withContext(Dispatchers.IO) {
        if (!kdsEnabled) return@withContext null
        val existingEntity = dao.getByOrderId(orderId) ?: return@withContext null
        val result = KdsStateMachine.computeOrderDelta(
            existing = existingEntity.toDomain(),
            nextLines = nextLines,
            deviceId = deviceIdProvider(),
            nowMillis = nowMillis()
        ) ?: return@withContext existingEntity.toDomain()

        persistAndPush(result)
        result.ticket
    }

    suspend fun updateTicketStatus(
        ticketId: String,
        targetStatus: TicketStatus
    ): Result<KitchenTicket> = withContext(Dispatchers.IO) {
        val existing = dao.getById(ticketId)
            ?: return@withContext Result.failure(IllegalArgumentException("Ticket not found"))
        val res = KdsStateMachine.advanceTicketStatus(
            ticket = existing.toDomain(),
            targetStatus = targetStatus,
            deviceId = deviceIdProvider(),
            nowMillis = nowMillis()
        )
        res.map { mutation ->
            persistAndPush(mutation)
            mutation.ticket
        }
    }

    suspend fun updateItemStatus(
        ticketId: String,
        lineKey: String,
        targetStatus: TicketItemStatus
    ): Result<KitchenTicket> = withContext(Dispatchers.IO) {
        val existing = dao.getById(ticketId)
            ?: return@withContext Result.failure(IllegalArgumentException("Ticket not found"))
        val res = KdsStateMachine.advanceItemStatus(
            ticket = existing.toDomain(),
            lineKey = lineKey,
            targetStatus = targetStatus,
            deviceId = deviceIdProvider(),
            nowMillis = nowMillis()
        )
        res.map { mutation ->
            persistAndPush(mutation)
            mutation.ticket
        }
    }

    suspend fun markItemOutOfStock(
        ticketId: String,
        lineKey: String,
        reason: KitchenCancelReason
    ): Result<KitchenTicket> = withContext(Dispatchers.IO) {
        val existing = dao.getById(ticketId)
            ?: return@withContext Result.failure(IllegalArgumentException("Ticket not found"))
        val res = KdsStateMachine.markItemOutOfStockOrCancel(
            ticket = existing.toDomain(),
            lineKey = lineKey,
            reason = reason,
            deviceId = deviceIdProvider(),
            nowMillis = nowMillis()
        )
        res.map { mutation ->
            persistAndPush(mutation)
            mutation.ticket
        }
    }

    suspend fun cancelTicket(
        ticketId: String,
        reason: KitchenCancelReason
    ): Result<KitchenTicket> = withContext(Dispatchers.IO) {
        val existing = dao.getById(ticketId)
            ?: return@withContext Result.failure(IllegalArgumentException("Ticket not found"))
        val res = KdsStateMachine.cancelTicket(
            ticket = existing.toDomain(),
            reason = reason,
            deviceId = deviceIdProvider(),
            nowMillis = nowMillis()
        )
        res.map { mutation ->
            persistAndPush(mutation)
            mutation.ticket
        }
    }

    suspend fun cancelTicketForOrder(
        orderId: String,
        reason: KitchenCancelReason = KitchenCancelReason.CUSTOMER_CHANGE
    ): KitchenTicket? = withContext(Dispatchers.IO) {
        val existing = dao.getByOrderId(orderId) ?: return@withContext null
        val res = KdsStateMachine.cancelTicket(
            ticket = existing.toDomain(),
            reason = reason,
            deviceId = deviceIdProvider(),
            nowMillis = nowMillis()
        )
        res.getOrNull()?.let { mutation ->
            persistAndPush(mutation)
            mutation.ticket
        }
    }

    suspend fun acknowledgeItemDelta(
        ticketId: String,
        lineKey: String
    ): KitchenTicket? = withContext(Dispatchers.IO) {
        val existing = dao.getById(ticketId) ?: return@withContext null
        val mutation = KdsStateMachine.acknowledgeItemDelta(
            ticket = existing.toDomain(),
            lineKey = lineKey,
            deviceId = deviceIdProvider(),
            nowMillis = nowMillis()
        )
        persistAndPush(mutation)
        mutation.ticket
    }

    suspend fun acknowledgeChefCancellation(
        ticketId: String
    ): KitchenTicket? = withContext(Dispatchers.IO) {
        val existing = dao.getById(ticketId) ?: return@withContext null
        val mutation = KdsStateMachine.acknowledgeChefCancellation(
            ticket = existing.toDomain(),
            deviceId = deviceIdProvider(),
            nowMillis = nowMillis()
        )
        persistAndPush(mutation)
        mutation.ticket
    }

    suspend fun replayPending(targetTicketId: String? = null): KitchenSyncReplayResult {
        val gateway = remoteGateway ?: return KitchenSyncReplayResult(
            remainingPendingCount = withContext(Dispatchers.IO) { dao.countPendingSyncTickets(shopId) }
        )
        return withContext(Dispatchers.IO) {
            KitchenTicketSyncEngine.replayPendingTickets(
                dao = dao,
                gateway = gateway,
                expectedShopId = shopId,
                targetTicketId = targetTicketId,
                nowMillis = nowMillis
            )
        }
    }

    suspend fun mergeRemoteSnapshot(tickets: List<KitchenTicket>) = withContext(Dispatchers.IO) {
        for (remote in tickets) {
            KitchenTicketSyncEngine.mergeRemoteTicketIntoLocal(dao, remote)
        }
    }

    private suspend fun persistAndPush(mutation: TicketMutationResult) {
        val ticketEntity = KitchenTicketEntity.fromDomain(
            ticket = mutation.ticket,
            syncPending = true,
            syncState = OrderSyncState.PENDING_RETRY
        )
        val deltaEntities = mutation.deltas.map {
            KitchenDeltaEntity.fromDomain(delta = it, syncPending = true)
        }
        dao.upsertTicketAndDeltas(ticketEntity, deltaEntities)

        val gateway = remoteGateway ?: return
        if (!isOnlineProvider()) {
            onEnqueueBackgroundSync?.invoke()
            return
        }

        when (val outcome = gateway.pushTicketAndDeltasIdempotently(shopId, mutation.ticket, mutation.deltas)) {
            KitchenTicketRemoteOutcome.Synced -> {
                dao.markTicketSynced(mutation.ticket.ticketId, mutation.ticket.revisionSeq)
                dao.markDeltasSynced(mutation.ticket.ticketId, mutation.ticket.revisionSeq)
            }
            is KitchenTicketRemoteOutcome.PermissionDenied -> {
                dao.markTicketSyncFailure(
                    ticketId = mutation.ticket.ticketId,
                    syncState = OrderSyncState.NEEDS_ATTENTION,
                    errorCode = OrderSyncErrorCode.PERMISSION_DENIED,
                    errorReason = OrderReplaySyncEngineSafeReason(outcome.error, "Permission denied. Sign in again"),
                    attemptedAtMillis = nowMillis()
                )
            }
            is KitchenTicketRemoteOutcome.TransientFailure -> {
                dao.markTicketSyncFailure(
                    ticketId = mutation.ticket.ticketId,
                    syncState = OrderSyncState.PENDING_RETRY,
                    errorCode = OrderSyncErrorCode.TRANSIENT,
                    errorReason = OrderReplaySyncEngineSafeReason(outcome.error, "Offline. Ticket queued for retry"),
                    attemptedAtMillis = nowMillis()
                )
                onEnqueueBackgroundSync?.invoke()
            }
            is KitchenTicketRemoteOutcome.NonTransientFailure -> {
                dao.markTicketSyncFailure(
                    ticketId = mutation.ticket.ticketId,
                    syncState = OrderSyncState.NON_TRANSIENT_ERROR,
                    errorCode = OrderSyncErrorCode.NON_TRANSIENT,
                    errorReason = OrderReplaySyncEngineSafeReason(outcome.error, "Could not sync kitchen ticket"),
                    attemptedAtMillis = nowMillis()
                )
            }
        }
    }

    private fun OrderReplaySyncEngineSafeReason(err: Throwable?, fallback: String): String =
        com.example.data.firebase.OrderReplaySyncEngine.sanitizeErrorReason(err, fallback)
}
