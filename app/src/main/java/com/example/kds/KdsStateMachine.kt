package com.example.kds

import com.example.data.model.OrderLine
import com.example.data.model.RestaurantOrder
import com.example.security.InputSanitizer
import java.util.UUID

data class TicketMutationResult(
    val ticket: KitchenTicket,
    val deltas: List<KitchenDelta>
)

sealed interface SettlementGuardResult {
    data object Allowed : SettlementGuardResult
    data class BlockedChefCancellation(
        val ticketId: String,
        val orderNumberLabel: String,
        val cancelledItems: List<KitchenTicketItem>,
        val ticketReason: KitchenCancelReason?
    ) : SettlementGuardResult
}

/**
 * Pure, deterministic state machine for Counter <-> Kitchen Display Mode (KDM).
 *
 * Guarantees:
 * - Quick-Pay / retail settlements NEVER emit KDS tickets and NEVER block on READY.
 * - Mid-prep add-ons append delta events instead of silently overwriting tickets.
 * - Qty reductions/removals on items already DONE flag NEEDS_ACK rather than silently deleting.
 * - Chef cancellations & stockouts require a reason code, preserve remaining cookable items,
 *   and block silent Counter settlement until explicitly acknowledged.
 * - Queue order uses server/receipt sequence, never raw device clock.
 */
object KdsStateMachine {

    fun buildLineKey(line: OrderLine): String {
        val baseId = line.itemId.ifBlank { line.itemName.lowercase().trim() }
        val cleanNote = line.comboBreakdown.trim().lowercase().take(40)
        return if (cleanNote.isEmpty()) baseId else "$baseId|$cleanNote"
    }

    private fun aggregateLinesByKey(lines: List<OrderLine>): LinkedHashMap<String, OrderLine> {
        val aggregated = linkedMapOf<String, OrderLine>()
        for (line in lines.take(100)) {
            val key = buildLineKey(line)
            val existing = aggregated[key]
            if (existing == null) {
                aggregated[key] = line
            } else {
                aggregated[key] = existing.copy(
                    quantity = (existing.quantity + line.quantity).coerceIn(1L, 99L),
                    comboBreakdown = existing.comboBreakdown.ifBlank { line.comboBreakdown }
                )
            }
        }
        return aggregated
    }

    fun formatOrderNumberLabel(order: RestaurantOrder): String {
        val code = order.takeawayCode.trim()
        if (code.isNotEmpty()) {
            val token = code.substringBefore(" ").trim()
            if (token.isNotEmpty()) return token
        }
        if (order.takeawayNumber > 0L) {
            return "#${order.takeawayNumber}"
        }
        val suffix = order.id.takeLast(4).uppercase()
        return "#${suffix.ifBlank { "000" }}"
    }

    fun canCreateTicket(
        kdsEnabled: Boolean,
        isQuickCheckout: Boolean
    ): Boolean = kdsEnabled && !isQuickCheckout

    fun createTicketForOrder(
        shopId: String,
        order: RestaurantOrder,
        kdsEnabled: Boolean,
        isQuickCheckout: Boolean,
        receiptSeq: Long,
        deviceId: String,
        nowMillis: Long = System.currentTimeMillis(),
        mutationIdFactory: () -> String = { "mut_" + UUID.randomUUID().toString() }
    ): TicketMutationResult? {
        if (!canCreateTicket(kdsEnabled = kdsEnabled, isQuickCheckout = isQuickCheckout)) {
            return null
        }
        if (order.id.isBlank() || order.lines.isEmpty()) {
            return null
        }
        val ticketId = "kt_${order.id}"
        val mutationId = mutationIdFactory()
        val items = aggregateLinesByKey(order.lines).entries.map { (key, line) ->
            KitchenTicketItem(
                lineKey = key,
                itemId = line.itemId,
                itemName = InputSanitizer.sanitizeText(line.itemName, 60),
                quantity = line.quantity.toInt().coerceIn(1, 99),
                note = InputSanitizer.sanitizeText(line.comboBreakdown, 240),
                status = TicketItemStatus.QUEUED
            )
        }
        val ticket = KitchenTicket(
            ticketId = ticketId,
            shopId = shopId,
            orderId = order.id,
            orderNumberLabel = formatOrderNumberLabel(order),
            tableName = order.tableName.trim(),
            orderType = order.orderType,
            businessDate = order.businessDate,
            status = TicketStatus.NEW,
            receiptSeq = receiptSeq.coerceAtLeast(1L),
            revisionSeq = 1L,
            mutationId = mutationId,
            deviceId = deviceId,
            items = items,
            hasUnreadDelta = false,
            deltaBadgeSummary = "",
            createdAtMillis = nowMillis,
            serverTimestampMillis = 0L,
            updatedAtMillis = nowMillis
        )
        return TicketMutationResult(ticket = ticket, deltas = emptyList())
    }

