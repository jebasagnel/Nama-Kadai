package com.example

import com.example.data.local.KadaiLocalDatabase
import com.example.data.local.LocalOrderMergePolicy
import com.example.data.local.OrderRecordEntity
import com.example.data.model.AppLanguage
import com.example.data.model.DiningTable
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.TableSeatAllocation
import com.example.i18n.AppStrings
import com.example.ui.RestaurantSnapshot
import com.example.util.QrCodeUtils
import com.example.util.SalesOrderTypeFilter
import com.example.util.SalesPaymentFilter
import com.example.util.SalesReportExporter
import com.example.util.SalesSummaryLabels
import com.example.util.SplitPaymentCalculator
import com.example.util.StoreBackupCodec
import com.example.util.StoreBackupPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitPaymentAndSalesTest {

    @Test
    fun `split calculator clamps UPI input between zero and total and feeds exact UPI amount to QR`() {
        val totalPaise = 10_000L // ₹100
        val (text60, bd60) = SplitPaymentCalculator.evaluateInput(totalPaise, "60")
        assertEquals("60", text60)
        assertEquals(6_000L, bd60.upiPaise)
        assertEquals(4_000L, bd60.cashPaise)
        assertTrue(bd60.isTrueSplit)
        assertEquals(PaymentMethod.SPLIT, bd60.effectiveMethod)
        assertEquals("60.00", QrCodeUtils.formatUpiAmount(bd60.upiPaise))

        // Typing above total clamps strictly to total
        val (clampedText, bdOver) = SplitPaymentCalculator.evaluateInput(totalPaise, "150")
        assertEquals("100", clampedText)
        assertEquals(10_000L, bdOver.upiPaise)
        assertEquals(0L, bdOver.cashPaise)
        assertEquals(PaymentMethod.UPI, bdOver.effectiveMethod)
        assertEquals("100.00", QrCodeUtils.formatUpiAmount(bdOver.upiPaise))

        // Clearing input defaults to full Cash
        val (emptyText, bdZero) = SplitPaymentCalculator.evaluateInput(totalPaise, "")
        assertEquals("", emptyText)
        assertEquals(0L, bdZero.upiPaise)
        assertEquals(10_000L, bdZero.cashPaise)
        assertEquals(PaymentMethod.CASH, bdZero.effectiveMethod)

        // Bill discount lowering total re-clamps existing UPI input
        val (discountedText, bdDiscounted) = SplitPaymentCalculator.clampForTotalChange(
            totalPaise = 5_000L,
            currentUpiInput = "80"
        )
        assertEquals("50", discountedText)
        assertEquals(5_000L, bdDiscounted.upiPaise)
        assertEquals(0L, bdDiscounted.cashPaise)
    }

    @Test
    fun `split resolver normalizes edge splits cleanly and preserves decimal splits`() {
        val (_, bdDecimal) = SplitPaymentCalculator.evaluateInput(12_550L, "75.25")
        assertEquals(7_525L, bdDecimal.upiPaise)
        assertEquals(5_025L, bdDecimal.cashPaise)

        val (method, cashRupees, upiRupees) = SplitPaymentCalculator.resolveForMethod(
            method = PaymentMethod.SPLIT,
            totalPaise = 12_550L,
            splitBreakdown = bdDecimal
        )
        assertEquals(PaymentMethod.SPLIT, method)
        assertEquals(50.25, cashRupees, 0.001)
        assertEquals(75.25, upiRupees, 0.001)
        assertEquals("Split: ₹75.25 UPI + ₹50.25 Cash", SplitPaymentCalculator.formatSplitSummary(7_525L, 5_025L))
    }

    @Test
    fun `sales analytics and whatsapp day end summary aggregate cash and upi portions of split orders`() {
        val date = "2026-12-14"
        val cashOrder = RestaurantOrder(
            id = "ord_cash",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.COMPLETED.name,
            businessDate = date,
            totalPaise = 5_000L, // ₹50
            paymentMethod = PaymentMethod.CASH.wireValue,
            cashAmount = 50.0,
            upiAmount = 0.0,
            lines = listOf(OrderLine("i1", "Dosa", "c1", "Tiffin", 5_000L, 1L))
        )
        val legacyUpiOrder = RestaurantOrder(
            id = "ord_upi_legacy",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.COMPLETED.name,
            peopleCount = 2L,
            businessDate = date,
            totalPaise = 10_000L, // ₹100 (cashAmount/upiAmount = 0.0 from legacy doc)
            paymentMethod = PaymentMethod.UPI.wireValue,
            lines = listOf(OrderLine("i2", "Meals", "c2", "Lunch", 10_000L, 1L))
        )
        val splitOrder = RestaurantOrder(
            id = "ord_split",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.COMPLETED.name,
            peopleCount = 3L,
            businessDate = date,
            totalPaise = 25_000L, // ₹250 = ₹180 UPI + ₹70 Cash
            paymentMethod = PaymentMethod.SPLIT.wireValue,
            cashAmount = 70.0,
            upiAmount = 180.0,
            lines = listOf(OrderLine("i3", "Biryani", "c2", "Lunch", 25_000L, 1L))
        )

        val orders = listOf(cashOrder, legacyUpiOrder, splitOrder)
        val analytics = SalesReportExporter.computeAnalyticsForRange(orders, date, date)

        assertEquals(40_000L, analytics.totalSalesPaise)
        assertEquals(3, analytics.ordersCompleted)
        // Cash = ₹50 + ₹70 = ₹120 across 2 orders
        assertEquals(12_000L, analytics.cashSalesPaise)
        assertEquals(2, analytics.cashOrdersCount)
        // UPI = ₹100 + ₹180 = ₹280 across 2 orders
        assertEquals(28_000L, analytics.upiSalesPaise)
        assertEquals(2, analytics.upiOrdersCount)

        // Filter criteria includes Split order in both Cash and UPI filters
        assertEquals(2, SalesReportExporter.filterOrdersByCriteria(orders, SalesOrderTypeFilter.ALL, SalesPaymentFilter.CASH).size)
        assertEquals(2, SalesReportExporter.filterOrdersByCriteria(orders, SalesOrderTypeFilter.ALL, SalesPaymentFilter.UPI).size)

        // WhatsApp closing summary uses aggregated cash and UPI totals
        val whatsapp = SalesReportExporter.buildClosingSummaryText(
            restaurantName = "Kadai",
            startDate = date,
            endDate = date,
            analytics = analytics,
            matchingOrders = orders,
            orderTypeFilter = SalesOrderTypeFilter.ALL,
            paymentFilter = SalesPaymentFilter.ALL,
            labels = SalesSummaryLabels(
                title = "Closing",
                totalSales = "Total Sales",
                orders = "Orders",
                avgBill = "Avg",
                discount = "Discount",
                paymentSplit = "Payment Split",
                orderTypeSplit = "Order Types",
                cash = "Cash",
                upi = "UPI",
                dineIn = "Dine-In",
                takeaway = "Takeaway",
                topItems = "Top",
                filters = "Filters",
                noOrders = "None"
            )
        )
        assertTrue(whatsapp.contains("Cash: ₹120 (2)"))
        assertTrue(whatsapp.contains("UPI: ₹280 (2)"))
        assertTrue(splitOrder.isSplitPayment())
        assertEquals("Split: ₹180 UPI + ₹70 Cash", splitOrder.splitBreakdownText())
    }

    @Test
    fun `store backup round trip preserves split amounts and Room uses non-destructive v3 migration`() {
        assertFalse(KadaiLocalDatabase.DESTRUCTIVE_MIGRATION_ENABLED)
        assertEquals(4, KadaiLocalDatabase.MIGRATIONS.size)
        assertEquals(1, KadaiLocalDatabase.MIGRATIONS[0].startVersion)
        assertEquals(2, KadaiLocalDatabase.MIGRATIONS[0].endVersion)
        assertEquals(2, KadaiLocalDatabase.MIGRATIONS[1].startVersion)
        assertEquals(3, KadaiLocalDatabase.MIGRATIONS[1].endVersion)
        assertEquals(3, KadaiLocalDatabase.MIGRATIONS[2].startVersion)
        assertEquals(4, KadaiLocalDatabase.MIGRATIONS[2].endVersion)
        assertEquals(4, KadaiLocalDatabase.MIGRATIONS[3].startVersion)
        assertEquals(5, KadaiLocalDatabase.MIGRATIONS[3].endVersion)

        val splitOrder = RestaurantOrder(
            id = "ord_split_1",
            requestId = "req_split_1",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.COMPLETED.name,
            takeawayCode = "T-001",
            takeawayNumber = 1L,
            businessDate = "2026-12-14",
            lines = listOf(OrderLine("i1", "Tea", "c1", "Drinks", 2_000L, 5L)),
            totalPaise = 10_000L,
            paymentMethod = PaymentMethod.SPLIT.wireValue,
            cashAmount = 35.50,
            upiAmount = 64.50,
            amountReceivedPaise = 10_000L,
            collected = true
        )
        val encoded = StoreBackupCodec.encode(
            profile = null,
            categories = emptyList(),
            menuItems = emptyList(),
            tables = emptyList(),
            combos = emptyList(),
            dietaryByItemId = emptyMap(),
            orders = listOf(splitOrder),
            preferences = StoreBackupPreferences(),
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            exportedBusinessDate = "2026-12-14"
        )
        val decoded = StoreBackupCodec.decode(encoded, "2026-12-14").getOrThrow()
        assertEquals(1, decoded.orders.size)
        val restored = decoded.orders.first()
        assertEquals(PaymentMethod.SPLIT, restored.paymentEnum)
        assertEquals(35.50, restored.cashAmount, 0.001)
        assertEquals(64.50, restored.upiAmount, 0.001)
        assertEquals(3_550L, restored.effectiveCashPaise())
        assertEquals(6_450L, restored.effectiveUpiPaise())
        assertEquals("Split: ₹64.50 UPI + ₹35.50 Cash", restored.splitBreakdownText())

        // Also check CSV export prints Split breakdown
        val csv = SalesReportExporter.buildSalesCsv(listOf(restored), null)
        assertTrue(csv.contains("Split: ₹64.50 UPI + ₹35.50 Cash"))
    }

    @Test
    fun `split payment strings localized cleanly across English, Tanglish, and Hinglish`() {
        AppLanguage.entries.forEach { lang ->
            val s = AppStrings.get(lang)
            assertTrue(s.splitLabel.isNotBlank())
            assertTrue(s.splitUpiAmountLabel.isNotBlank())
            assertTrue(s.splitCashBadgeFormat.format("₹40").contains("₹40"))
            assertTrue(s.splitEnterUpiHint.isNotBlank())
            assertTrue(s.paidViaSplit.isNotBlank())
        }
    }

    @Test
    fun `local order settlement merges split payment releases table seats and updates sales immediately`() {
        val date = "2026-12-14"
        val line = OrderLine("i1", "Meals", "c1", "Lunch", 18_250L, 2L) // ₹365
        val remoteOrdered = RestaurantOrder(
            id = "ord_dine_1",
            requestId = "ord_dine_1",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = "t1",
            tableName = "Table 1",
            peopleCount = 3L,
            seatAllocations = listOf(TableSeatAllocation("t1", "Table 1", 3L)),
            businessDate = date,
            lines = listOf(line),
            totalPaise = 36_500L
        )
        val settledSplit = remoteOrdered.copy(
            status = OrderStatus.COMPLETED.name,
            paymentMethod = PaymentMethod.SPLIT.wireValue,
            cashAmount = 165.0,
            upiAmount = 200.0,
            amountReceivedPaise = 36_500L,
            collected = true
        )
        val quickCash = RestaurantOrder(
            id = "ord_quick_cash",
            requestId = "ord_quick_cash",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.COMPLETED.name,
            takeawayCode = "T-001",
            takeawayNumber = 1L,
            businessDate = date,
            lines = listOf(OrderLine("i2", "Tea", "c2", "Beverages", 2_000L, 2L)), // ₹40
            totalPaise = 4_000L,
            paymentMethod = PaymentMethod.CASH.wireValue,
            cashAmount = 40.0,
            upiAmount = 0.0,
            amountReceivedPaise = 4_000L,
            collected = true
        )

        // Verify Room entity round-trip preserves full lines, table allocations, and split totals
        val roundTrippedSplit = OrderRecordEntity.fromDomain("uid_1", settledSplit, syncPending = true)
            .toRestaurantOrder()
        assertEquals(OrderStatus.COMPLETED, roundTrippedSplit.statusEnum)
        assertEquals(PaymentMethod.SPLIT, roundTrippedSplit.paymentEnum)
        assertEquals(165.0, roundTrippedSplit.cashAmount, 0.001)
        assertEquals(200.0, roundTrippedSplit.upiAmount, 0.001)
        assertEquals(1, roundTrippedSplit.lines.size)
        assertEquals(1, roundTrippedSplit.seatAllocations.size)

        // Before Firestore sync finishes (still ORDERED remotely), merge immediately clears table & updates sales
        val staleRemoteSnapshot = RestaurantSnapshot(
            profile = null,
            categories = emptyList(),
            items = emptyList(),
            tables = listOf(DiningTable(id = "t1", name = "Table 1", totalSeats = 4L, occupiedSeats = 3L)),
            orders = listOf(remoteOrdered)
        )
        val localOverlay = mapOf(
            settledSplit.id to roundTrippedSplit,
            quickCash.id to OrderRecordEntity.fromDomain("uid_1", quickCash, syncPending = true).toRestaurantOrder()
        )
        val merged = LocalOrderMergePolicy.merge(staleRemoteSnapshot, localOverlay)

        assertEquals(0, merged.activeOrders.size)
        assertEquals(2, merged.completedOrders.size)
        assertEquals(0L, merged.tables.first().occupiedSeats)
        assertEquals(4, merged.freeSeatsForTable(merged.tables.first()))

        val analytics = SalesReportExporter.computeAnalyticsForRange(merged.orders, date, date)
        assertEquals(40_500L, analytics.totalSalesPaise)
        assertEquals(20_500L, analytics.cashSalesPaise) // ₹165 + ₹40
        assertEquals(20_000L, analytics.upiSalesPaise)  // ₹200

        // Once Firestore catches up (remote is already COMPLETED and table seats = 0), no duplicate or underflow occurs
        val caughtUpRemote = RestaurantSnapshot(
            profile = null,
            categories = emptyList(),
            items = emptyList(),
            tables = listOf(DiningTable(id = "t1", name = "Table 1", totalSeats = 4L, occupiedSeats = 0L)),
            orders = listOf(settledSplit, quickCash)
        )
        val mergedAfterSync = LocalOrderMergePolicy.merge(caughtUpRemote, localOverlay)
        assertEquals(2, mergedAfterSync.completedOrders.size)
        assertEquals(0L, mergedAfterSync.tables.first().occupiedSeats)
    }
}
