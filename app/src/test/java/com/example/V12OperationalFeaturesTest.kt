package com.example

import com.example.data.model.ComboIncludedItem
import com.example.data.model.DailyAnalytics
import com.example.data.model.DietaryType
import com.example.data.model.DiningTable
import com.example.data.model.ItemSalesStat
import com.example.data.model.MenuCategory
import com.example.data.model.MenuCombo
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.ui.RestaurantSnapshot
import com.example.util.SalesOrderTypeFilter
import com.example.util.SalesPaymentFilter
import com.example.util.SalesReportExporter
import com.example.util.SalesSummaryLabels
import com.example.util.StoreBackupCodec
import com.example.util.StoreBackupPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V12OperationalFeaturesTest {

    // --- 1. Sequential daily Dine-In tokens ---

    @Test
    fun dineInTokenIncrementsPerBusinessDateAndIgnoresTakeaway() {
        val snapshot = RestaurantSnapshot(
            profile = null,
            categories = emptyList(),
            items = emptyList(),
            tables = emptyList(),
            orders = listOf(
                RestaurantOrder(
                    id = "t1",
                    orderType = OrderType.TAKEAWAY.name,
                    takeawayNumber = 5L,
                    takeawayCode = "T-005",
                    businessDate = "2026-12-11"
                ),
                RestaurantOrder(
                    id = "d1",
                    orderType = OrderType.DINE_IN.name,
                    takeawayNumber = 1L,
                    takeawayCode = "D-001",
                    businessDate = "2026-12-11"
                ),
                RestaurantOrder(
                    id = "d_prev",
                    orderType = OrderType.DINE_IN.name,
                    takeawayNumber = 9L,
                    takeawayCode = "D-009",
                    businessDate = "2026-12-10"
                )
            )
        )
        assertEquals(2L, snapshot.nextDineInNumber("2026-12-11"))
        assertEquals("D-002", snapshot.formatDineInPreview("2026-12-11"))
        assertEquals("D-002 · Arun", snapshot.formatDineInPreview("2026-12-11", "Arun"))
        // Resets on a fresh business date
        assertEquals(1L, snapshot.nextDineInNumber("2026-12-12"))
        // Takeaway stays isolated
        assertEquals(6L, snapshot.nextTakeawayNumber("2026-12-11"))
    }

    @Test
    fun dineInTokenCapsAt9999ForFirestoreRules() {
        val snapshot = RestaurantSnapshot(
            profile = null,
            categories = emptyList(),
            items = emptyList(),
            tables = emptyList(),
            orders = listOf(
                RestaurantOrder(
                    id = "dmax",
                    orderType = OrderType.DINE_IN.name,
                    takeawayNumber = 9999L,
                    businessDate = "2026-12-11"
                )
            )
        )
        assertEquals(9999L, snapshot.nextDineInNumber("2026-12-11"))
    }

    @Test
    fun displayOrderTitleFormatsTablelessAssignedLegacyAndTakeawayOrders() {
        val tablelessDineIn = RestaurantOrder(
            orderType = OrderType.DINE_IN.name,
            takeawayNumber = 3L,
            takeawayCode = "D-003",
            customerName = "Arun"
        )
        assertEquals("D-003", tablelessDineIn.displayOrderTitle("Dine-In", "Takeaway"))
        assertEquals("D-003 · Arun", tablelessDineIn.displayOrderTitle("Dine-In", "Takeaway", includeCustomer = true))

        val assignedTable = RestaurantOrder(
            orderType = OrderType.DINE_IN.name,
            tableName = "Table 2",
            takeawayNumber = 4L,
            takeawayCode = "D-004"
        )
        assertEquals("Table 2 · D-004", assignedTable.displayOrderTitle("Dine-In", "Takeaway"))
        assertEquals(
            "Table 2 · Order #2",
            assignedTable.displayOrderTitle("Dine-In", "Takeaway", tableOrderLabel = "Order #2")
        )

        val legacyDineIn = RestaurantOrder(orderType = OrderType.DINE_IN.name)
        assertEquals("Dine-In", legacyDineIn.displayOrderTitle("Dine-In", "Takeaway"))

        val takeaway = RestaurantOrder(orderType = OrderType.TAKEAWAY.name, takeawayCode = "T-007 Raj", takeawayNumber = 7L)
        assertEquals("T-007 Raj", takeaway.displayOrderTitle("Dine-In", "Takeaway"))
    }

    // --- 2. Store backup v2 codec & validated restore planner ---

    @Test
    fun storeBackupV2RoundTripPreservesOrderLinesCombosDietaryAndPrefs() {
        val profile = RestaurantProfile(restaurantName = "Cafe Leaf", ownerName = "Meera", upiId = "cafe@upi")
        val cats = listOf(MenuCategory(id = "cat_1", name = "Snacks", sortOrder = 1L))
        val items = listOf(
            MenuItem(
                id = "item_1",
                categoryId = "cat_1",
                name = "Chicken Puff",
                pricePaise = 4500L,
                active = true,
                archived = false,
                dietaryType = DietaryType.NON_VEG.wireValue
            )
        )
        val tables = listOf(DiningTable(id = "tbl_1", name = "Table 1", totalSeats = 4L, occupiedSeats = 2L))
        val combos = listOf(
            MenuCombo(
                id = "combo_1",
                name = "Evening Combo",
                customPricePaise = 6000L,
                active = true,
                includedItems = listOf(ComboIncludedItem("item_1", "Chicken Puff", 1, 4500L))
            )
        )
        val dietary = mapOf("item_1" to DietaryType.NON_VEG)
        val orders = listOf(
            RestaurantOrder(
                id = "ord_1",
                requestId = "req_1",
                orderType = OrderType.DINE_IN.name,
                status = OrderStatus.COMPLETED.name,
                takeawayCode = "D-001",
                takeawayNumber = 1L,
                customerName = "Ravi",
                businessDate = "2026-12-11",
                paymentMethod = PaymentMethod.UPI.wireValue,
                amountReceivedPaise = 8500L,
                paymentRequestId = "pay_1",
                collected = true,
                totalPaise = 8500L,
                lines = listOf(
                    OrderLine(
                        itemId = "item_1",
                        itemName = "Chicken Puff",
                        categoryId = "cat_1",
                        categoryName = "Snacks",
                        unitPricePaise = 4500L,
                        quantity = 2L,
                        comboBreakdown = "2x Puff"
                    )
                )
            )
        )
        val json = StoreBackupCodec.encode(
            profile = profile,
            categories = cats,
            menuItems = items,
            tables = tables,
            combos = combos,
            dietaryByItemId = dietary,
            orders = orders,
            preferences = StoreBackupPreferences(tableManagementEnabled = false, quickPayNowEnabled = false),
            appVersionName = "1.2.0",
            appVersionCode = 3,
            exportedBusinessDate = "2026-12-11",
            exportedAtMillis = 1700000000000L
        )
        val decoded = StoreBackupCodec.decode(json, fallbackBusinessDate = "2026-12-11").getOrThrow()
        assertEquals(2, decoded.schemaVersion)
        assertEquals("Cafe Leaf", decoded.restaurantName)
        assertEquals(false, decoded.preferences?.tableManagementEnabled)
        assertEquals(1, decoded.categories.size)
        assertEquals(1, decoded.menuItems.size)
        assertEquals(1, decoded.tables.size)
        assertEquals(0L, decoded.tables.first().occupiedSeats)
        assertEquals(1, decoded.combos.size)
        assertEquals(DietaryType.NON_VEG, decoded.dietaryByItemId["item_1"])
        assertEquals(1, decoded.orders.size)
        assertEquals(1, decoded.orders.first().lines.size)
        assertEquals("2x Puff", decoded.orders.first().lines.first().comboBreakdown)
        assertEquals(PaymentMethod.UPI.wireValue, decoded.orders.first().paymentMethod)
    }

    @Test
    fun storeBackupDecodeHandlesLegacyV1AndRejectsCorruptOrUnrelatedJson() {
        val v1Json = """
            {
              "categories": [{"id": "c1", "name": "Tea", "sortOrder": 0}],
              "orders": [{"id": "o1", "orderType": "TAKEAWAY", "status": "COMPLETED", "takeawayCode": "T-001", "businessDate": "2026-12-10", "paymentMethod": "", "totalPaise": 2000}]
            }
        """.trimIndent()
        val payload = StoreBackupCodec.decode(v1Json, fallbackBusinessDate = "2026-12-11").getOrThrow()
        assertEquals(1, payload.schemaVersion)
        assertEquals(1, payload.orders.size)
        // Missing payment method on COMPLETED order is safely defaulted to CASH to satisfy firestore.rules
        assertEquals("CASH", payload.orders.first().paymentMethod)

        assertTrue(StoreBackupCodec.decode("", "2026-12-11").isFailure)
        assertTrue(StoreBackupCodec.decode("{bad json", "2026-12-11").isFailure)
        assertTrue(StoreBackupCodec.decode("{\"hello\":\"world\"}", "2026-12-11").isFailure)
    }

    @Test
    fun storeBackupPlanRestoreDeduplicatesExistingRecordsAndRemapsMatchingCategoryName() {
        val backupJson = """
            {
              "schemaVersion": 2,
              "categories": [
                {"id": "old_cat", "name": "snacks", "sortOrder": 0},
                {"id": "new_cat", "name": "Drinks", "sortOrder": 1}
              ],
              "menuItems": [
                {"id": "item_dup", "name": "Samosa", "categoryId": "old_cat", "pricePaise": 2000, "dietaryType": "veg"},
                {"id": "item_new", "name": "Cutlet", "categoryId": "old_cat", "pricePaise": 3000, "dietaryType": "non-veg"}
              ],
              "orders": [
                {"id": "ord_dup", "requestId": "req_dup", "orderType": "DINE_IN", "status": "COMPLETED", "businessDate": "2026-12-11", "paymentMethod": "CASH", "totalPaise": 2000},
                {"id": "ord_new", "requestId": "req_new", "orderType": "DINE_IN", "status": "COMPLETED", "businessDate": "2026-12-11", "paymentMethod": "UPI", "totalPaise": 3000}
              ]
            }
        """.trimIndent()
        val payload = StoreBackupCodec.decode(backupJson, "2026-12-11").getOrThrow()
        val plan = StoreBackupCodec.planRestore(
            payload = payload,
            existingCategories = listOf(MenuCategory(id = "live_cat", name = "Snacks")),
            existingItems = listOf(MenuItem(id = "item_dup", categoryId = "live_cat", name = "Samosa", pricePaise = 2000L)),
            existingTables = emptyList(),
            existingCombos = emptyList(),
            existingDietaryByItemId = emptyMap(),
            existingOrders = listOf(RestaurantOrder(id = "other_id", requestId = "req_dup"))
        )
        assertEquals(1, plan.preview.categoriesToAdd)
        assertEquals(1, plan.preview.categoriesSkipped)
        assertEquals(1, plan.preview.itemsToAdd)
        assertEquals(1, plan.preview.itemsSkipped)
        assertEquals("live_cat", plan.itemsToCreate.first().categoryId)
        assertEquals(1, plan.preview.ordersToAdd)
        assertEquals(1, plan.preview.ordersSkipped)
        assertEquals(DietaryType.NON_VEG, plan.dietaryTagsToAdd["item_new"])
    }

    // --- 3. Sales filters, WhatsApp closing summary & CSV export ---

    @Test
    fun salesReportFiltersSummaryAndCsvFormulaNeutralizationWorkTogether() {
        val orders = listOf(
            RestaurantOrder(
                id = "o1",
                orderType = OrderType.DINE_IN.name,
                status = OrderStatus.COMPLETED.name,
                takeawayCode = "D-001",
                takeawayNumber = 1L,
                customerName = "=CMD|evil",
                businessDate = "2026-12-11",
                paymentMethod = PaymentMethod.CASH.wireValue,
                totalPaise = 9000L,
                lines = listOf(OrderLine(itemName = "Masala Dosa", unitPricePaise = 5000L, quantity = 2L))
            ),
            RestaurantOrder(
                id = "o2",
                orderType = OrderType.TAKEAWAY.name,
                status = OrderStatus.COMPLETED.name,
                takeawayCode = "T-001",
                takeawayNumber = 1L,
                customerName = "Priya, VIP",
                businessDate = "2026-12-12",
                paymentMethod = PaymentMethod.UPI.wireValue,
                totalPaise = 6000L,
                lines = listOf(OrderLine(itemName = "Filter Coffee", unitPricePaise = 3000L, quantity = 2L))
            ),
            RestaurantOrder(
                id = "o3",
                orderType = OrderType.DINE_IN.name,
                status = OrderStatus.CANCELLED.name,
                takeawayCode = "D-002",
                takeawayNumber = 2L,
                businessDate = "2026-12-11",
                totalPaise = 5000L
            )
        )
        val filteredAll = SalesReportExporter.matchingCompletedOrdersInRange(
            orders = orders,
            profile = null,
            startDate = "2026-12-11",
            endDate = "2026-12-12",
            orderTypeFilter = SalesOrderTypeFilter.ALL,
            paymentFilter = SalesPaymentFilter.ALL
        )
        assertEquals(2, filteredAll.size)
        val dineCash = SalesReportExporter.matchingCompletedOrdersInRange(
            orders = orders,
            profile = null,
            startDate = "2026-12-11",
            endDate = "2026-12-12",
            orderTypeFilter = SalesOrderTypeFilter.DINE_IN,
            paymentFilter = SalesPaymentFilter.CASH
        )
        assertEquals(listOf("o1"), dineCash.map { it.id })

        val gross = SalesReportExporter.computeGrossBreakdown(filteredAll)
        assertEquals(16000L, gross.grossSubtotalPaise)
        assertEquals(1000L, gross.discountPaise)
        assertEquals(15000L, gross.finalTotalPaise)

        val summary = SalesReportExporter.buildClosingSummaryText(
            restaurantName = "Cafe Leaf",
            startDate = "2026-12-11",
            endDate = "2026-12-12",
            analytics = DailyAnalytics(
                businessDate = "2026-12-12",
                totalSalesPaise = 15000L,
                previousSalesPaise = 0L,
                ordersCompleted = 2,
                previousOrdersCompleted = 0,
                guestsServed = 0,
                previousGuestsServed = 0,
                averageBillPaise = 7500L,
                previousAverageBillPaise = 0L,
                cashSalesPaise = 9000L,
                cashOrdersCount = 1,
                upiSalesPaise = 6000L,
                upiOrdersCount = 1,
                dineInSalesPaise = 9000L,
                dineInOrdersCount = 1,
                takeawaySalesPaise = 6000L,
                takeawayOrdersCount = 1,
                last7Days = emptyList(),
                categorySales = emptyList(),
                itemSales = listOf(ItemSalesStat("Masala Dosa", 2, 10000L))
            ),
            matchingOrders = filteredAll,
            orderTypeFilter = SalesOrderTypeFilter.ALL,
            paymentFilter = SalesPaymentFilter.ALL,
            labels = SalesSummaryLabels(
                title = "Sales Summary",
                totalSales = "Total sales",
                orders = "Orders",
                avgBill = "Average bill",
                discount = "Discounts",
                paymentSplit = "Payment Breakdown",
                orderTypeSplit = "Order Type Breakdown",
                cash = "Cash",
                upi = "UPI",
                dineIn = "Dine-In",
                takeaway = "Takeaway",
                topItems = "Top Items",
                filters = "Filters",
                noOrders = "None"
            )
        )
        assertTrue(summary.contains("Cafe Leaf"))
        assertTrue(summary.contains("D-001"))
        assertTrue(summary.contains("T-001"))
        assertTrue(summary.contains("Discounts"))
        assertTrue(summary.contains("Masala Dosa"))

        val csv = SalesReportExporter.buildSalesCsv(filteredAll, null)
        assertTrue(csv.contains("'=CMD|evil"))
        assertTrue(csv.contains("\"Priya, VIP\""))
        assertTrue(csv.contains("100.00,10.00,90.00,COMPLETED"))
    }
}