    fun canTransitionTicket(from: TicketStatus, to: TicketStatus): Boolean = when (from) {
        TicketStatus.NEW -> to == TicketStatus.PREPARING || to == TicketStatus.READY || to == TicketStatus.CANCELLED
        TicketStatus.PREPARING -> to == TicketStatus.READY || to == TicketStatus.CANCELLED
        TicketStatus.READY -> to == TicketStatus.SERVED || to == TicketStatus.PREPARING || to == TicketStatus.CANCELLED
        TicketStatus.SERVED -> false
        TicketStatus.CANCELLED -> false
    }

    fun advanceTicketStatus(
        ticket: KitchenTicket,
        targetStatus: TicketStatus,
        deviceId: String,
        nowMillis: Long = System.currentTimeMillis(),
        mutationIdFactory: () -> String = { "mut_" + UUID.randomUUID().toString() }
    ): Result<TicketMutationResult> {
        if (!canTransitionTicket(ticket.status, targetStatus)) {
            return Result.failure(
                IllegalStateException("Cannot transition ticket from ${ticket.status} to $targetStatus")
            )
        }
        val nextRev = ticket.revisionSeq + 1L
        val mutationId = mutationIdFactory()
        val isRecall = ticket.status == TicketStatus.READY && targetStatus == TicketStatus.PREPARING
        val nextItems = when (targetStatus) {
            TicketStatus.READY -> ticket.items.map { item ->
                if (item.status == TicketItemStatus.QUEUED || item.status == TicketItemStatus.COOKING) {
                    item.copy(status = TicketItemStatus.DONE, deltaPendingQty = 0, updatedNoteHighlight = false)
                } else {
                    item.copy(deltaPendingQty = 0, updatedNoteHighlight = false)
                }
            }
            TicketStatus.PREPARING -> ticket.items.map { item ->
                if (isRecall && item.status == TicketItemStatus.DONE) {
                    item.copy(status = TicketItemStatus.COOKING)
                } else if (item.status == TicketItemStatus.QUEUED) {
                    item.copy(status = TicketItemStatus.COOKING)
                } else {
                    item
                }
            }
            TicketStatus.SERVED -> ticket.items.map { item ->
                item.copy(
                    needsAck = false,
                    deltaPendingQty = 0,
                    updatedNoteHighlight = false
                )
            }
            else -> ticket.items
        }
        val updated = ticket.copy(
            status = targetStatus,
            revisionSeq = nextRev,
            mutationId = mutationId,
            deviceId = deviceId,
            items = nextItems,
            hasUnreadDelta = if (targetStatus == TicketStatus.READY || targetStatus == TicketStatus.SERVED) false else ticket.hasUnreadDelta,
            deltaBadgeSummary = if (targetStatus == TicketStatus.READY || targetStatus == TicketStatus.SERVED) "" else ticket.deltaBadgeSummary,
            updatedAtMillis = nowMillis
        )
        val delta = KitchenDelta(
            deltaId = mutationId,
            ticketId = ticket.ticketId,
            shopId = ticket.shopId,
            orderId = ticket.orderId,
            deltaType = if (isRecall) KitchenDeltaType.RECALLED else KitchenDeltaType.STATUS_CHANGED,
            note = "${ticket.status.name} -> ${targetStatus.name}",
            revisionSeq = nextRev,
            deviceId = deviceId,
            createdAtMillis = nowMillis
        )
        return Result.success(TicketMutationResult(updated, listOf(delta)))
    }

