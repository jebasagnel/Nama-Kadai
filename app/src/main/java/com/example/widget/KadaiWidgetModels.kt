package com.example.widget

import com.example.data.local.OrderRecordEntity
import com.example.data.model.AppLanguage
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.i18n.AppStrings
import com.example.i18n.UiStrings
import com.example.util.BusinessDayUtils

object KadaiWidgetRoutes {
    const val EXTRA_WIDGET_ROUTE = "kadai_widget_route"
    const val ROUTE_NEW_ORDER = "new_order"
    const val ROUTE_TABLES = "tables"
    const val ROUTE_SALES = "sales"
    const val ROUTE_ORDERS = "orders"
}

data class ActiveBillRow(
    val orderId: String,
    val title: String,
    val subtitle: String,
    val amountText: String,
    val isDineIn: Boolean
)

data class KadaiWidgetSnapshot(
    val isSignedIn: Boolean = false,
    val shopName: String = "",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val tableManagementEnabled: Boolean = true,
    val businessDate: String = "",
    val totalSalesPaise: Long = 0L,
    val cashSalesPaise: Long = 0L,
    val upiSalesPaise: Long = 0L,
    val completedOrdersCount: Int = 0,
    val openBillsCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val activeBills: List<ActiveBillRow> = emptyList()
)

class WidgetLocalizedStrings(
    val language: AppLanguage,
    val base: UiStrings = AppStrings.get(language)
) {
    val appName: String get() = base.appTitle
    val newOrderLabel: String get() = base.newOrder
    val compactNewOrderLabel: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Bill"
            AppLanguage.TANGLISH -> "பில்"
            AppLanguage.HINGLISH -> "बिल"
        }
    val takeawayLabel: String get() = base.takeawayLabel
    val todaySalesLabel: String get() = base.kpiSalesToday
    val cashLabel: String get() = base.cashLabel
    val upiLabel: String get() = base.upiLabel
    val maskedSalesAmount: String get() = base.salesHiddenMask
    val dineInFallback: String get() = base.dineInLabel
    val takeawayFallback: String get() = base.takeawayLabel

    val tablesLabel: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Tables"
            AppLanguage.TANGLISH -> "டேபிள்"
            AppLanguage.HINGLISH -> "टेबल"
        }

    fun secondaryQuickLabel(tableManagementEnabled: Boolean): String =
        if (tableManagementEnabled) tablesLabel else takeawayLabel

    val activeFloorTitle: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Open Bills"
            AppLanguage.TANGLISH -> "திறந்த பில்கள்"
            AppLanguage.HINGLISH -> "खुले बिल"
        }

    val noOpenBillsLabel: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "All bills settled"
            AppLanguage.TANGLISH -> "அனைத்து பில்லும் முடிந்தது"
            AppLanguage.HINGLISH -> "सभी बिल सेटल"
        }

    val signInPrompt: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Sign in to view shop"
            AppLanguage.TANGLISH -> "பார்க்க சைன் இன் செய்யவும்"
            AppLanguage.HINGLISH -> "देखने के लिए साइन इन करें"
        }

    val maskedSplitSummary: String
        get() = "${cashLabel} ••• · ${upiLabel} •••"

    fun completedOrdersText(count: Int): String {
        val safe = count.coerceAtLeast(0)
        return when (language) {
            AppLanguage.ENGLISH -> if (safe == 1) "1 order" else "$safe orders"
            AppLanguage.TANGLISH -> "$safe ஆர்டர்"
            AppLanguage.HINGLISH -> if (safe == 1) "1 ऑर्डर" else "$safe ऑर्डर्स"
        }
    }

    fun openBillsCountText(count: Int): String {
        val safe = count.coerceAtLeast(0)
        return when (language) {
            AppLanguage.ENGLISH -> if (safe == 1) "1 open" else "$safe open"
            AppLanguage.TANGLISH -> "$safe திறப்பு"
            AppLanguage.HINGLISH -> if (safe == 1) "1 खुला" else "$safe खुले"
        }
    }

    fun pendingSyncText(count: Int): String {
        val safe = count.coerceAtLeast(0)
        return when (language) {
            AppLanguage.ENGLISH -> "$safe pending"
            AppLanguage.TANGLISH -> "$safe பாக்கி"
            AppLanguage.HINGLISH -> "$safe पेंडिंग"
        }
    }

    fun moreBillsText(extraCount: Int): String {
        val safe = extraCount.coerceAtLeast(0)
        return when (language) {
            AppLanguage.ENGLISH -> "+$safe more"
            AppLanguage.TANGLISH -> "+$safe மேலும்"
            AppLanguage.HINGLISH -> "+$safe और"
        }
    }

    fun itemCountShort(count: Int): String {
        val safe = count.coerceAtLeast(0)
        return when (language) {
            AppLanguage.ENGLISH -> if (safe == 1) "1 item" else "$safe items"
            AppLanguage.TANGLISH -> "$safe ஐட்டம்"
            AppLanguage.HINGLISH -> "$safe आइटम"
        }
    }

    fun privacyToggleDesc(isMasked: Boolean): String =
        if (isMasked) base.showSalesDesc else base.hideSalesDesc
}

