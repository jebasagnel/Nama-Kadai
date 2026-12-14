package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class AppLanguage {
    ENGLISH,
    TANGLISH,
    HINGLISH;

    companion object {
        fun fromRaw(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: ENGLISH
    }
}

enum class OrderType {
    DINE_IN,
    TAKEAWAY;

    companion object {
        fun fromRaw(raw: String?): OrderType =
            entries.firstOrNull { it.name == raw } ?: DINE_IN
    }
}

enum class OrderStatus {
    ORDERED,
    COMPLETED,
    CANCELLED;

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: ORDERED
    }
}

enum class PaymentMethod(val wireValue: String) {
    NONE(""),
    CASH("CASH"),
    UPI("UPI"),
    SPLIT("SPLIT");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.wireValue == raw || it.name == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class RestaurantProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerName: String = "",
    val restaurantName: String = "",
    val mobileNumber: String = "",
    val language: String = AppLanguage.ENGLISH.name,
    val businessDayEndMinutes: Long = 0L,
    val pendingBusinessDayEndMinutes: Long = 0L,
    val pendingBusinessDayEffectiveDate: String = "",
    val setupCompleted: Boolean = false,
    val settingsPinHash: String = "",
    val upiQrBase64: String = "",
    val upiId: String = "",
    val biometricEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val appLanguage: AppLanguage get() = AppLanguage.fromRaw(language)
}

/**
 * Reserved categoryId sentinel assigned when an item is removed from a category
 * without deleting it from the master menu. Matches Firestore `isValidId` regex.
 */
const val UNASSIGNED_CATEGORY_ID = "uncategorized"

enum class DietaryType(val wireValue: String) {
    VEG("veg"),
    NON_VEG("non-veg");

    companion object {
        fun fromRaw(raw: Any?): DietaryType = when (raw) {
            is DietaryType -> raw
            is Boolean -> if (raw) VEG else NON_VEG
            is String -> {
                val norm = raw.trim().lowercase()
                when (norm) {
                    "non-veg", "non_veg", "nonveg", "non veg", "false", "n", "nonveg_item" -> NON_VEG
                    else -> VEG
                }
            }
            else -> VEG
        }
    }
}

@Keep
@IgnoreExtraProperties
data class MenuCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenuItem(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val name: String = "",
    val pricePaise: Long = 0L,
    val active: Boolean = true,
    val archived: Boolean = false,
    val photoBase64: String = "",
    @get:com.google.firebase.firestore.Exclude val dietaryType: String = DietaryType.VEG.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:com.google.firebase.firestore.Exclude
    val dietaryEnum: DietaryType
        get() = DietaryType.fromRaw(dietaryType)

    @get:com.google.firebase.firestore.Exclude
    val isVeg: Boolean
        get() = dietaryEnum == DietaryType.VEG
}

@Keep
@IgnoreExtraProperties
data class DiningTable(
    @DocumentId val id: String = "",
    val name: String = "",
    val totalSeats: Long = 1L,
    val occupiedSeats: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val freeSeats: Int get() = (totalSeats - occupiedSeats).coerceAtLeast(0L).toInt()
}