    fun recallTicket(
        ticket: KitchenTicket,
        deviceId: String,
        nowMillis: Long = System.currentTimeMillis(),
        mutationIdFactory: () -> String = { "mut_" + UUID.randomUUID().toString() }
    ): Result<TicketMutationResult> {
        if (ticket.status != TicketStatus.READY) {
            return Result.failure(IllegalStateException("Only READY tickets can be recalled"))
        }
        return advanceTicketStatus(ticket, TicketStatus.PREPARING, deviceId, nowMillis, mutationIdFactory)
    }

    fun advanceItemStatus(
        ticket: KitchenTicket,
        lineKey: String,
        targetStatus: TicketItemStatus,
        deviceId: String,
        nowMillis: Long = System.currentTimeMillis(),
        mutationIdFactory: () -> String = { "mut_" + UUID.randomUUID().toString() }
    ): Result<TicketMutationResult> {
        if (ticket.status == TicketStatus.SERVED || ticket.status == TicketStatus.CANCELLED) {
            return Result.failure(IllegalStateException("Cannot update items on a closed ticket"))
        }
        val idx = ticket.items.indexOfFirst { it.lineKey == lineKey }
        if (idx < 0) return Result.failure(IllegalArgumentException("Ticket item not found"))
        val current = ticket.items[idx]
        if (current.status == TicketItemStatus.OUT_OF_STOCK) {
            return Result.failure(IllegalStateException("Cannot cook an out-of-stock item"))
        }
        val legal = when (current.status) {
            TicketItemStatus.QUEUED -> targetStatus == TicketItemStatus.COOKING || targetStatus == TicketItemStatus.DONE
            TicketItemStatus.COOKING -> targetStatus == TicketItemStatus.DONE || targetStatus == TicketItemStatus.QUEUED
            TicketItemStatus.DONE -> targetStatus == TicketItemStatus.COOKING
            TicketItemStatus.OUT_OF_STOCK -> false
        }
        if (!legal) {
            return Result.failure(IllegalStateException("Cannot move item from ${current.status} to $targetStatus"))
        }
        val nextRev = ticket.revisionSeq + 1L
        val mutationId = mutationIdFactory()
        val updatedItems = ticket.items.toMutableList()
        updatedItems[idx] = current.copy(
            status = targetStatus,
            needsAck = if (targetStatus == TicketItemStatus.COOKING) false else current.needsAck,
            deltaPendingQty = if (targetStatus == TicketItemStatus.DONE) 0 else current.deltaPendingQty
        )
        val cookableItems = updatedItems.filter { it.isCookable }
        val nextTicketStatus = when {
            cookableItems.isNotEmpty() && cookableItems.all { it.status == TicketItemStatus.DONE } ->
                TicketStatus.READY
            ticket.status == TicketStatus.NEW && targetStatus == TicketItemStatus.COOKING ->
                TicketStatus.PREPARING
            ticket.status == TicketStatus.READY && targetStatus == TicketItemStatus.COOKING ->
                TicketStatus.PREPARING
            else -> ticket.status
        }
        val updated = ticket.copy(
            status = nextTicketStatus,
            revisionSeq = nextRev,
            mutationId = mutationId,
            deviceId = deviceId,
            items = updatedItems,
            updatedAtMillis = nowMillis
        )
        val delta = KitchenDelta(
            deltaId = mutationId,
            ticketId = ticket.ticketId,
            shopId = ticket.shopId,
            orderId = ticket.orderId,
            deltaType = if (current.status == TicketItemStatus.DONE && targetStatus == TicketItemStatus.COOKING) {
                KitchenDeltaType.RECALLED
            } else {
                KitchenDeltaType.STATUS_CHANGED
            },
            itemId = current.itemId,
            itemName = current.itemName,
            note = "${current.status.name} -> ${targetStatus.name}",
            revisionSeq = nextRev,
            deviceId = deviceId,
            createdAtMillis = nowMillis
        )
        return Result.success(TicketMutationResult(updated, listOf(delta)))
    }

