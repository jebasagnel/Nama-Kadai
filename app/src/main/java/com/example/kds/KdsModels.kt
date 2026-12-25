package com.example.kds

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

enum class DeviceRole {
    COUNTER,
    KITCHEN;

    companion object {
        fun fromRaw(raw: String?): DeviceRole =
            entries.firstOrNull { it.name == raw } ?: COUNTER
    }
}

enum class Capability {
    VIEW_KITCHEN_QUEUE,
    UPDATE_PREP_STATUS,
    MARK_STOCKOUT,
    CREATE_ORDER,
    SETTLE_BILL,
    VIEW_REPORTS,
    EDIT_MASTER_MENU,
    SWITCH_ROLE
}

enum class PinProtectedTarget {
    REPORTS,
    SETTINGS,
    MENU_MASTER,
    EXIT_KITCHEN_MODE
}

object CapabilityGate {
    fun hasCapability(
        role: DeviceRole,
        capability: Capability,
        kdsEnabled: Boolean
    ): Boolean = when (role) {
        DeviceRole.COUNTER -> when (capability) {
            Capability.CREATE_ORDER,
            Capability.SETTLE_BILL,
            Capability.VIEW_REPORTS,
            Capability.EDIT_MASTER_MENU,
            Capability.SWITCH_ROLE -> true
            Capability.VIEW_KITCHEN_QUEUE -> kdsEnabled
            Capability.UPDATE_PREP_STATUS,
            Capability.MARK_STOCKOUT -> false
        }
        DeviceRole.KITCHEN -> when (capability) {
            Capability.VIEW_KITCHEN_QUEUE -> kdsEnabled
            Capability.UPDATE_PREP_STATUS,
            Capability.MARK_STOCKOUT -> kdsEnabled
            Capability.SWITCH_ROLE -> true
            Capability.CREATE_ORDER,
            Capability.SETTLE_BILL,
            Capability.VIEW_REPORTS,
            Capability.EDIT_MASTER_MENU -> false
        }
    }

    fun requiresOwnerPin(
        ownerPinGuardEnabled: Boolean,
        hasConfiguredPin: Boolean,
        target: PinProtectedTarget
    ): Boolean {
        if (!ownerPinGuardEnabled || !hasConfiguredPin) return false
        return when (target) {
            PinProtectedTarget.REPORTS,
            PinProtectedTarget.SETTINGS,
            PinProtectedTarget.MENU_MASTER,
            PinProtectedTarget.EXIT_KITCHEN_MODE -> true
        }
    }

    fun canSwitchRole(
        kdsEnabled: Boolean,
        targetRole: DeviceRole
    ): Boolean = when (targetRole) {
        DeviceRole.COUNTER -> true
        DeviceRole.KITCHEN -> kdsEnabled
    }
}

enum class TicketStatus {
    NEW,
    PREPARING,
    READY,
    SERVED,
    CANCELLED;

    val isActiveBoard: Boolean
        get() = this == NEW || this == PREPARING || this == READY

    companion object {
        fun fromRaw(raw: String?): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class TicketItemStatus {
    QUEUED,
    COOKING,
    DONE,
    OUT_OF_STOCK;

    companion object {
        fun fromRaw(raw: String?): TicketItemStatus =
            entries.firstOrNull { it.name == raw } ?: QUEUED
    }
}

enum class KitchenCancelReason {
    OUT_OF_STOCK,
    DUPLICATE,
    CUSTOMER_CHANGE;

    companion object {
        fun fromRaw(raw: String?): KitchenCancelReason? =
            if (raw.isNullOrBlank()) null else entries.firstOrNull { it.name == raw }
    }
}

enum class KitchenDeltaType {
    ADDED,
    QTY_CHANGED,
    NOTE_UPDATED,
    ITEM_CANCELLED,
    TICKET_CANCELLED,
    STATUS_CHANGED,
    RECALLED,
    ACKNOWLEDGED;

    companion object {
        fun fromRaw(raw: String?): KitchenDeltaType =
            entries.firstOrNull { it.name == raw } ?: ADDED
    }
}

@Keep
@IgnoreExtraProperties
data class KitchenTicketItem(
    val lineKey: String = "",
    val itemId: String = "",
    val itemName: String = "",
    val quantity: Int = 1,
    val note: String = "",
    val status: TicketItemStatus = TicketItemStatus.QUEUED,
    val cancelReason: KitchenCancelReason? = null,
    val chefCancelledUnacked: Boolean = false,
    val needsAck: Boolean = false,
    val deltaPendingQty: Int = 0,
    val updatedNoteHighlight: Boolean = false
) {
    val isCookable: Boolean
        get() = status != TicketItemStatus.OUT_OF_STOCK && !chefCancelledUnacked
}

@Keep
@IgnoreExtraProperties
data class KitchenDelta(
    val deltaId: String = "",
    val ticketId: String = "",
    val shopId: String = "",
    val orderId: String = "",
    val deltaType: KitchenDeltaType = KitchenDeltaType.ADDED,
    val itemId: String = "",
    val itemName: String = "",
    val deltaQty: Int = 0,
    val note: String = "",
    val reasonCode: KitchenCancelReason? = null,
    val revisionSeq: Long = 1L,
    val deviceId: String = "",
    val createdAtMillis: Long = 0L,
    val serverTimestampMillis: Long = 0L,
    val acknowledged: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class KitchenTicket(
    val ticketId: String = "",
    val shopId: String = "",
    val orderId: String = "",
    val orderNumberLabel: String = "",
    val tableName: String = "",
    val orderType: String = "",
    val businessDate: String = "",
    val status: TicketStatus = TicketStatus.NEW,
    val receiptSeq: Long = 0L,
    val revisionSeq: Long = 1L,
    val mutationId: String = "",
    val deviceId: String = "",
    val items: List<KitchenTicketItem> = emptyList(),
    val cancelReason: KitchenCancelReason? = null,
    val hasUnackedChefCancellation: Boolean = false,
    val hasUnreadDelta: Boolean = false,
    val deltaBadgeSummary: String = "",
    val createdAtMillis: Long = 0L,
    val serverTimestampMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val unackedCancelledItems: List<KitchenTicketItem>
        get() = items.filter { it.chefCancelledUnacked || (it.status == TicketItemStatus.OUT_OF_STOCK && hasUnackedChefCancellation) }

    val hasNeedsAckItem: Boolean
        get() = items.any { it.needsAck }

    val totalDeltaQtyHighlight: Int
        get() = items.sumOf { it.deltaPendingQty.coerceAtLeast(0) }
}
