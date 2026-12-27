package com.example.widget

import com.example.data.local.KitchenTicketEntity
import com.example.data.local.OrderRecordEntity
import com.example.data.model.AppLanguage
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.i18n.AppStrings
import com.example.i18n.UiStrings
import com.example.kds.DeviceRole
import com.example.kds.KdsStateMachine
import com.example.kds.TicketStatus
import com.example.util.BusinessDayUtils

object KadaiWidgetRoutes {
    const val EXTRA_WIDGET_ROUTE = "kadai_widget_route"
    const val ROUTE_NEW_ORDER = "new_order"
    const val ROUTE_TABLES = "tables"
    const val ROUTE_SALES = "sales"
    const val ROUTE_ORDERS = "orders"
    const val ROUTE_KITCHEN = "kitchen"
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
    val kdsEnabled: Boolean = false,
    val isKitchenLocked: Boolean = false,
    val businessDate: String = "",
    val totalSalesPaise: Long = 0L,
    val cashSalesPaise: Long = 0L,
    val upiSalesPaise: Long = 0L,
    val completedOrdersCount: Int = 0,
    val openBillsCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val activeBills: List<ActiveBillRow> = emptyList(),
    val kitchenNewCount: Int = 0,
    val kitchenPreparingCount: Int = 0,
    val kitchenReadyCount: Int = 0,
    val oldestPendingLabel: String = "",
    val oldestPendingWaitMinutes: Int = 0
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

