package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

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
    UPI("UPI");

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
    val appLockEnabled: Boolean = true,
    val appLockConfigured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val appLanguage: AppLanguage get() = AppLanguage.fromRaw(language)
    val effectiveAppLockEnabled: Boolean get() = if (appLockConfigured) appLockEnabled else true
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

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
    val quantity: Long = 1L
) {
    val lineTotalPaise: Long get() = unitPricePaise * quantity

    fun toMap(): Map<String, Any> = mapOf(
        "itemId" to itemId,
        "itemName" to itemName,
        "categoryId" to categoryId,
        "categoryName" to categoryName,
        "unitPricePaise" to unitPricePaise,
        "quantity" to quantity
    )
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
    val takeawayCode: String = "",
    val takeawayNumber: Long = 0L,
    val customerName: String = "",
    val businessDate: String = "",
    val lines: List<OrderLine> = emptyList(),
    val totalPaise: Long = 0L,
    val paymentMethod: String = "",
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