    fun markItemOutOfStockOrCancel(
        ticket: KitchenTicket,
        lineKey: String,
        reason: KitchenCancelReason,
        deviceId: String,
        nowMillis: Long = System.currentTimeMillis(),
        mutationIdFactory: () -> String = { "mut_" + UUID.randomUUID().toString() }
    ): Result<TicketMutationResult> {
        if (ticket.status == TicketStatus.SERVED || ticket.status == TicketStatus.CANCELLED) {
            return Result.failure(IllegalStateException("Ticket is already closed"))
        }
        val idx = ticket.items.indexOfFirst { it.lineKey == lineKey }
        if (idx < 0) return Result.failure(IllegalArgumentException("Ticket item not found"))
        val target = ticket.items[idx]
        val nextRev = ticket.revisionSeq + 1L
        val mutationId = mutationIdFactory()
        val updatedItems = ticket.items.toMutableList()
        updatedItems[idx] = target.copy(
            status = TicketItemStatus.OUT_OF_STOCK,
            cancelReason = reason,
            chefCancelledUnacked = true,
            deltaPendingQty = 0
        )
        // Remaining cookable items stay cookable!
        val remainingCookable = updatedItems.filter { it.isCookable }
        val nextTicketStatus = if (remainingCookable.isEmpty()) {
            TicketStatus.CANCELLED
        } else if (
            remainingCookable.all { it.status == TicketItemStatus.DONE } &&
            (ticket.status == TicketStatus.PREPARING || ticket.status == TicketStatus.NEW)
        ) {
            TicketStatus.READY
        } else {
            ticket.status
        }
        val updated = ticket.copy(
            status = nextTicketStatus,
            cancelReason = if (nextTicketStatus == TicketStatus.CANCELLED) reason else ticket.cancelReason,
            hasUnackedChefCancellation = true,
            revisionSeq = nextRev,
            mutationId = mutationId,
            deviceId = deviceId,
            items = updatedItems,
            updatedAtMillis = nowMillis
        )
        val delta = KitchenDelta(
            deltaId = mutationId,
            ticketId = ticket.ticketId,
            shopId = ticket.shopId,
            orderId = ticket.orderId,
            deltaType = KitchenDeltaType.ITEM_CANCELLED,
            itemId = target.itemId,
            itemName = target.itemName,
            deltaQty = -target.quantity,
            reasonCode = reason,
            note = reason.name,
            revisionSeq = nextRev,
            deviceId = deviceId,
            createdAtMillis = nowMillis
        )
        return Result.success(TicketMutationResult(updated, listOf(delta)))
    }

    fun cancelTicket(
        ticket: KitchenTicket,
        reason: KitchenCancelReason,
        deviceId: String,
        nowMillis: Long = System.currentTimeMillis(),
        mutationIdFactory: () -> String = { "mut_" + UUID.randomUUID().toString() }
    ): Result<TicketMutationResult> {
        if (ticket.status == TicketStatus.SERVED || ticket.status == TicketStatus.CANCELLED) {
            return Result.failure(IllegalStateException("Ticket is already closed"))
        }
        val nextRev = ticket.revisionSeq + 1L
        val mutationId = mutationIdFactory()
        val updatedItems = ticket.items.map {
            if (it.status != TicketItemStatus.OUT_OF_STOCK) {
                it.copy(
                    status = TicketItemStatus.OUT_OF_STOCK,
                    cancelReason = reason,
                    chefCancelledUnacked = true,
                    deltaPendingQty = 0
                )
            } else it
        }
        val updated = ticket.copy(
            status = TicketStatus.CANCELLED,
            cancelReason = reason,
            hasUnackedChefCancellation = true,
            hasUnreadDelta = false,
            deltaBadgeSummary = "",
            revisionSeq = nextRev,
            mutationId = mutationId,
            deviceId = deviceId,
            items = updatedItems,
            updatedAtMillis = nowMillis
        )
        val delta = KitchenDelta(
            deltaId = mutationId,
            ticketId = ticket.ticketId,
            shopId = ticket.shopId,
            orderId = ticket.orderId,
            deltaType = KitchenDeltaType.TICKET_CANCELLED,
            reasonCode = reason,
            note = reason.name,
            revisionSeq = nextRev,
            deviceId = deviceId,
            createdAtMillis = nowMillis
        )
        return Result.success(TicketMutationResult(updated, listOf(delta)))
    }

