package com.example.kds

enum class KitchenAlertKind {
    NEW_ORDER,
    ADD_ON
}

data class KitchenOrderAlert(
    val ticketId: String,
    val orderNumberLabel: String,
    val tableOrTypeLabel: String,
    val summaryText: String,
    val kind: KitchenAlertKind,
    val revisionSeq: Long
)

/**
 * Stateful, testable detector that turns live KitchenTicket snapshots into incoming Kitchen alerts.
 *
 * Guarantees:
 * - Absorbs initial local/remote backlog on startup or reinstall so chefs aren't spammed.
 * - Ignores self-echoes when [KitchenTicket.deviceId] matches [currentDeviceKey].
 * - Fires on brand-new active tickets (`NEW`) and mid-meal / post-`SERVED` add-ons.
 * - Enforces Owner/Counter-only control over the global Kitchen sound toggle.
 */
class KitchenOrderAlertTracker {
    private val knownRevisions = mutableMapOf<String, Long>()
    private val knownStatuses = mutableMapOf<String, TicketStatus>()
    private val lastAlertedRevisions = mutableMapOf<String, Long>()
    private var baselineInitialized = false

    @Synchronized
    fun reset() {
        knownRevisions.clear()
        knownStatuses.clear()
        lastAlertedRevisions.clear()
        baselineInitialized = false
    }

    @Synchronized
    fun hasBaseline(): Boolean = baselineInitialized

    @Synchronized
    fun absorbBaseline(tickets: List<KitchenTicket>) {
        for (ticket in tickets) {
            knownRevisions[ticket.ticketId] = maxOf(knownRevisions[ticket.ticketId] ?: 0L, ticket.revisionSeq)
            knownStatuses[ticket.ticketId] = ticket.status
            lastAlertedRevisions[ticket.ticketId] = maxOf(lastAlertedRevisions[ticket.ticketId] ?: 0L, ticket.revisionSeq)
        }
        baselineInitialized = true
    }

    /**
     * First remote snapshot hydration on a fresh/reinstalled device absorbs backlog silently.
     */
    @Synchronized
    fun reconcileInitialRemoteBatch(tickets: List<KitchenTicket>) {
        absorbBaseline(tickets)
    }

    @Synchronized
    fun evaluate(
        tickets: List<KitchenTicket>,
        todayBusinessDate: String,
        currentDeviceKey: String,
        allowAlerts: Boolean
    ): List<KitchenOrderAlert> {
        if (!baselineInitialized) {
            absorbBaseline(tickets)
            return emptyList()
        }

        val alerts = mutableListOf<KitchenOrderAlert>()
        for (ticket in tickets) {
            val prevRev = knownRevisions[ticket.ticketId]
            val prevStatus = knownStatuses[ticket.ticketId]
            val isNewerRevision = prevRev == null || ticket.revisionSeq > prevRev

            if (isNewerRevision) {
                knownRevisions[ticket.ticketId] = ticket.revisionSeq
                knownStatuses[ticket.ticketId] = ticket.status
            } else {
                knownStatuses[ticket.ticketId] = ticket.status
                continue
            }

            if (!allowAlerts) continue
            if (todayBusinessDate.isNotBlank() && ticket.businessDate != todayBusinessDate) continue
            if (!ticket.status.isActiveBoard) continue

            // Ignore self-echoes initiated by the chef on this exact device.
            if (currentDeviceKey.isNotBlank() && ticket.deviceId == currentDeviceKey) {
                lastAlertedRevisions[ticket.ticketId] = ticket.revisionSeq
                continue
            }

            val lastAlerted = lastAlertedRevisions[ticket.ticketId] ?: 0L
            if (ticket.revisionSeq <= lastAlerted) continue

            val kind = when {
                prevRev == null && ticket.status == TicketStatus.NEW -> KitchenAlertKind.NEW_ORDER
                prevRev == null && (ticket.hasUnreadDelta || ticket.hasNeedsAckItem) -> KitchenAlertKind.ADD_ON
                prevStatus == TicketStatus.SERVED && (ticket.hasUnreadDelta || ticket.hasNeedsAckItem) -> KitchenAlertKind.ADD_ON
                prevRev != null && (ticket.hasUnreadDelta || ticket.hasNeedsAckItem) -> KitchenAlertKind.ADD_ON
                else -> null
            } ?: continue

            lastAlertedRevisions[ticket.ticketId] = ticket.revisionSeq
            alerts.add(
                KitchenOrderAlert(
                    ticketId = ticket.ticketId,
                    orderNumberLabel = ticket.orderNumberLabel.ifBlank { "#${ticket.ticketId.takeLast(4).uppercase()}" },
                    tableOrTypeLabel = ticket.tableName.ifBlank { ticket.orderType.replace('_', ' ') },
                    summaryText = formatSummaryLabel(ticket),
                    kind = kind,
                    revisionSeq = ticket.revisionSeq
                )
            )
        }
        return alerts
    }

    companion object {
        fun isSoundToggleAllowed(role: DeviceRole): Boolean = role == DeviceRole.COUNTER

        fun notificationIdForTicket(ticketId: String): Int {
            val hash = ticketId.hashCode() and 0x0FFF
            return 5200 + hash
        }

        fun formatSummaryLabel(ticket: KitchenTicket): String {
            if (ticket.hasUnreadDelta && ticket.deltaBadgeSummary.isNotBlank()) {
                return ticket.deltaBadgeSummary
            }
            val cookable = ticket.items.filter { it.isCookable }
            val source = if (cookable.isNotEmpty()) cookable else ticket.items
            if (source.isEmpty()) return ticket.orderNumberLabel
            val head = source.take(2).joinToString(", ") { "${it.quantity}x ${it.itemName}" }
            val extra = source.size - 2
            return if (extra > 0) "$head +$extra" else head
        }
    }
}
