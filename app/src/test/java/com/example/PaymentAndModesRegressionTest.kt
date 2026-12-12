package com.example

import com.example.data.model.DietaryType
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.preferences.BillAdjustmentMode
import com.example.data.preferences.BillAdjustmentPrefs
import com.example.data.preferences.DietaryDisplayPrefs
import com.example.data.preferences.DietaryJsonCodec
import com.example.data.preferences.DietaryStore
import com.example.util.BillAdjustmentCalculator
import com.example.util.BillAdjustmentError
import com.example.util.BusinessDayUtils
import com.example.util.QrCodeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentAndModesRegressionTest {

    @Test
    fun `PAY-PCT small bill 10 rupees with 10 percent discount computes 9 rupees final`() {
        val state = BillAdjustmentCalculator.onDiscountInputChanged(
            subtotalPaise = 1000L,
            mode = BillAdjustmentMode.PERCENT,
            rawInput = "10"
        )
        assertTrue(state.isValid)
        assertTrue(state.isAdjusted)
        assertEquals(100L, state.discountPaise)
        assertEquals(900L, state.effectiveTotalPaise)
        assertEquals("9", state.finalBillInput)
        assertEquals("10", state.discountPercentDisplay)
    }

    @Test
    fun `PAY-PCT multi-item order with 5, 10, 20 percent and fractional rounding computes exact paise`() {
        val subtotal = 35000L // ₹350.00
        val p5 = BillAdjustmentCalculator.onDiscountInputChanged(subtotal, BillAdjustmentMode.PERCENT, "5")
        assertTrue(p5.isValid)
        assertEquals(1750L, p5.discountPaise)
        assertEquals(33250L, p5.effectiveTotalPaise)
        assertEquals("332.50", p5.finalBillInput)

        val p10 = BillAdjustmentCalculator.onDiscountInputChanged(subtotal, BillAdjustmentMode.PERCENT, "10")
        assertTrue(p10.isValid)
        assertEquals(3500L, p10.discountPaise)
        assertEquals(31500L, p10.effectiveTotalPaise)

        val p20 = BillAdjustmentCalculator.onDiscountInputChanged(subtotal, BillAdjustmentMode.PERCENT, "20")
        assertTrue(p20.isValid)
        assertEquals(7000L, p20.discountPaise)
        assertEquals(28000L, p20.effectiveTotalPaise)

        // Fractional paise HALF_UP: ₹99.00 (9900 paise) @ 12.5% -> 1237.5 -> 1238 paise off -> 8662 paise
        val odd = BillAdjustmentCalculator.onDiscountInputChanged(9900L, BillAdjustmentMode.PERCENT, "12.5")
        assertTrue(odd.isValid)
        assertEquals(1238L, odd.discountPaise)
        assertEquals(8662L, odd.effectiveTotalPaise)
        assertEquals("86.62", odd.finalBillInput)
    }

    @Test
    fun `PAY-BIDI fixed rupee off and direct final bill edit stay synchronized`() {
        // ₹50 off ₹350 -> ₹300 final
        val byDiscount = BillAdjustmentCalculator.onDiscountInputChanged(35000L, BillAdjustmentMode.AMOUNT, "50")
        assertTrue(byDiscount.isValid)
        assertEquals(5000L, byDiscount.discountPaise)
        assertEquals(30000L, byDiscount.effectiveTotalPaise)
        assertEquals("300", byDiscount.finalBillInput)

        // Direct final bill edit ₹300 on ₹350 subtotal syncs discount in ₹ mode and % mode
        val finalInAmount = BillAdjustmentCalculator.onFinalBillInputChanged(35000L, BillAdjustmentMode.AMOUNT, "300")
        assertTrue(finalInAmount.isValid)
        assertEquals(5000L, finalInAmount.discountPaise)
        assertEquals("50", finalInAmount.discountInput)

        val finalInPercent = BillAdjustmentCalculator.onFinalBillInputChanged(35000L, BillAdjustmentMode.PERCENT, "315")
        assertTrue(finalInPercent.isValid)
        assertEquals(3500L, finalInPercent.discountPaise)
        assertEquals("10", finalInPercent.discountInput)

        // Direct increase above subtotal keeps final valid with 0 discount
        val surcharge = BillAdjustmentCalculator.onFinalBillInputChanged(35000L, BillAdjustmentMode.PERCENT, "400")
        assertTrue(surcharge.isValid)
        assertTrue(surcharge.isAdjusted)
        assertEquals(40000L, surcharge.effectiveTotalPaise)
        assertEquals(0L, surcharge.discountPaise)
        assertEquals("", surcharge.discountInput)
    }

    @Test
    fun `PAY-SWITCH switching between rupees and percent mid-edit converts accurately without resetting total`() {
        val start = BillAdjustmentCalculator.onDiscountInputChanged(20000L, BillAdjustmentMode.AMOUNT, "30")
        assertEquals(17000L, start.effectiveTotalPaise)
        assertEquals(3000L, start.discountPaise)

        val toPercent = BillAdjustmentCalculator.onModeChanged(start, BillAdjustmentMode.PERCENT)
        assertEquals(BillAdjustmentMode.PERCENT, toPercent.mode)
        assertEquals(17000L, toPercent.effectiveTotalPaise)
        assertEquals("15", toPercent.discountInput)

        val backToRupees = BillAdjustmentCalculator.onModeChanged(toPercent, BillAdjustmentMode.AMOUNT)
        assertEquals(BillAdjustmentMode.AMOUNT, backToRupees.mode)
        assertEquals(17000L, backToRupees.effectiveTotalPaise)
        assertEquals("30", backToRupees.discountInput)
    }

    @Test
    fun `PAY-EDGE invalid typing, over 100 percent, exceeding subtotal, and 100 percent off 0 rupee guard`() {
        // Clearing discount input restores subtotal cleanly
        val cleared = BillAdjustmentCalculator.onDiscountInputChanged(15000L, BillAdjustmentMode.PERCENT, "")
        assertTrue(cleared.isValid)
        assertFalse(cleared.isAdjusted)
        assertEquals(15000L, cleared.effectiveTotalPaise)

        // Incomplete decimal typing flags error cleanly without crashing or discarding typed characters
        val trailingDot = BillAdjustmentCalculator.onDiscountInputChanged(15000L, BillAdjustmentMode.PERCENT, "10.")
        assertFalse(trailingDot.isValid)
        assertEquals(BillAdjustmentError.INVALID_PERCENT, trailingDot.error)
        assertEquals("10.", trailingDot.discountInput)

        val singleDot = BillAdjustmentCalculator.onFinalBillInputChanged(15000L, BillAdjustmentMode.AMOUNT, ".")
        assertFalse(singleDot.isValid)
        assertEquals(BillAdjustmentError.INVALID_FINAL_AMOUNT, singleDot.error)
        assertEquals(".", singleDot.finalBillInput)

        // > 100% rejected
        val over100 = BillAdjustmentCalculator.onDiscountInputChanged(15000L, BillAdjustmentMode.PERCENT, "105")
        assertFalse(over100.isValid)
        assertEquals(BillAdjustmentError.INVALID_PERCENT, over100.error)

        // Discount > subtotal rejected
        val tooMuchRupees = BillAdjustmentCalculator.onDiscountInputChanged(15000L, BillAdjustmentMode.AMOUNT, "200")
        assertFalse(tooMuchRupees.isValid)
        assertEquals(BillAdjustmentError.DISCOUNT_EXCEEDS_SUBTOTAL, tooMuchRupees.error)

        // Empty final bill rejected
        val emptyFinal = BillAdjustmentCalculator.onFinalBillInputChanged(15000L, BillAdjustmentMode.AMOUNT, "")
        assertFalse(emptyFinal.isValid)
        assertEquals(BillAdjustmentError.INVALID_FINAL_AMOUNT, emptyFinal.error)

        // 100% off -> ₹0 valid final total; UPI QR URI still formats strictly > 0L while ₹0 uses notice
        val fullOff = BillAdjustmentCalculator.onDiscountInputChanged(15000L, BillAdjustmentMode.PERCENT, "100")
        assertTrue(fullOff.isValid)
        assertTrue(fullOff.isAdjusted)
        assertEquals(0L, fullOff.effectiveTotalPaise)
        assertEquals(15000L, fullOff.discountPaise)
        assertEquals("0", fullOff.finalBillInput)

        // Negative or non-numeric chars stripped safely
        val negAttempt = BillAdjustmentCalculator.onDiscountInputChanged(15000L, BillAdjustmentMode.PERCENT, "-5")
        assertTrue(negAttempt.isValid)
        assertEquals("5", negAttempt.discountInput)

        // Verify valid edited UPI total formatting remains exact
        assertEquals("9.00", QrCodeUtils.formatUpiAmount(900L))
        assertEquals("0.00", QrCodeUtils.formatUpiAmount(0L))
        assertTrue(QrCodeUtils.isValidUpiId("shop@okaxis"))

        // Backward compatibility: BusinessDayUtils.parseEditableBillRupeesToPaise("0") stays null
        assertNull(BusinessDayUtils.parseEditableBillRupeesToPaise("0"))
    }

    @Test
    fun `PAY-PREF BillAdjustmentPrefs remembers last-used mode per UID and defaults to AMOUNT`() {
        val prefs = FakeBillAdjustmentPrefs()
        assertEquals(BillAdjustmentMode.AMOUNT, prefs.getMode(""))
        assertEquals(BillAdjustmentMode.AMOUNT, prefs.getMode("uid_1"))
        assertEquals(BillAdjustmentMode.AMOUNT, prefs.getMode("uid_2"))

        prefs.setMode("uid_1", BillAdjustmentMode.PERCENT)
        assertEquals(BillAdjustmentMode.PERCENT, prefs.getMode("uid_1"))
        assertEquals(BillAdjustmentMode.AMOUNT, prefs.getMode("uid_2"))

        prefs.clearForUser("uid_1")
        assertEquals(BillAdjustmentMode.AMOUNT, prefs.getMode("uid_1"))
    }

    @Test
    fun `DIETARY-TOGGLE toggling badges OFF then ON preserves stored DietaryStore tags`() {
        val displayPrefs = FakeDietaryDisplayPrefs()
        val store = InMemoryDietaryStore()
        val uid = "shop_uid_1"

        assertTrue(displayPrefs.isEnabled(uid))
        store.saveDietaryMap(
            uid,
            mapOf("item_biryani" to DietaryType.NON_VEG, "item_idli" to DietaryType.VEG)
        )

        // Switch OFF for retail / non-restaurant shop mode
        displayPrefs.setEnabled(uid, false)
        assertFalse(displayPrefs.isEnabled(uid))

        // Underlying stored tags remain intact and round-trip cleanly
        val savedWhileOff = store.loadDietaryMap(uid)
        assertEquals(DietaryType.NON_VEG, savedWhileOff["item_biryani"])
        assertEquals(DietaryType.VEG, savedWhileOff["item_idli"])
        val reEncoded = DietaryJsonCodec.decode(DietaryJsonCodec.encode(savedWhileOff))
        assertEquals(savedWhileOff, reEncoded)

        // Switch back ON
        displayPrefs.setEnabled(uid, true)
        assertTrue(displayPrefs.isEnabled(uid))
        assertEquals(DietaryType.NON_VEG, store.loadDietaryMap(uid)["item_biryani"])
    }

    @Test
    fun `QUICK-SALES item quantity and direct billing summary match completed orders and ignore cancelled or active`() {
        val today = BusinessDayUtils.currentBusinessDate(null)
        val orders = listOf(
            RestaurantOrder(
                id = "q1",
                orderType = OrderType.TAKEAWAY.name,
                status = OrderStatus.COMPLETED.name,
                businessDate = today,
                paymentMethod = PaymentMethod.CASH.name,
                lines = listOf(
                    OrderLine("i1", "Dosa", "c1", "Tiffin", 6000L, 2L),
                    OrderLine("i2", "Tea", "c2", "Beverages", 2000L, 3L)
                ),
                totalPaise = 18000L
            ),
            RestaurantOrder(
                id = "q2",
                orderType = OrderType.TAKEAWAY.name,
                status = OrderStatus.COMPLETED.name,
                businessDate = today,
                paymentMethod = PaymentMethod.UPI.name,
                lines = listOf(OrderLine("i3", "Meal", "c3", "Meals", 15000L, 1L)),
                totalPaise = 13500L // 10% discounted from ₹150
            ),
            RestaurantOrder(
                id = "q_active",
                orderType = OrderType.TAKEAWAY.name,
                status = OrderStatus.ORDERED.name,
                businessDate = today,
                lines = listOf(OrderLine("i1", "Dosa", "c1", "Tiffin", 6000L, 5L)),
                totalPaise = 30000L
            ),
            RestaurantOrder(
                id = "q_void",
                orderType = OrderType.TAKEAWAY.name,
                status = OrderStatus.CANCELLED.name,
                businessDate = today,
                lines = listOf(OrderLine("i1", "Dosa", "c1", "Tiffin", 6000L, 4L)),
                totalPaise = 24000L
            )
        )
        val profile = RestaurantProfile(userId = "u1", ownerName = "Owner", restaurantName = "QuickShop")
        val completedToday = orders.filter {
            it.statusEnum == OrderStatus.COMPLETED &&
                BusinessDayUtils.effectiveOrderBusinessDate(it, profile) == today
        }
        val itemsSold = completedToday.sumOf { ord -> ord.lines.sumOf { it.quantity.toInt() } }
        val totalPaise = completedToday.sumOf { it.totalPaise }
        assertEquals(2, completedToday.size)
        assertEquals(6, itemsSold)
        assertEquals(31500L, totalPaise)
        assertEquals(15750L, totalPaise / completedToday.size)
    }

    private class FakeBillAdjustmentPrefs : BillAdjustmentPrefs {
        private val map = mutableMapOf<String, BillAdjustmentMode>()
        override fun getMode(uid: String): BillAdjustmentMode {
            if (uid.isBlank()) return BillAdjustmentMode.AMOUNT
            return map[uid] ?: BillAdjustmentMode.AMOUNT
        }

        override fun setMode(uid: String, mode: BillAdjustmentMode) {
            if (uid.isBlank()) return
            map[uid] = mode
        }

        override fun clearForUser(uid: String) {
            if (uid.isBlank()) return
            map.remove(uid)
        }
    }

    private class FakeDietaryDisplayPrefs : DietaryDisplayPrefs {
        private val map = mutableMapOf<String, Boolean>()
        override fun isEnabled(uid: String): Boolean {
            if (uid.isBlank()) return true
            return map[uid] ?: true
        }

        override fun setEnabled(uid: String, enabled: Boolean) {
            if (uid.isBlank()) return
            map[uid] = enabled
        }
    }

    private class InMemoryDietaryStore : DietaryStore {
        private val data = mutableMapOf<String, Map<String, DietaryType>>()
        override fun loadDietaryMap(uid: String): Map<String, DietaryType> = data[uid].orEmpty()
        override fun saveDietaryMap(uid: String, map: Map<String, DietaryType>) {
            data[uid] = map.toMap()
        }

        override fun clearForUser(uid: String) {
            data.remove(uid)
        }
    }
}