    /**
     * Merges updated Counter order lines into an active ticket by emitting explicit deltas.
     * - Additions -> ADDED delta + deltaPendingQty highlight
     * - Qty reductions/removals on DONE items -> NEVER silently deleted; flags NEEDS_ACK
     * - Note changes -> NOTE_UPDATED delta
     */
    fun computeOrderDelta(
        existing: KitchenTicket,
        nextLines: List<OrderLine>,
        deviceId: String,
        nowMillis: Long = System.currentTimeMillis(),
        mutationIdFactory: () -> String = { "mut_" + UUID.randomUUID().toString() }
    ): TicketMutationResult? {
        // Allow reopening SERVED tickets for mid-meal / round-2 add-ons; only CANCELLED is terminal.
        if (existing.status == TicketStatus.CANCELLED) {
            return null
        }
        val nextRev = existing.revisionSeq + 1L
        val existingByKey = existing.items.associateBy { it.lineKey }.toMutableMap()
        val nextByKey = aggregateLinesByKey(nextLines)
        val resultItems = mutableListOf<KitchenTicketItem>()
        val deltas = mutableListOf<KitchenDelta>()
        val summaryParts = mutableListOf<String>()

        // Preserve & diff existing items
        for (oldItem in existing.items) {
            val incoming = nextByKey[oldItem.lineKey]
            if (incoming == null) {
                if (oldItem.status == TicketItemStatus.DONE) {
                    // NEVER silently delete a DONE item; require kitchen acknowledgment!
                    resultItems.add(oldItem.copy(needsAck = true))
                    deltas.add(
                        KitchenDelta(
                            deltaId = mutationIdFactory(),
                            ticketId = existing.ticketId,
                            shopId = existing.shopId,
                            orderId = existing.orderId,
                            deltaType = KitchenDeltaType.QTY_CHANGED,
                            itemId = oldItem.itemId,
                            itemName = oldItem.itemName,
                            deltaQty = -oldItem.quantity,
                            note = "Removed after DONE - needs ack",
                            revisionSeq = nextRev,
                            deviceId = deviceId,
                            createdAtMillis = nowMillis
                        )
                    )
                    summaryParts.add("Ack: -${oldItem.quantity} ${oldItem.itemName}")
                } else if (oldItem.status == TicketItemStatus.OUT_OF_STOCK) {
                    // Keep chef-cancelled item visible until Counter acknowledges
                    resultItems.add(oldItem)
                } else {
                    deltas.add(
                        KitchenDelta(
                            deltaId = mutationIdFactory(),
                            ticketId = existing.ticketId,
                            shopId = existing.shopId,
                            orderId = existing.orderId,
                            deltaType = KitchenDeltaType.QTY_CHANGED,
                            itemId = oldItem.itemId,
                            itemName = oldItem.itemName,
                            deltaQty = -oldItem.quantity,
                            note = "Removed before DONE",
                            revisionSeq = nextRev,
                            deviceId = deviceId,
                            createdAtMillis = nowMillis
                        )
                    )
                    summaryParts.add("-${oldItem.quantity} ${oldItem.itemName}")
                }
            } else {
                val incomingQty = incoming.quantity.toInt().coerceIn(1, 99)
                val incomingNote = InputSanitizer.sanitizeText(incoming.comboBreakdown, 240)
                val diffQty = incomingQty - oldItem.quantity
                val noteChanged = incomingNote != oldItem.note
                when {
                    oldItem.status == TicketItemStatus.OUT_OF_STOCK -> {
                        // Item was previously cancelled/out-of-stock and Counter explicitly re-added it
                        resultItems.add(
                            oldItem.copy(
                                quantity = incomingQty,
                                note = incomingNote,
                                status = TicketItemStatus.QUEUED,
                                cancelReason = null,
                                chefCancelledUnacked = false,
                                needsAck = false,
                                deltaPendingQty = incomingQty,
                                updatedNoteHighlight = incomingNote != oldItem.note
                            )
                        )
                        deltas.add(
                            KitchenDelta(
                                deltaId = mutationIdFactory(),
                                ticketId = existing.ticketId,
                                shopId = existing.shopId,
                                orderId = existing.orderId,
                                deltaType = KitchenDeltaType.ADDED,
                                itemId = oldItem.itemId,
                                itemName = oldItem.itemName,
                                deltaQty = incomingQty,
                                note = incomingNote,
                                revisionSeq = nextRev,
                                deviceId = deviceId,
                                createdAtMillis = nowMillis
                            )
                        )
                        summaryParts.add("+$incomingQty ${oldItem.itemName}")
                    }
                    diffQty > 0 -> {
                        val bumpedStatus = when {
                            oldItem.status == TicketItemStatus.DONE && existing.status == TicketStatus.SERVED ->
                                TicketItemStatus.QUEUED
                            oldItem.status == TicketItemStatus.DONE ->
                                TicketItemStatus.COOKING
                            else -> oldItem.status
                        }
                        resultItems.add(
                            oldItem.copy(
                                quantity = incomingQty,
                                note = incomingNote,
                                status = bumpedStatus,
                                deltaPendingQty = oldItem.deltaPendingQty + diffQty,
                                updatedNoteHighlight = oldItem.updatedNoteHighlight || noteChanged
                            )
                        )
                        deltas.add(
                            KitchenDelta(
                                deltaId = mutationIdFactory(),
                                ticketId = existing.ticketId,
                                shopId = existing.shopId,
                                orderId = existing.orderId,
                                deltaType = KitchenDeltaType.ADDED,
                                itemId = oldItem.itemId,
                                itemName = oldItem.itemName,
                                deltaQty = diffQty,
                                note = incomingNote,
                                revisionSeq = nextRev,
                                deviceId = deviceId,
                                createdAtMillis = nowMillis
                            )
                        )
                        summaryParts.add("+$diffQty ${oldItem.itemName}")
                    }
                    diffQty < 0 -> {
                        val flagNeedsAck = oldItem.status == TicketItemStatus.DONE
                        resultItems.add(
                            oldItem.copy(
                                quantity = if (flagNeedsAck) oldItem.quantity else incomingQty,
                                note = incomingNote,
                                needsAck = oldItem.needsAck || flagNeedsAck,
                                updatedNoteHighlight = oldItem.updatedNoteHighlight || noteChanged
                            )
                        )
                        deltas.add(
                            KitchenDelta(
                                deltaId = mutationIdFactory(),
                                ticketId = existing.ticketId,
                                shopId = existing.shopId,
                                orderId = existing.orderId,
                                deltaType = KitchenDeltaType.QTY_CHANGED,
                                itemId = oldItem.itemId,
                                itemName = oldItem.itemName,
                                deltaQty = diffQty,
                                note = if (flagNeedsAck) "Reduced after DONE - needs ack" else incomingNote,
                                revisionSeq = nextRev,
                                deviceId = deviceId,
                                createdAtMillis = nowMillis
                            )
                        )
                        summaryParts.add(
                            if (flagNeedsAck) "Ack: $diffQty ${oldItem.itemName}" else "$diffQty ${oldItem.itemName}"
                        )
                    }
                    noteChanged -> {
                        resultItems.add(oldItem.copy(note = incomingNote, updatedNoteHighlight = true))
                        deltas.add(
                            KitchenDelta(
                                deltaId = mutationIdFactory(),
                                ticketId = existing.ticketId,
                                shopId = existing.shopId,
                                orderId = existing.orderId,
                                deltaType = KitchenDeltaType.NOTE_UPDATED,
                                itemId = oldItem.itemId,
                                itemName = oldItem.itemName,
                                note = incomingNote,
                                revisionSeq = nextRev,
                                deviceId = deviceId,
                                createdAtMillis = nowMillis
                            )
                        )
                        summaryParts.add("Note: ${oldItem.itemName}")
                    }
                    else -> {
                        resultItems.add(oldItem)
                    }
                }
            }
            existingByKey.remove(oldItem.lineKey)
        }

        // Brand-new line items added mid-prep
        for ((key, line) in nextByKey) {
            if (existing.items.any { it.lineKey == key }) continue
            val qty = line.quantity.toInt().coerceIn(1, 99)
            val cleanName = InputSanitizer.sanitizeText(line.itemName, 60)
            val cleanNote = InputSanitizer.sanitizeText(line.comboBreakdown, 240)
            resultItems.add(
                KitchenTicketItem(
                    lineKey = key,
                    itemId = line.itemId,
                    itemName = cleanName,
                    quantity = qty,
                    note = cleanNote,
                    status = TicketItemStatus.QUEUED,
                    deltaPendingQty = qty
                )
            )
            deltas.add(
                KitchenDelta(
                    deltaId = mutationIdFactory(),
                    ticketId = existing.ticketId,
                    shopId = existing.shopId,
                    orderId = existing.orderId,
                    deltaType = KitchenDeltaType.ADDED,
                    itemId = line.itemId,
                    itemName = cleanName,
                    deltaQty = qty,
                    note = cleanNote,
                    revisionSeq = nextRev,
                    deviceId = deviceId,
                    createdAtMillis = nowMillis
                )
            )
            summaryParts.add("+$qty $cleanName")
        }

        if (deltas.isEmpty()) return null

        val hasNewWork = deltas.any { it.deltaType == KitchenDeltaType.ADDED }
        val hasNeedsAck = resultItems.any { it.needsAck }
        val nextStatus = when {
            existing.status == TicketStatus.SERVED && hasNewWork -> TicketStatus.NEW
            existing.status == TicketStatus.SERVED && hasNeedsAck -> TicketStatus.READY
            hasNewWork && existing.status == TicketStatus.READY -> TicketStatus.PREPARING
            else -> existing.status
        }
        val primaryMutationId = deltas.first().deltaId
        val badgeSummary = summaryParts.take(3).joinToString(" • ").take(120)
        val stillUnackedChefCancellation = resultItems.any {
            it.status == TicketItemStatus.OUT_OF_STOCK && it.chefCancelledUnacked
        }
        val updated = existing.copy(
            status = nextStatus,
            revisionSeq = nextRev,
            mutationId = primaryMutationId,
            deviceId = deviceId,
            items = resultItems,
            hasUnackedChefCancellation = stillUnackedChefCancellation,
            hasUnreadDelta = true,
            deltaBadgeSummary = badgeSummary,
            updatedAtMillis = nowMillis
        )
        return TicketMutationResult(updated, deltas)
    }

