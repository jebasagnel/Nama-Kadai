package com.example

import com.example.data.local.KadaiLocalDatabase
import com.example.data.local.KitchenTicketEntity
import com.example.data.local.OrderRecordEntity
import com.example.data.model.AppLanguage
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.kds.DeviceRole
import com.example.kds.TicketStatus
import com.example.util.BusinessDayUtils
import com.example.widget.KadaiWidgetDataReader
import com.example.widget.KadaiWidgetRoutes
import com.example.widget.KadaiWidgetSnapshotMapper
import com.example.widget.SalesPulseWidget
import com.example.widget.WidgetIntents
import com.example.widget.WidgetLocalizedStrings
import java.io.File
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
    fun `signed-in empty orders state returns zeroed KPIs and no open bills`() {
        val snap = KadaiWidgetSnapshotMapper.buildSnapshot(
            uid = "uid_1",
            shopName = "Anand Bhavan",
            language = AppLanguage.TANGLISH,
            tableManagementEnabled = false,
            businessDayEndMinutes = 0,
            nowMillis = fixedNowMillis,
            entities = emptyList()
        )
        assertTrue(snap.isSignedIn)
        assertEquals("Anand Bhavan", snap.shopName)
        assertFalse(snap.tableManagementEnabled)
        assertEquals(0L, snap.totalSalesPaise)
        assertEquals(0L, snap.cashSalesPaise)
        assertEquals(0L, snap.upiSalesPaise)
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
    fun `active floor caps displayed rows at 3 while preserving total open count and syncPending`() {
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
                syncPending = idx == 1,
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
        assertEquals(1, snap.pendingSyncCount)
        assertEquals(KadaiWidgetSnapshotMapper.MAX_ACTIVE_FLOOR_ROWS, snap.activeBills.size)
        // Sorted most recent first -> open_5, open_4, open_3
        assertEquals("open_5", snap.activeBills[0].orderId)
        assertEquals("open_4", snap.activeBills[1].orderId)
        assertEquals("open_3", snap.activeBills[2].orderId)
        assertEquals("₹500", snap.activeBills[0].amountText)
        assertEquals("Table 4", snap.activeBills[1].title)
    }

    @Test
    fun `localized widget labels adapt to English, Tanglish, and Hinglish within compact width bounds`() {
        val en = WidgetLocalizedStrings(AppLanguage.ENGLISH)
        assertEquals("Tables", en.secondaryQuickLabel(tableManagementEnabled = true))
        assertEquals("Takeaway", en.secondaryQuickLabel(tableManagementEnabled = false))
        assertEquals("1 order", en.completedOrdersText(1))
        assertEquals("4 orders", en.completedOrdersText(4))
        assertEquals("₹ •••••", en.maskedSalesAmount)

        val ta = WidgetLocalizedStrings(AppLanguage.TANGLISH)
        assertEquals("டேபிள்", ta.secondaryQuickLabel(tableManagementEnabled = true))
        assertEquals("டேக்அவே", ta.secondaryQuickLabel(tableManagementEnabled = false))
        assertEquals("2 பாக்கி", ta.pendingSyncText(2))
        assertEquals("2 திறப்பு", ta.openBillsCountText(2))

        val hi = WidgetLocalizedStrings(AppLanguage.HINGLISH)
        assertEquals("टेबल", hi.secondaryQuickLabel(tableManagementEnabled = true))
        assertEquals("टेकअवे", hi.secondaryQuickLabel(tableManagementEnabled = false))
        assertEquals("1 खुला", hi.openBillsCountText(1))
        assertEquals("3 खुले", hi.openBillsCountText(3))

        // Enforce concise pill/CTA bounds across all languages so 2x1 / 2x2 / 4x2 widgets never clip
        AppLanguage.entries.forEach { lang ->
            val s = WidgetLocalizedStrings(lang)
            assertTrue("${lang.name} newOrderLabel too long", s.newOrderLabel.length <= 16)
            assertTrue("${lang.name} tablesLabel too long", s.tablesLabel.length <= 12)
            assertTrue("${lang.name} takeawayLabel too long", s.takeawayLabel.length <= 12)
            assertTrue("${lang.name} activeFloorTitle too long", s.activeFloorTitle.length <= 18)
            assertTrue("${lang.name} openBillsCountText too long", s.openBillsCountText(9).length <= 14)
            assertTrue("${lang.name} pendingSyncText too long", s.pendingSyncText(9).length <= 14)
            assertTrue("${lang.name} completedOrdersText too long", s.completedOrdersText(99).length <= 14)
            assertTrue("${lang.name} maskedSalesAmount missing mask", s.maskedSalesAmount.contains("•"))
            assertTrue("${lang.name} maskedSplitSummary missing mask", s.maskedSplitSummary.contains("•••"))
            assertTrue(s.privacyToggleDesc(true).isNotBlank())
            assertTrue(s.privacyToggleDesc(false).isNotBlank())
            assertTrue(s.kitchenQueueTitle.isNotBlank())
            assertTrue(s.kitchenModeLockedTitle.isNotBlank())
            assertTrue(s.openKitchenLabel.isNotBlank())
            assertTrue(s.kitchenNewPrepCompact(2, 1).isNotBlank())
        }
    }

    @Test
    fun `kitchen mode lock fail-closed zeroes all financial metrics and surfaces active shift kitchen queue`() {
        val bizDate = BusinessDayUtils.computeBusinessDate(fixedNowMillis, 0)
        val orderEntities = listOf(
            entityOrder(
                id = "ord_paid",
                status = OrderStatus.COMPLETED,
                paymentMethod = PaymentMethod.CASH,
                totalPaise = 45_000L,
                cashAmount = 450.0,
                businessDate = bizDate
            ),
            entityOrder(
                id = "ord_open",
                status = OrderStatus.ORDERED,
                type = OrderType.DINE_IN,
                tableName = "Table 3",
                totalPaise = 22_000L,
                businessDate = bizDate,
                syncPending = true
            )
        )
        val kitchenTickets = listOf(
            KitchenTicketEntity(
                ticketId = "kt_2",
                shopId = "uid_1",
                orderId = "ord_2",
                orderNumberLabel = "#102",
                tableName = "Table 4",
                businessDate = bizDate,
                status = TicketStatus.PREPARING.name,
                receiptSeq = 2L,
                createdAtMillis = fixedNowMillis - (3 * 60_000L)
            ),
            KitchenTicketEntity(
                ticketId = "kt_1",
                shopId = "uid_1",
                orderId = "ord_1",
                orderNumberLabel = "#101",
                tableName = "Table 1",
                businessDate = bizDate,
                status = TicketStatus.NEW.name,
                receiptSeq = 1L,
                createdAtMillis = fixedNowMillis - (7 * 60_000L)
            ),
            KitchenTicketEntity(
                ticketId = "kt_3",
                shopId = "uid_1",
                orderId = "ord_3",
                orderNumberLabel = "#103",
                tableName = "Takeaway",
                businessDate = bizDate,
                status = TicketStatus.READY.name,
                receiptSeq = 3L,
                createdAtMillis = fixedNowMillis - (1 * 60_000L)
            ),
            KitchenTicketEntity(
                ticketId = "kt_served",
                shopId = "uid_1",
                orderId = "ord_old",
                orderNumberLabel = "#99",
                tableName = "Table 2",
                businessDate = bizDate,
                status = TicketStatus.SERVED.name,
                receiptSeq = 0L,
                createdAtMillis = fixedNowMillis - (20 * 60_000L)
            ),
            KitchenTicketEntity(
                ticketId = "kt_wrong_shop",
                shopId = "uid_other",
                orderId = "ord_other",
                orderNumberLabel = "#500",
                tableName = "Table 9",
                businessDate = bizDate,
                status = TicketStatus.NEW.name,
                receiptSeq = 1L,
                createdAtMillis = fixedNowMillis - (30 * 60_000L)
            )
        )

        val lockedSnapshot = KadaiWidgetSnapshotMapper.buildSnapshot(
            uid = "uid_1",
            shopName = "Amma Mess",
            language = AppLanguage.ENGLISH,
            tableManagementEnabled = true,
            businessDayEndMinutes = 0,
            nowMillis = fixedNowMillis,
            entities = orderEntities,
            kdsEnabled = true,
            deviceRole = DeviceRole.KITCHEN,
            kitchenTickets = kitchenTickets
        )

        assertTrue(lockedSnapshot.isSignedIn)
        assertTrue(lockedSnapshot.kdsEnabled)
        assertTrue(lockedSnapshot.isKitchenLocked)
        assertEquals(0L, lockedSnapshot.totalSalesPaise)
        assertEquals(0L, lockedSnapshot.cashSalesPaise)
        assertEquals(0L, lockedSnapshot.upiSalesPaise)
        assertEquals(0, lockedSnapshot.completedOrdersCount)
        assertEquals(0, lockedSnapshot.openBillsCount)
        assertEquals(0, lockedSnapshot.pendingSyncCount)
        assertTrue(lockedSnapshot.activeBills.isEmpty())
        assertEquals(1, lockedSnapshot.kitchenNewCount)
        assertEquals(1, lockedSnapshot.kitchenPreparingCount)
        assertEquals(1, lockedSnapshot.kitchenReadyCount)
        assertEquals("Table 1 · #101", lockedSnapshot.oldestPendingLabel)
        assertEquals(7, lockedSnapshot.oldestPendingWaitMinutes)

        // Retail / Quick-Pay Counter device keeps kitchen stats isolated at 0 even if kdsEnabled flag is true
        val retailCounterSnapshot = KadaiWidgetSnapshotMapper.buildSnapshot(
            uid = "uid_1",
            shopName = "Amma Mess",
            language = AppLanguage.ENGLISH,
            tableManagementEnabled = false,
            businessDayEndMinutes = 0,
            nowMillis = fixedNowMillis,
            entities = orderEntities,
            kdsEnabled = true,
            deviceRole = DeviceRole.COUNTER,
            kitchenTickets = kitchenTickets
        )

        assertFalse(retailCounterSnapshot.isKitchenLocked)
        assertEquals(45_000L, retailCounterSnapshot.totalSalesPaise)
        assertEquals(1, retailCounterSnapshot.openBillsCount)
        assertEquals(0, retailCounterSnapshot.kitchenNewCount)
        assertEquals(0, retailCounterSnapshot.kitchenPreparingCount)
        assertEquals(0, retailCounterSnapshot.kitchenReadyCount)
        assertEquals("", retailCounterSnapshot.oldestPendingLabel)
    }

    @Test
    fun `widget route contracts, distinct intent actions, manifest receivers, and DB bounds remain valid`() {
        assertEquals("kadai_widget_route", KadaiWidgetRoutes.EXTRA_WIDGET_ROUTE)
        assertEquals("new_order", KadaiWidgetRoutes.ROUTE_NEW_ORDER)
        assertEquals("tables", KadaiWidgetRoutes.ROUTE_TABLES)
        assertEquals("sales", KadaiWidgetRoutes.ROUTE_SALES)
        assertEquals("orders", KadaiWidgetRoutes.ROUTE_ORDERS)
        assertEquals("kitchen", KadaiWidgetRoutes.ROUTE_KITCHEN)
        assertEquals("sales_pulse_privacy_masked", SalesPulseWidget.PRIVACY_MASKED_KEY.name)

        // All Glance routes map to distinct intent action strings so PendingIntents never collide
        val actions = WidgetIntents.supportedRoutes.map { WidgetIntents.actionForRoute(it) }
        assertEquals(5, actions.toSet().size)
        assertTrue(actions.all { it.startsWith("com.example.widget.ACTION_OPEN_") })

        // Verify AndroidManifest registers all 4 receivers and xml metadata attaches previewLayout
        val manifest = listOf(File("src/main/AndroidManifest.xml"), File("app/src/main/AndroidManifest.xml"))
            .first { it.exists() }
            .readText()
        assertTrue(manifest.contains(".widget.QuickBillWidgetReceiver"))
        assertTrue(manifest.contains(".widget.SalesPulseWidgetReceiver"))
        assertTrue(manifest.contains(".widget.ActiveFloorWidgetReceiver"))
        assertTrue(manifest.contains(".widget.KitchenQueueWidgetReceiver"))

        listOf(
            "quick_bill_widget_info.xml" to "preview_quick_bill_widget",
            "sales_pulse_widget_info.xml" to "preview_sales_pulse_widget",
            "active_floor_widget_info.xml" to "preview_active_floor_widget",
            "kitchen_queue_widget_info.xml" to "preview_kitchen_queue_widget"
        ).forEach { (xmlName, previewName) ->
            val xml = listOf(File("src/main/res/xml/$xmlName"), File("app/src/main/res/xml/$xmlName"))
                .first { it.exists() }
                .readText()
            assertTrue("$xmlName missing previewLayout", xml.contains("android:previewLayout=\"@layout/$previewName\""))

            val previewXml = listOf(File("src/main/res/layout/$previewName.xml"), File("app/src/main/res/layout/$previewName.xml"))
                .first { it.exists() }
                .readText()
            assertFalse(
                "$previewName.xml must not contain non-RemoteView <View> tag",
                previewXml.contains("<View")
            )
            assertFalse(
                "$previewName.xml must not contain non-RemoteView <Space> tag",
                previewXml.contains("<Space")
            )
            assertFalse(
                "$previewName.xml must not display a static pending sync badge",
                previewXml.contains("widget_preview_pending_sync") || previewXml.contains("pending")
            )
        }

        val activeFloorSource = listOf(
            File("src/main/java/com/example/widget/ActiveFloorWidget.kt"),
            File("app/src/main/java/com/example/widget/ActiveFloorWidget.kt")
        ).first { it.exists() }.readText()
        assertTrue(
            "ActiveFloorWidget must gate pending sync badge behind pendingSyncCount > 0",
            activeFloorSource.contains("snapshot.pendingSyncCount > 0")
        )
        assertTrue(
            "Quick Bill compact label must stay concise across languages",
            AppLanguage.entries.all { WidgetLocalizedStrings(it).compactNewOrderLabel.length <= 6 }
        )

        val stringsXml = listOf(File("src/main/res/values/strings.xml"), File("app/src/main/res/values/strings.xml"))
            .first { it.exists() }
            .readText()
        assertFalse(
            "strings.xml must not keep unused widget_preview_pending_sync static artifact",
            stringsXml.contains("widget_preview_pending_sync")
        )
        assertTrue(
            "Quick Bill preview label must stay concise to avoid ellipsis",
            stringsXml.contains("<string name=\"widget_preview_new_order\">Bill</string>")
        )

        // Verify Room query bound and database/version invariants
        assertTrue(KadaiWidgetDataReader.MAX_WIDGET_QUERY_LIMIT in 100..1000)
        assertFalse(KadaiLocalDatabase.DESTRUCTIVE_MIGRATION_ENABLED)
        assertEquals(4, KadaiLocalDatabase.MIGRATIONS.size)
        assertEquals("com.aistudio.kadaiorder.rkmpxq", BuildConfig.APPLICATION_ID)
        assertEquals(16, BuildConfig.VERSION_CODE)
        assertEquals("1.4.3", BuildConfig.VERSION_NAME)
    }
}
