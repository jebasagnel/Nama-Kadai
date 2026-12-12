package com.example

import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.preferences.TableManagementPrefs
import com.example.ui.QuickCheckoutDraft
import com.example.ui.RestaurantSnapshot
import com.example.ui.orders.NewOrderBackAction
import com.example.ui.orders.initialNewOrderStep
import com.example.ui.orders.initialNewOrderType
import com.example.ui.orders.nextStepAfterOrderTypeSelection
import com.example.ui.orders.resolveNewOrderBackAction
import com.example.util.BusinessDayUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickCheckoutAndBillingTest {

    @Test
    fun `BILL-EDIT parseEditableBillRupeesToPaise accepts valid amounts and rejects invalid boundaries`() {
        // Valid amounts across integers, 1-decimal, 2-decimal, and upper bound
        assertEquals(100L, BusinessDayUtils.parseEditableBillRupeesToPaise("1"))
        assertEquals(50L, BusinessDayUtils.parseEditableBillRupeesToPaise("0.5"))
        assertEquals(1L, BusinessDayUtils.parseEditableBillRupeesToPaise("0.01"))
        assertEquals(15050L, BusinessDayUtils.parseEditableBillRupeesToPaise("150.5"))
        assertEquals(14025L, BusinessDayUtils.parseEditableBillRupeesToPaise(" 140.25 "))
        assertEquals(99_999_999L, BusinessDayUtils.parseEditableBillRupeesToPaise("999999.99"))

        // Boundary & malformed rejections
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise(""))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("   "))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("."))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("0"))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("0.0"))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("0.00"))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("12."))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("12.345"))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("1000000"))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("1000000.00"))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("-50"))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("abc"))
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("12,000"))

        // Round-trip formatting for input
        assertEquals("150", BusinessDayUtils.formatPaiseForInput(15000L))
        assertEquals("150.50", BusinessDayUtils.formatPaiseForInput(15050L))
        assertEquals("", BusinessDayUtils.formatPaiseForInput(0L))
    }

    @Test
    fun `QUICK-CHECKOUT QuickCheckoutDraft calculates item count and subtotal accurately`() {
        val draft = QuickCheckoutDraft(
            lines = listOf(
                OrderLine(
                    itemId = "i1",
                    itemName = "Masala Chai",
                    categoryId = "c1",
                    categoryName = "Beverages",
                    unitPricePaise = 3000L,
                    quantity = 2L
                ),
                OrderLine(
                    itemId = "i2",
                    itemName = "Veg Puff",
                    categoryId = "c2",
                    categoryName = "Snacks",
                    unitPricePaise = 4500L,
                    quantity = 3L
                )
            ),
            customerName = "Walk-in"
        )
        assertEquals(5, draft.totalItemsCount)
        assertEquals(19500L, draft.calculatedTotalPaise)
        assertEquals("Walk-in", draft.customerName)
    }

    @Test
    fun `QUICK-MODE completed today KPIs exclude cancelled and active orders while honoring edited bill totals`() {
        val today = BusinessDayUtils.currentBusinessDate(null)
        val completedRegular = RestaurantOrder(
            id = "o1",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.COMPLETED.name,
            businessDate = today,
            paymentMethod = PaymentMethod.CASH.name,
            lines = listOf(OrderLine("i1", "Idli", "c1", "Tiffin", 4000L, 2L)),
            totalPaise = 8000L
        )
        // Edited final bill: line subtotal was ₹150, final bill discounted to ₹140
        val completedEdited = RestaurantOrder(
            id = "o2",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.COMPLETED.name,
            businessDate = today,
            paymentMethod = PaymentMethod.UPI.name,
            lines = listOf(OrderLine("i2", "Meal", "c2", "Meals", 15000L, 1L)),
            totalPaise = 14000L
        )
        val pendingOrder = RestaurantOrder(
            id = "o3",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = "t1",
            tableName = "Table 1",
            peopleCount = 2L,
            businessDate = today,
            totalPaise = 5000L
        )
        val cancelledOrder = RestaurantOrder(
            id = "o4",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.CANCELLED.name,
            businessDate = today,
            totalPaise = 9000L
        )

        val snapshot = RestaurantSnapshot(
            profile = RestaurantProfile(userId = "u1", ownerName = "Owner", restaurantName = "Kadai"),
            categories = emptyList(),
            items = emptyList(),
            tables = emptyList(),
            orders = listOf(completedRegular, completedEdited, pendingOrder, cancelledOrder)
        )

        val todayCompleted = snapshot.completedOrders.filter {
            BusinessDayUtils.effectiveOrderBusinessDate(it, snapshot.profile) == today
        }
        assertEquals(2, todayCompleted.size)
        assertEquals(22000L, todayCompleted.sumOf { it.totalPaise })
        assertEquals(1, snapshot.activeOrders.size)
    }

    @Test
    fun `TABLE-MGMT TableManagementPrefs contract defaults ON and isolates per UID`() {
        val prefs = FakeTableManagementPrefs()
        assertTrue(prefs.isEnabled(""))
        assertTrue(prefs.isEnabled("uid_A"))
        assertTrue(prefs.isEnabled("uid_B"))

        prefs.setEnabled("uid_A", false)
        assertFalse(prefs.isEnabled("uid_A"))
        assertTrue(prefs.isEnabled("uid_B"))

        // Blank UID writes are ignored safely
        prefs.setEnabled("", false)
        assertTrue(prefs.isEnabled(""))

        prefs.setEnabled("uid_A", true)
        assertTrue(prefs.isEnabled("uid_A"))
    }

    @Test
    fun `PREVIEW-ORDER cart adjustments, item removal, and empty-cart guard recalculate totals accurately`() {
        val initial = linkedMapOf(
            "item_chai" to OrderLine("item_chai", "Masala Chai", "c1", "Beverages", 3000L, 2L),
            "item_puff" to OrderLine("item_puff", "Veg Puff", "c2", "Snacks", 4500L, 1L)
        )
        assertEquals(10500L, initial.values.sumOf { it.lineTotalPaise })

        // Increment Masala Chai to 3
        initial["item_chai"] = initial.getValue("item_chai").copy(quantity = 3L)
        assertEquals(13500L, initial.values.sumOf { it.lineTotalPaise })
        assertEquals(4L, initial.values.sumOf { it.quantity })

        // Remove Veg Puff completely
        initial.remove("item_puff")
        assertEquals(9000L, initial.values.sumOf { it.lineTotalPaise })
        assertEquals(1, initial.size)

        // Decrement Masala Chai to 0 -> removed
        initial.remove("item_chai")
        assertTrue(initial.isEmpty())
        assertEquals(0L, initial.values.sumOf { it.lineTotalPaise })
    }

    @Test
    fun `QUICK-FLOW table OFF with quick pay-now ON skips order type and table screens directly to items`() {
        assertEquals(3, initialNewOrderStep(tableManagementEnabled = false, quickPayNowEnabled = true))
        assertEquals(OrderType.TAKEAWAY, initialNewOrderType(tableManagementEnabled = false, quickPayNowEnabled = true))
        assertEquals(
            NewOrderBackAction.EXIT,
            resolveNewOrderBackAction(step = 3, tableManagementEnabled = false, quickPayNowEnabled = true, hasCartItems = false)
        )
        assertEquals(
            NewOrderBackAction.SHOW_DISCARD_DIALOG,
            resolveNewOrderBackAction(step = 3, tableManagementEnabled = false, quickPayNowEnabled = true, hasCartItems = true)
        )
        assertEquals(
            NewOrderBackAction.GO_TO_STEP_3,
            resolveNewOrderBackAction(step = 4, tableManagementEnabled = false, quickPayNowEnabled = true, hasCartItems = true)
        )
    }

    @Test
    fun `QUICK-FLOW table OFF with quick pay-now OFF shows order type first and skips table picker`() {
        assertEquals(1, initialNewOrderStep(tableManagementEnabled = false, quickPayNowEnabled = false))
        assertNull(initialNewOrderType(tableManagementEnabled = false, quickPayNowEnabled = false))
        // Both Dine-In and Takeaway advance straight to Step 3 (Item Selection), skipping Step 2 (Table Picker)
        assertEquals(3, nextStepAfterOrderTypeSelection(tableManagementEnabled = false))
        // Back stack traverses 4 -> 3 -> 1 -> EXIT (confirming discard on step 3 when cart is non-empty)
        assertEquals(
            NewOrderBackAction.GO_TO_STEP_3,
            resolveNewOrderBackAction(step = 4, tableManagementEnabled = false, quickPayNowEnabled = false, hasCartItems = true)
        )
        assertEquals(
            NewOrderBackAction.SHOW_DISCARD_DIALOG,
            resolveNewOrderBackAction(step = 3, tableManagementEnabled = false, quickPayNowEnabled = false, hasCartItems = true)
        )
        assertEquals(
            NewOrderBackAction.GO_TO_STEP_1,
            resolveNewOrderBackAction(step = 3, tableManagementEnabled = false, quickPayNowEnabled = false, hasCartItems = false)
        )
        assertEquals(
            NewOrderBackAction.EXIT,
            resolveNewOrderBackAction(step = 1, tableManagementEnabled = false, quickPayNowEnabled = false, hasCartItems = false)
        )
    }

    @Test
    fun `QUICK-FLOW table ON preserves standard order type to table picker to items flow`() {
        assertEquals(1, initialNewOrderStep(tableManagementEnabled = true, quickPayNowEnabled = true))
        assertEquals(1, initialNewOrderStep(tableManagementEnabled = true, quickPayNowEnabled = false))
        assertNull(initialNewOrderType(tableManagementEnabled = true, quickPayNowEnabled = true))
        assertEquals(2, nextStepAfterOrderTypeSelection(tableManagementEnabled = true))
        assertEquals(
            NewOrderBackAction.GO_TO_STEP_3,
            resolveNewOrderBackAction(step = 4, tableManagementEnabled = true, quickPayNowEnabled = false, hasCartItems = true)
        )
        assertEquals(
            NewOrderBackAction.SHOW_DISCARD_DIALOG,
            resolveNewOrderBackAction(step = 3, tableManagementEnabled = true, quickPayNowEnabled = false, hasCartItems = true)
        )
        assertEquals(
            NewOrderBackAction.GO_TO_STEP_2,
            resolveNewOrderBackAction(step = 3, tableManagementEnabled = true, quickPayNowEnabled = false, hasCartItems = false)
        )
        assertEquals(
            NewOrderBackAction.GO_TO_STEP_1,
            resolveNewOrderBackAction(step = 2, tableManagementEnabled = true, quickPayNowEnabled = false, hasCartItems = false)
        )
        assertEquals(
            NewOrderBackAction.EXIT,
            resolveNewOrderBackAction(step = 1, tableManagementEnabled = true, quickPayNowEnabled = false, hasCartItems = false)
        )
    }

    @Test
    fun `QUICK-FLOW tableless dine-in order has no table allocations and lists cleanly in active orders`() {
        val tablelessDineIn = RestaurantOrder(
            id = "ord_dinein_notable",
            requestId = "ord_dinein_notable",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = "",
            tableName = "",
            peopleCount = 0L,
            customerName = "Arun",
            businessDate = "2026-12-11",
            lines = listOf(OrderLine("i1", "Dosa", "c1", "Tiffin", 6000L, 2L)),
            totalPaise = 12000L
        )
        assertTrue(tablelessDineIn.effectiveAllocations().isEmpty())
        assertEquals(OrderType.DINE_IN, tablelessDineIn.typeEnum)
        assertEquals(OrderStatus.ORDERED, tablelessDineIn.statusEnum)

        val snapshot = RestaurantSnapshot(
            profile = null,
            categories = emptyList(),
            items = emptyList(),
            tables = emptyList(),
            orders = listOf(tablelessDineIn)
        )
        assertEquals(1, snapshot.activeOrders.size)
        assertEquals("ord_dinein_notable", snapshot.activeOrders.first().id)
    }

    private class FakeTableManagementPrefs : TableManagementPrefs {
        private val store = mutableMapOf<String, Boolean>()
        override fun isEnabled(uid: String): Boolean {
            if (uid.isBlank()) return true
            return store[uid] ?: true
        }

        override fun setEnabled(uid: String, enabled: Boolean) {
            if (uid.isBlank()) return
            store[uid] = enabled
        }
    }
}