    /**
     * Reconciles Counter bill lines against chef cancellations / stockouts on a KitchenTicket.
     * - If the entire ticket is CANCELLED, returns an empty list (caller cancels the order & frees tables).
     * - Otherwise filters out any OrderLine whose lineKey is marked OUT_OF_STOCK on the ticket.
     */
    fun reconcileOrderLinesWithTicket(
        orderLines: List<OrderLine>,
        ticket: KitchenTicket
    ): List<OrderLine> {
        if (ticket.status == TicketStatus.CANCELLED) return emptyList()
        val cancelledKeys = ticket.items
            .asSequence()
            .filter { it.status == TicketItemStatus.OUT_OF_STOCK }
            .map { it.lineKey }
            .toHashSet()
        if (cancelledKeys.isEmpty()) return orderLines
        return orderLines.filterNot { line -> buildLineKey(line) in cancelledKeys }
    }

    fun acknowledgeItemDelta(
        ticket: KitchenTicket,
        lineKey: String,
        deviceId: String,
        nowMillis: Long = System.currentTimeMillis(),
        mutationIdFactory: () -> String = { "mut_" + UUID.randomUUID().toString() }
    ): TicketMutationResult {
        val nextRev = ticket.revisionSeq + 1L
        val mutationId = mutationIdFactory()
        val updatedItems = ticket.items.map {
            if (it.lineKey == lineKey) {
                it.copy(needsAck = false, deltaPendingQty = 0, updatedNoteHighlight = false)
            } else it
        }
        val stillUnread = updatedItems.any { it.needsAck || it.deltaPendingQty > 0 || it.updatedNoteHighlight }
        val updated = ticket.copy(
            revisionSeq = nextRev,
            mutationId = mutationId,
            deviceId = deviceId,
            items = updatedItems,
            hasUnreadDelta = stillUnread,
            deltaBadgeSummary = if (stillUnread) ticket.deltaBadgeSummary else "",
            updatedAtMillis = nowMillis
        )
        val delta = KitchenDelta(
            deltaId = mutationId,
            ticketId = ticket.ticketId,
            shopId = ticket.shopId,
            orderId = ticket.orderId,
            deltaType = KitchenDeltaType.ACKNOWLEDGED,
            note = "Kitchen acknowledged delta",
            revisionSeq = nextRev,
            deviceId = deviceId,
            createdAtMillis = nowMillis,
            acknowledged = true
        )
        return TicketMutationResult(updated, listOf(delta))
    }

