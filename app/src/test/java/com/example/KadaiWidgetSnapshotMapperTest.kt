package com.example

import com.example.data.local.KadaiLocalDatabase
import com.example.data.local.OrderRecordEntity
import com.example.data.model.AppLanguage
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.util.BusinessDayUtils
import com.example.widget.KadaiWidgetRoutes
import com.example.widget.KadaiWidgetSnapshotMapper
import com.example.widget.SalesPulseWidget
import com.example.widget.WidgetLocalizedStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KadaiWidgetSnapshotMapperTest {

    private val fixedNowMillis = 1_765_800_000_000L // 2025-12-15 ~12:00 UTC

    private fun entityOrder(
        uid: String = "uid_1",
        id: String,
        status: OrderStatus,
        type: OrderType = OrderType.TAKEAWAY,
        paymentMethod: PaymentMethod = PaymentMethod.NONE,
        totalPaise: Long = 10_000L,
        cashAmount: Double = 0.0,
        upiAmount: Double = 0.0,
        businessDate: String,
        createdAtMillis: Long = fixedNowMillis,
        syncPending: Boolean = false,
        tableName: String = "",
        takeawayCode: String = "",
        peopleCount: Long = 0L,
        itemQty: Long = 1L
    ): OrderRecordEntity {
        val ts = com.google.firebase.Timestamp(createdAtMillis / 1000L, 0)
        val order = RestaurantOrder(
            id = id,
            requestId = id,
            orderType = type.name,
            status = status.name,
            tableId = if (type == OrderType.DINE_IN) "tbl_$id" else "",
            tableName = tableName,
            peopleCount = peopleCount,
            takeawayCode = takeawayCode,
            businessDate = businessDate,
            lines = listOf(OrderLine("i1", "Masala Dosa", "c1", "Tiffin", totalPaise / itemQty.coerceAtLeast(1L), itemQty)),
            totalPaise = totalPaise,
            paymentMethod = paymentMethod.wireValue,
            cashAmount = cashAmount,
            upiAmount = upiAmount,
            collected = status == OrderStatus.COMPLETED,
            paidAt = if (status == OrderStatus.COMPLETED) ts else null,
            createdAt = ts,
            updatedAt = ts
        )
        return OrderRecordEntity.fromDomain(uid = uid, order = order, syncPending = syncPending).copy(
            createdAtMillis = createdAtMillis,
            paidAtMillis = if (status == OrderStatus.COMPLETED) createdAtMillis else 0L,
            updatedAtMillis = createdAtMillis
        )
    }

    @Test
    fun `blank uid produces signed-out empty widget snapshot`() {
        val today = BusinessDayUtils.computeBusinessDate(fixedNowMillis, 0)
        val snap = KadaiWidgetSnapshotMapper.buildSnapshot(
            uid = "",
            shopName = "Anand Bhavan",
            language = AppLanguage.ENGLISH,
            tableManagementEnabled = true,
            businessDayEndMinutes = 0,
            nowMillis = fixedNowMillis,
            entities = listOf(
                entityOrder(
                    uid = "uid_1",
                    id = "o1",
                    status = OrderStatus.COMPLETED,
                    paymentMethod = PaymentMethod.CASH,
                    totalPaise = 25_000L,
                    businessDate = today,
                    syncPending = true
                )
            )
        )
        assertFalse(snap.isSignedIn)
        assertEquals(0L, snap.totalSalesPaise)
        assertEquals(0, snap.completedOrdersCount)
        assertEquals(0, snap.openBillsCount)
        assertEquals(0, snap.pendingSyncCount)
        assertTrue(snap.activeBills.isEmpty())
    }

    @Test
    fun `aggregates today Cash, UPI, and Split totals while excluding yesterday and other accounts`() {
        val today = BusinessDayUtils.computeBusinessDate(fixedNowMillis, 0)
        val yesterday = BusinessDayUtils.shiftBusinessDate(today, -1)

        val rows = listOf(
            // Today Cash: ₹120
            entityOrder(
                uid = "uid_1",
                id = "c1",
                status = OrderStatus.COMPLETED,
                paymentMethod = PaymentMethod.CASH,
                totalPaise = 12_000L,
                cashAmount = 120.0,
                businessDate = today
            ),
            // Today UPI: ₹200
            entityOrder(
                uid = "uid_1",
                id = "c2",
                status = OrderStatus.COMPLETED,
                paymentMethod = PaymentMethod.UPI,
                totalPaise = 20_000L,
                upiAmount = 200.0,
                businessDate = today
            ),
            // Today Split: ₹40 Cash + ₹80 UPI = ₹120
            entityOrder(
                uid = "uid_1",
                id = "c3",
                status = OrderStatus.COMPLETED,
                paymentMethod = PaymentMethod.SPLIT,
                totalPaise = 12_000L,
                cashAmount = 40.0,
                upiAmount = 80.0,
                businessDate = today,
                syncPending = true
            ),
            // Yesterday settled order with pending sync -> excluded from today's sales, INCLUDED in pendingSyncCount
            entityOrder(
                uid = "uid_1",
                id = "y1",
                status = OrderStatus.COMPLETED,
                paymentMethod = PaymentMethod.CASH,
                totalPaise = 50_000L,
                cashAmount = 500.0,
                businessDate = yesterday,
                syncPending = true
            ),
            // Another user's order -> completely isolated/excluded
            entityOrder(
                uid = "uid_other",
                id = "other_1",
                status = OrderStatus.COMPLETED,
                paymentMethod = PaymentMethod.CASH,
                totalPaise = 99_900L,
                cashAmount = 999.0,
                businessDate = today,
                syncPending = true
            )
        )

        val snap = KadaiWidgetSnapshotMapper.buildSnapshot(
            uid = "uid_1",
            shopName = "Mylapore Tiffin",
            language = AppLanguage.ENGLISH,
            tableManagementEnabled = true,
            businessDayEndMinutes = 0,
            nowMillis = fixedNowMillis,
            entities = rows
        )

        assertTrue(snap.isSignedIn)
        assertEquals("Mylapore Tiffin", snap.shopName)
        assertEquals(44_000L, snap.totalSalesPaise)
        assertEquals(16_000L, snap.cashSalesPaise)
        assertEquals(28_000L, snap.upiSalesPaise)
        assertEquals(3, snap.completedOrdersCount)
        assertEquals(2, snap.pendingSyncCount)
        assertEquals(0, snap.openBillsCount)
    }

    @Test
    fun `active floor caps displayed rows at 3 while preserving total open count`() {
        val today = BusinessDayUtils.computeBusinessDate(fixedNowMillis, 0)
        val openOrders = (1..5).map { idx ->
            entityOrder(
                uid = "uid_1",
                id = "open_$idx",
                status = OrderStatus.ORDERED,
                type = if (idx % 2 == 0) OrderType.DINE_IN else OrderType.TAKEAWAY,
                totalPaise = idx * 10_000L,
                businessDate = today,
                createdAtMillis = fixedNowMillis + idx * 1_000L,
                tableName = if (idx % 2 == 0) "Table $idx" else "",
                takeawayCode = if (idx % 2 == 1) "T-00$idx" else "",
                peopleCount = if (idx % 2 == 0) 2L else 0L,
                itemQty = idx.toLong()
            )
        }

        val snap = KadaiWidgetSnapshotMapper.buildSnapshot(
            uid = "uid_1",
            shopName = "Kadai",
            language = AppLanguage.ENGLISH,
            tableManagementEnabled = true,
            businessDayEndMinutes = 0,
            nowMillis = fixedNowMillis,
            entities = openOrders
        )

        assertEquals(5, snap.openBillsCount)
        assertEquals(KadaiWidgetSnapshotMapper.MAX_ACTIVE_FLOOR_ROWS, snap.activeBills.size)
        // Sorted most recent first -> open_5, open_4, open_3
        assertEquals("open_5", snap.activeBills[0].orderId)
        assertEquals("open_4", snap.activeBills[1].orderId)
        assertEquals("open_3", snap.activeBills[2].orderId)
        assertEquals("₹500", snap.activeBills[0].amountText)
        assertEquals("Table 4", snap.activeBills[1].title)
    }

    @Test
    fun `localized widget labels adapt to English, Tanglish, and Hinglish and privacy masks safely`() {
        val en = WidgetLocalizedStrings(AppLanguage.ENGLISH)
        assertEquals("Tables", en.secondaryQuickLabel(tableManagementEnabled = true))
        assertEquals("Takeaway", en.secondaryQuickLabel(tableManagementEnabled = false))
        assertEquals("1 order", en.completedOrdersText(1))
        assertEquals("4 orders", en.completedOrdersText(4))
        assertEquals("₹ •••••", en.maskedSalesAmount)

        val ta = WidgetLocalizedStrings(AppLanguage.TANGLISH)
        assertEquals("டேபிள்", ta.secondaryQuickLabel(tableManagementEnabled = true))
        assertEquals("டேக்அவே", ta.secondaryQuickLabel(tableManagementEnabled = false))
        assertEquals("2 சிங்க் பாக்கி", ta.pendingSyncText(2))

        val hi = WidgetLocalizedStrings(AppLanguage.HINGLISH)
        assertEquals("टेबल", hi.secondaryQuickLabel(tableManagementEnabled = true))
        assertEquals("टेकअवे", hi.secondaryQuickLabel(tableManagementEnabled = false))
        assertEquals("1 खुला", hi.openBillsCountText(1))
        assertEquals("3 खुले", hi.openBillsCountText(3))
    }

    @Test
    fun `widget route contracts and database or version invariants remain unchanged`() {
        assertEquals("new_order", KadaiWidgetRoutes.ROUTE_NEW_ORDER)
        assertEquals("tables", KadaiWidgetRoutes.ROUTE_TABLES)
        assertEquals("sales", KadaiWidgetRoutes.ROUTE_SALES)
        assertEquals("orders", KadaiWidgetRoutes.ROUTE_ORDERS)
        assertEquals("sales_pulse_privacy_masked", SalesPulseWidget.PRIVACY_MASKED_KEY.name)

        assertFalse(KadaiLocalDatabase.DESTRUCTIVE_MIGRATION_ENABLED)
        assertEquals(2, KadaiLocalDatabase.MIGRATIONS.size)
        assertEquals("com.aistudio.kadaiorder.rkmpxq", BuildConfig.APPLICATION_ID)
        assertEquals(10, BuildConfig.VERSION_CODE)
        assertEquals("1.2.7", BuildConfig.VERSION_NAME)
    }
}