@Keep
@IgnoreExtraProperties
data class OrderLine(
    val itemId: String = "",
    val itemName: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val unitPricePaise: Long = 0L,
    val quantity: Long = 1L,
    val comboBreakdown: String = ""
) {
    val lineTotalPaise: Long get() = unitPricePaise * quantity

    fun toMap(): Map<String, Any> = buildMap {
        val cleanItemId = com.example.security.InputSanitizer.sanitizeText(itemId, 128)
        val cleanItemName = com.example.security.InputSanitizer.sanitizeText(itemName, 60)
        val cleanCategoryId = com.example.security.InputSanitizer.sanitizeText(categoryId, 128)
        val cleanCategoryName = com.example.security.InputSanitizer.sanitizeText(categoryName, 40)
        val cleanBreakdown = com.example.security.InputSanitizer.sanitizeText(comboBreakdown, 240)
        put("itemId", cleanItemId)
        put("itemName", cleanItemName)
        put("categoryId", cleanCategoryId)
        put("categoryName", cleanCategoryName)
        put("unitPricePaise", unitPricePaise.coerceIn(0L, 9_999_999L))
        put("quantity", quantity.coerceIn(1L, 99L))
        if (cleanBreakdown.isNotBlank()) {
            put("comboBreakdown", cleanBreakdown)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class TableSeatAllocation(
    val tableId: String = "",
    val tableName: String = "",
    val seatsCount: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "tableId" to tableId,
        "tableName" to tableName,
        "seatsCount" to seatsCount
    )
}

@Keep
@IgnoreExtraProperties
data class LinkedSeat(
    val tableId: String = "",
    val tableName: String = "",
    val chairId: String = "",
    val chairLabel: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "tableId" to tableId,
        "tableName" to tableName,
        "chairId" to chairId,
        "chairLabel" to chairLabel
    )
}

fun buildChairId(tableId: String, chairIndex: Int): String = "${tableId}_seat_$chairIndex"

fun parseChairIndex(chairId: String): Int? =
    chairId.substringAfterLast("_seat_", "").toIntOrNull()

fun buildChairLabel(chairIndex: Int): String = "Seat ${chairIndex + 1}"

fun shortTableBadge(tableName: String): String {
    val trimmed = tableName.trim()
    if (trimmed.isEmpty()) return ""
    val tableNumMatch = Regex("^table\\s+(.+)$", RegexOption.IGNORE_CASE).find(trimmed)
    if (tableNumMatch != null) {
        return "T${tableNumMatch.groupValues[1].trim()}"
    }
    return if (trimmed.length <= 5) trimmed else trimmed.take(4)
}

enum class ChairOccupancyStatus {
    FREE,
    OCCUPIED_PRIMARY,
    OCCUPIED_LINKED
}

data class ChairState(
    val tableId: String,
    val tableName: String,
    val chairIndex: Int,
    val chairId: String,
    val chairLabel: String,
    val status: ChairOccupancyStatus,
    val ownerOrder: RestaurantOrder? = null,
    val ownerPrimaryTableName: String = "",
    val ownerBadge: String = "",
    val linkedSeat: LinkedSeat? = null
)

fun mergeSeatAllocations(allocations: List<TableSeatAllocation>): List<TableSeatAllocation> {
    if (allocations.isEmpty()) return emptyList()
    val byId = linkedMapOf<String, TableSeatAllocation>()
    for (alloc in allocations) {
        if (alloc.tableId.isBlank() || alloc.seatsCount <= 0L) continue
        val existing = byId[alloc.tableId]
        byId[alloc.tableId] = if (existing == null) {
            alloc
        } else {
            existing.copy(
                tableName = existing.tableName.ifBlank { alloc.tableName },
                seatsCount = existing.seatsCount + alloc.seatsCount
            )
        }
    }
    return byId.values.toList()
}

fun buildCombinedTableName(allocations: List<TableSeatAllocation>, maxLength: Int = 100): String {
    val clean = allocations.filter { it.tableId.isNotBlank() && it.seatsCount > 0L }
    if (clean.isEmpty()) return ""
    if (clean.size == 1) return clean.first().tableName.trim().take(maxLength)
    val joined = clean.joinToString(" + ") { it.tableName.trim().ifBlank { it.tableId } }
    return if (joined.length <= maxLength) joined else joined.take((maxLength - 1).coerceAtLeast(1)) + "…"
}

@Keep
@IgnoreExtraProperties
data class RestaurantOrder(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val orderType: String = OrderType.DINE_IN.name,
    val status: String = OrderStatus.ORDERED.name,
    val tableId: String = "",
    val tableName: String = "",
    val peopleCount: Long = 0L,
    val seatAllocations: List<TableSeatAllocation> = emptyList(),
    val linkedSeats: List<LinkedSeat> = emptyList(),
    val takeawayCode: String = "",
    val takeawayNumber: Long = 0L,
    val customerName: String = "",
    val businessDate: String = "",
    val lines: List<OrderLine> = emptyList(),
    val totalPaise: Long = 0L,
    val paymentMethod: String = "",
    val cashAmount: Double = 0.0,
    val upiAmount: Double = 0.0,
    val amountReceivedPaise: Long = 0L,
    val paymentRequestId: String = "",
    val collected: Boolean = false,
    val paidAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: OrderType get() = OrderType.fromRaw(orderType)
    val statusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
    val paymentEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val totalItemsCount: Int get() = lines.sumOf { it.quantity.toInt() }

    fun effectiveCashPaise(): Long {
        val explicitCash = kotlin.math.round(cashAmount.coerceAtLeast(0.0) * 100.0).toLong()
        val explicitUpi = kotlin.math.round(upiAmount.coerceAtLeast(0.0) * 100.0).toLong()
        if (explicitCash > 0L || explicitUpi > 0L) {
            return if (totalPaise > 0L) explicitCash.coerceIn(0L, totalPaise) else explicitCash
        }
        return if (paymentEnum == PaymentMethod.CASH) totalPaise.coerceAtLeast(0L) else 0L
    }

    fun effectiveUpiPaise(): Long {
        val explicitCash = kotlin.math.round(cashAmount.coerceAtLeast(0.0) * 100.0).toLong()
        val explicitUpi = kotlin.math.round(upiAmount.coerceAtLeast(0.0) * 100.0).toLong()
        if (explicitCash > 0L || explicitUpi > 0L) {
            return if (totalPaise > 0L) explicitUpi.coerceIn(0L, totalPaise) else explicitUpi
        }
        return if (paymentEnum == PaymentMethod.UPI) totalPaise.coerceAtLeast(0L) else 0L
    }

    fun isSplitPayment(): Boolean = effectiveCashPaise() > 0L && effectiveUpiPaise() > 0L

    fun splitBreakdownText(): String {
        val upi = effectiveUpiPaise()
        val cash = effectiveCashPaise()
        if (upi <= 0L || cash <= 0L) return ""
        return "Split: ${com.example.util.BusinessDayUtils.formatRupees(upi)} UPI + ${com.example.util.BusinessDayUtils.formatRupees(cash)} Cash"
    }

    fun primaryTableNameOnly(): String {
        val allocName = seatAllocations.firstOrNull { it.tableId == tableId }?.tableName?.trim().orEmpty()
        if (allocName.isNotEmpty()) return allocName
        val raw = tableName.trim()
        return if (raw.contains(" + ")) raw.substringBefore(" + ").trim() else raw
    }

    fun primarySeatsCount(): Long {
        if (typeEnum != OrderType.DINE_IN) return 0L
        val fromAlloc = seatAllocations.firstOrNull { it.tableId == tableId }?.seatsCount
        if (fromAlloc != null && fromAlloc > 0L) return fromAlloc
        return (peopleCount - linkedSeats.size.toLong()).coerceAtLeast(if (tableId.isNotBlank() && peopleCount > 0L) 1L else 0L)
    }

    fun effectiveAllocations(): List<TableSeatAllocation> {
        if (typeEnum != OrderType.DINE_IN) return emptyList()
        if (seatAllocations.isNotEmpty()) {
            val normalized = mergeSeatAllocations(seatAllocations)
            if (normalized.isNotEmpty()) return normalized
        }
        if (linkedSeats.isNotEmpty() && tableId.isNotBlank()) {
            val ownCount = (peopleCount - linkedSeats.size.toLong()).coerceAtLeast(1L)
            val primary = TableSeatAllocation(
                tableId = tableId,
                tableName = primaryTableNameOnly(),
                seatsCount = ownCount
            )
            val linkedAllocs = linkedSeats
                .filter { it.tableId.isNotBlank() }
                .groupBy { it.tableId }
                .map { (tid, seats) ->
                    TableSeatAllocation(
                        tableId = tid,
                        tableName = seats.first().tableName,
                        seatsCount = seats.size.toLong()
                    )
                }
            return mergeSeatAllocations(listOf(primary) + linkedAllocs)
        }
        return if (tableId.isNotBlank() && peopleCount > 0L) {
            listOf(TableSeatAllocation(tableId = tableId, tableName = tableName, seatsCount = peopleCount))
        } else {
            emptyList()
        }
    }

    val isMergedTableOrder: Boolean
        get() = linkedSeats.isNotEmpty() || effectiveAllocations().size > 1

    fun formattedTableDisplay(): String {
        val allocs = effectiveAllocations()
        if (allocs.size <= 1) return tableName
        return allocs.joinToString(" + ") { alloc ->
            val name = alloc.tableName.ifBlank { alloc.tableId }
            "$name (${alloc.seatsCount})"
        }
    }

    fun dineInTokenLabel(): String {
        if (typeEnum != OrderType.DINE_IN) return ""
        val trimmed = takeawayCode.trim()
        if (trimmed.isNotEmpty()) return trimmed
        return if (takeawayNumber > 0L) "D-%03d".format(Locale.US, takeawayNumber) else ""
    }

    fun displayOrderTitle(
        dineInFallback: String,
        takeawayFallback: String,
        tableOrderLabel: String? = null,
        includeCustomer: Boolean = false
    ): String {
        if (typeEnum == OrderType.TAKEAWAY) {
            return takeawayCode.ifBlank {
                if (takeawayNumber > 0L) "T-%03d".format(Locale.US, takeawayNumber) else takeawayFallback
            }
        }
        val token = dineInTokenLabel()
        val cleanTable = tableName.trim()
        val base = when {
            cleanTable.isNotEmpty() && token.isNotEmpty() && tableOrderLabel == null -> "$cleanTable · $token"
            cleanTable.isNotEmpty() -> cleanTable
            token.isNotEmpty() -> token
            else -> dineInFallback
        }
        return when {
            tableOrderLabel != null -> "$base · $tableOrderLabel"
            includeCustomer && customerName.isNotBlank() -> "$base · ${customerName.trim()}"
            else -> base
        }
    }
}

data class DayBarStat(
    val businessDate: String,
    val label: String,
    val totalSalesPaise: Long,
    val ordersCount: Int
)

data class CategorySalesStat(
    val categoryName: String,
    val quantity: Int,
    val totalPaise: Long
)

data class ItemSalesStat(
    val itemName: String,
    val quantity: Int,
    val totalPaise: Long
)

data class DailyAnalytics(
    val businessDate: String,
    val totalSalesPaise: Long,
    val previousSalesPaise: Long,
    val ordersCompleted: Int,
    val previousOrdersCompleted: Int,
    val guestsServed: Int,
    val previousGuestsServed: Int,
    val averageBillPaise: Long,
    val previousAverageBillPaise: Long,
    val cashSalesPaise: Long,
    val cashOrdersCount: Int,
    val upiSalesPaise: Long,
    val upiOrdersCount: Int,
    val dineInSalesPaise: Long,
    val dineInOrdersCount: Int,
    val takeawaySalesPaise: Long,
    val takeawayOrdersCount: Int,
    val last7Days: List<DayBarStat>,
    val categorySales: List<CategorySalesStat>,
    val itemSales: List<ItemSalesStat>
)