    fun acknowledgeChefCancellation(
        ticket: KitchenTicket,
        deviceId: String,
        nowMillis: Long = System.currentTimeMillis(),
        mutationIdFactory: () -> String = { "mut_" + UUID.randomUUID().toString() }
    ): TicketMutationResult {
        val nextRev = ticket.revisionSeq + 1L
        val mutationId = mutationIdFactory()
        val updatedItems = ticket.items.map { it.copy(chefCancelledUnacked = false) }
        val updated = ticket.copy(
            revisionSeq = nextRev,
            mutationId = mutationId,
            deviceId = deviceId,
            items = updatedItems,
            hasUnackedChefCancellation = false,
            updatedAtMillis = nowMillis
        )
        val delta = KitchenDelta(
            deltaId = mutationId,
            ticketId = ticket.ticketId,
            shopId = ticket.shopId,
            orderId = ticket.orderId,
            deltaType = KitchenDeltaType.ACKNOWLEDGED,
            note = "Counter acknowledged chef cancellation",
            revisionSeq = nextRev,
            deviceId = deviceId,
            createdAtMillis = nowMillis,
            acknowledged = true
        )
        return TicketMutationResult(updated, listOf(delta))
    }

    /**
     * Revenue protection gate:
     * NEVER blocks on READY status (Quick-Pay and walk-in settle anytime).
     * ONLY blocks when a chef-cancelled/stockout item has not yet been explicitly acknowledged.
     */
    fun checkSettlementGuard(ticket: KitchenTicket?): SettlementGuardResult {
        if (ticket == null || !ticket.hasUnackedChefCancellation) {
            return SettlementGuardResult.Allowed
        }
        return SettlementGuardResult.BlockedChefCancellation(
            ticketId = ticket.ticketId,
            orderNumberLabel = ticket.orderNumberLabel,
            cancelledItems = ticket.unackedCancelledItems,
            ticketReason = ticket.cancelReason
        )
    }