    val kitchenQueueTitle: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Kitchen Queue"
            AppLanguage.TANGLISH -> "கிச்சன் கியூ"
            AppLanguage.HINGLISH -> "किचन क्यू"
        }

    val kitchenModeLockedTitle: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Kitchen Mode"
            AppLanguage.TANGLISH -> "கிச்சன் மோடு"
            AppLanguage.HINGLISH -> "किचन मोड"
        }

    val kitchenModeLockedSub: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Sales hidden on kitchen phone"
            AppLanguage.TANGLISH -> "சேல்ஸ் விவரம் மறைக்கப்பட்டது"
            AppLanguage.HINGLISH -> "किचन फोन पर सेल छिपी है"
        }

    val openKitchenLabel: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Open Kitchen"
            AppLanguage.TANGLISH -> "கிச்சன் திற"
            AppLanguage.HINGLISH -> "किचन खोलें"
        }

    val kitchenNewShort: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "NEW"
            AppLanguage.TANGLISH -> "புதிய"
            AppLanguage.HINGLISH -> "नया"
        }

    val kitchenPrepShort: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "PREP"
            AppLanguage.TANGLISH -> "சமையல்"
            AppLanguage.HINGLISH -> "तैयारी"
        }

    val kitchenReadyShort: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "READY"
            AppLanguage.TANGLISH -> "தயார்"
            AppLanguage.HINGLISH -> "रेडी"
        }

    val kitchenNoPendingLabel: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Kitchen all clear"
            AppLanguage.TANGLISH -> "கிச்சன் ஆர்டர் இல்லை"
            AppLanguage.HINGLISH -> "किचन में कोई ऑर्डर नहीं"
        }

    val kitchenDisabledRetailHint: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Tables mode needed for Kitchen"
            AppLanguage.TANGLISH -> "கிச்சனுக்கு டேபிள் மோடு தேவை"
            AppLanguage.HINGLISH -> "किचन के लिए टेबल मोड ऑन करें"
        }

    val kitchenDisabledKdsHint: String
        get() = when (language) {
            AppLanguage.ENGLISH -> "Turn on Kitchen Display in Settings"
            AppLanguage.TANGLISH -> "செட்டிங்சில் KDS ஆன் செய்யவும்"
            AppLanguage.HINGLISH -> "सेटिंग्स में KDS चालू करें"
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

    fun kitchenNewPrepCompact(newCount: Int, prepCount: Int): String =
        "${newCount.coerceAtLeast(0)} $kitchenNewShort · ${prepCount.coerceAtLeast(0)} $kitchenPrepShort"

    fun oldestTicketSummary(label: String, waitMinutes: Int): String {
        val clean = label.trim()
        if (clean.isEmpty()) return ""
        val safeWait = waitMinutes.coerceAtLeast(0)
        return when (language) {
            AppLanguage.ENGLISH -> if (safeWait > 0) "Next: $clean · ${safeWait}m" else "Next: $clean"
            AppLanguage.TANGLISH -> if (safeWait > 0) "அடுத்து: $clean · ${safeWait}நி" else "அடுத்து: $clean"
            AppLanguage.HINGLISH -> if (safeWait > 0) "अगला: $clean · ${safeWait}m" else "अगला: $clean"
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
        entities: List<OrderRecordEntity>,
        kdsEnabled: Boolean = false,
        deviceRole: DeviceRole = DeviceRole.COUNTER,
        kitchenTickets: List<KitchenTicketEntity> = emptyList()
    ): KadaiWidgetSnapshot {
        val cleanUid = uid.trim()
        val bizDate = BusinessDayUtils.computeBusinessDate(nowMillis, businessDayEndMinutes)
        if (cleanUid.isEmpty()) {
            return KadaiWidgetSnapshot(
                isSignedIn = false,
                shopName = "",
                language = language,
                tableManagementEnabled = tableManagementEnabled,
                kdsEnabled = false,
                isKitchenLocked = false,
                businessDate = bizDate
            )
        }

        val isKitchenLocked = kdsEnabled && deviceRole == DeviceRole.KITCHEN
        val strings = WidgetLocalizedStrings(language)

        // Compute kitchen queue stats whenever KDM is enabled and either Table Management is active
        // or the device is explicitly locked into Kitchen Mode (fail-closed protection).
        var kitchenNewCount = 0
        var kitchenPreparingCount = 0
        var kitchenReadyCount = 0
        var oldestPendingLabel = ""
        var oldestPendingWaitMinutes = 0

        if (kdsEnabled && (tableManagementEnabled || isKitchenLocked)) {
            val activeTickets = KdsStateMachine.filterActiveShiftTickets(
                tickets = kitchenTickets
                    .asSequence()
                    .filter { it.shopId == cleanUid }
                    .map { it.toDomain() }
                    .toList(),
                todayBusinessDate = bizDate
            )
            for (ticket in activeTickets) {
                when (ticket.status) {
                    TicketStatus.NEW -> kitchenNewCount++
                    TicketStatus.PREPARING -> kitchenPreparingCount++
                    TicketStatus.READY -> kitchenReadyCount++
                    TicketStatus.SERVED, TicketStatus.CANCELLED -> Unit
                }
            }
            val oldestTicket = activeTickets.firstOrNull {
                it.status == TicketStatus.NEW || it.status == TicketStatus.PREPARING
            } ?: activeTickets.firstOrNull { it.status == TicketStatus.READY }
            if (oldestTicket != null) {
                val tbl = oldestTicket.tableName.trim()
                val num = oldestTicket.orderNumberLabel.trim()
                oldestPendingLabel = when {
                    tbl.isNotEmpty() && num.isNotEmpty() && !tbl.equals(num, ignoreCase = true) -> "$tbl · $num"
                    tbl.isNotEmpty() -> tbl
                    else -> num
                }
                val refTs = oldestTicket.createdAtMillis.takeIf { it > 0L } ?: oldestTicket.updatedAtMillis
                oldestPendingWaitMinutes = if (refTs in 1L..nowMillis) {
                    ((nowMillis - refTs) / 60_000L).toInt().coerceAtLeast(0)
                } else {
                    0
                }
            }
        }

        // Fail-closed financial redaction on Kitchen-locked devices: never map or expose revenue/bills.
        if (isKitchenLocked) {
            return KadaiWidgetSnapshot(
                isSignedIn = true,
                shopName = shopName.trim(),
                language = language,
                tableManagementEnabled = tableManagementEnabled,
                kdsEnabled = true,
                isKitchenLocked = true,
                businessDate = bizDate,
                totalSalesPaise = 0L,
                cashSalesPaise = 0L,
                upiSalesPaise = 0L,
                completedOrdersCount = 0,
                openBillsCount = 0,
                pendingSyncCount = 0,
                activeBills = emptyList(),
                kitchenNewCount = kitchenNewCount,
                kitchenPreparingCount = kitchenPreparingCount,
                kitchenReadyCount = kitchenReadyCount,
                oldestPendingLabel = oldestPendingLabel,
                oldestPendingWaitMinutes = oldestPendingWaitMinutes
            )
        }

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
            kdsEnabled = kdsEnabled,
            isKitchenLocked = false,
            businessDate = bizDate,
            totalSalesPaise = totalSalesPaise,
            cashSalesPaise = cashSalesPaise,
            upiSalesPaise = upiSalesPaise,
            completedOrdersCount = completedOrdersCount,
            openBillsCount = sortedActive.size,
            pendingSyncCount = pendingSyncCount,
            activeBills = activeRows,
            kitchenNewCount = kitchenNewCount,
            kitchenPreparingCount = kitchenPreparingCount,
            kitchenReadyCount = kitchenReadyCount,
            oldestPendingLabel = oldestPendingLabel,
            oldestPendingWaitMinutes = oldestPendingWaitMinutes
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