object KadaiWidgetSnapshotMapper {
    const val MAX_ACTIVE_FLOOR_ROWS = 3
    private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun buildSnapshot(
        uid: String,
        shopName: String,
        language: AppLanguage,
        tableManagementEnabled: Boolean,
        businessDayEndMinutes: Int,
        nowMillis: Long,
        entities: List<OrderRecordEntity>
    ): KadaiWidgetSnapshot {
        val cleanUid = uid.trim()
        val bizDate = BusinessDayUtils.computeBusinessDate(nowMillis, businessDayEndMinutes)
        if (cleanUid.isEmpty()) {
            return KadaiWidgetSnapshot(
                isSignedIn = false,
                shopName = "",
                language = language,
                tableManagementEnabled = tableManagementEnabled,
                businessDate = bizDate
            )
        }

        val strings = WidgetLocalizedStrings(language)
        val userEntities = entities.filter { it.uid == cleanUid }

        var totalSalesPaise = 0L
        var cashSalesPaise = 0L
        var upiSalesPaise = 0L
        var completedOrdersCount = 0
        var pendingSyncCount = 0
        val activeEntities = mutableListOf<OrderRecordEntity>()

        for (entity in userEntities) {
            if (entity.syncPending) {
                pendingSyncCount++
            }
            when (entity.status) {
                OrderStatus.COMPLETED.name -> {
                    val orderBizDate = resolveEffectiveBizDate(entity, businessDayEndMinutes)
                    if (orderBizDate == bizDate) {
                        val domain = entity.toRestaurantOrder()
                        totalSalesPaise += domain.totalPaise.coerceAtLeast(0L)
                        cashSalesPaise += domain.effectiveCashPaise()
                        upiSalesPaise += domain.effectiveUpiPaise()
                        completedOrdersCount++
                    }
                }

                OrderStatus.ORDERED.name -> {
                    activeEntities.add(entity)
                }
            }
        }

        val sortedActive = activeEntities.sortedByDescending {
            it.createdAtMillis.takeIf { ts -> ts > 0L } ?: it.updatedAtMillis
        }
        val activeRows = sortedActive
            .take(MAX_ACTIVE_FLOOR_ROWS)
            .map { entity ->
                val domain = entity.toRestaurantOrder()
                val title = domain.displayOrderTitle(
                    dineInFallback = strings.dineInFallback,
                    takeawayFallback = strings.takeawayFallback,
                    includeCustomer = true
                )
                val itemsCount = domain.totalItemsCount
                val subtitle = if (domain.typeEnum == OrderType.DINE_IN && domain.peopleCount > 0L) {
                    val guests = domain.peopleCount.toInt()
                    val guestPart = if (language == AppLanguage.ENGLISH) {
                        if (guests == 1) "1 guest" else "$guests guests"
                    } else {
                        strings.base.peopleCountShort.format(guests)
                    }
                    if (itemsCount > 0) "$guestPart · ${strings.itemCountShort(itemsCount)}" else guestPart
                } else {
                    if (itemsCount > 0) strings.itemCountShort(itemsCount) else strings.takeawayFallback
                }
                ActiveBillRow(
                    orderId = domain.id,
                    title = title,
                    subtitle = subtitle,
                    amountText = BusinessDayUtils.formatRupees(domain.totalPaise.coerceAtLeast(0L)),
                    isDineIn = domain.typeEnum == OrderType.DINE_IN
                )
            }

        return KadaiWidgetSnapshot(
            isSignedIn = true,
            shopName = shopName.trim(),
            language = language,
            tableManagementEnabled = tableManagementEnabled,
            businessDate = bizDate,
            totalSalesPaise = totalSalesPaise,
            cashSalesPaise = cashSalesPaise,
            upiSalesPaise = upiSalesPaise,
            completedOrdersCount = completedOrdersCount,
            openBillsCount = sortedActive.size,
            pendingSyncCount = pendingSyncCount,
            activeBills = activeRows
        )
    }

    private fun resolveEffectiveBizDate(
        entity: OrderRecordEntity,
        businessDayEndMinutes: Int
    ): String {
        val raw = entity.businessDate.trim()
        if (isoDateRegex.matches(raw)) return raw
        val refMs = entity.paidAtMillis.takeIf { it > 0L }
            ?: entity.createdAtMillis.takeIf { it > 0L }
            ?: entity.updatedAtMillis
        return BusinessDayUtils.computeBusinessDate(refMs, businessDayEndMinutes)
    }
}