    /**
     * Deterministic queue ordering using server/receipt sequence rather than raw device clock.
     */
    fun sortQueue(tickets: List<KitchenTicket>): List<KitchenTicket> =
        tickets.sortedWith(
            compareBy<KitchenTicket>(
                { it.receiptSeq },
                { if (it.serverTimestampMillis > 0L) it.serverTimestampMillis else Long.MAX_VALUE },
                { it.ticketId }
            )
        )

    /**
     * Scopes active KDS board strictly to the current business day/shift.
     * Older SERVED / CANCELLED tickets roll into history automatically.
     */
    fun filterActiveShiftTickets(
        tickets: List<KitchenTicket>,
        todayBusinessDate: String
    ): List<KitchenTicket> = sortQueue(
        tickets.filter { ticket ->
            ticket.status.isActiveBoard &&
                (todayBusinessDate.isBlank() || ticket.businessDate == todayBusinessDate)
        }
    )

    fun filterHistoryTickets(
        tickets: List<KitchenTicket>,
        todayBusinessDate: String
    ): List<KitchenTicket> = tickets
        .filter { ticket ->
            !ticket.status.isActiveBoard ||
                (todayBusinessDate.isNotBlank() && ticket.businessDate != todayBusinessDate)
        }
        .sortedWith(
            compareByDescending<KitchenTicket> { it.updatedAtMillis }
                .thenByDescending { it.receiptSeq }
        )

    /**
     * Shift-scoped 86'd / out-of-stock item names for optional Counter warning banner.
     * Does NOT mutate retail stock or menu item active state.
     */
    fun extractShiftStockoutItems(
        tickets: List<KitchenTicket>,
        todayBusinessDate: String
    ): List<String> = tickets
        .asSequence()
        .filter { todayBusinessDate.isBlank() || it.businessDate == todayBusinessDate }
        .flatMap { it.items.asSequence() }
        .filter { it.status == TicketItemStatus.OUT_OF_STOCK && it.cancelReason == KitchenCancelReason.OUT_OF_STOCK }
        .map { it.itemName }
        .filter { it.isNotBlank() }
        .distinct()
        .sorted()
        .toList()
}
