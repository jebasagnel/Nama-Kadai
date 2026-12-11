package com.example

import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.ComboIncludedItem
import com.example.data.model.DietaryType
import com.example.data.model.MenuCombo
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.preferences.TableManagementPrefs
import com.example.data.repository.ReturningSecurityPrefs
import com.example.security.InputSanitizer
import com.example.security.PinAttemptLimiter
import com.example.ui.QuickCheckoutDraft
import com.example.ui.RestaurantSnapshot
import com.example.ui.navigation.ROUTE_NEW_ORDER
import com.example.ui.navigation.ROUTE_PAYMENT
import com.example.ui.navigation.ROUTE_PAYMENT_QUICK
import com.example.ui.navigation.ROUTE_SHELL
import com.example.ui.navigation.shouldPopBackStackSafely
import com.example.ui.navigation.shouldPopToShellSafely
import com.example.util.BusinessDayUtils
import com.example.util.MenuImportParser
import com.example.util.QrCodeUtils
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive QA regression test suite covering:
 * - Two-Mode Table-OFF quick flows (Pay-Now vs Eat-Then-Pay) & per-UID prefs
 * - 1-Day business-day date lag reproduction, detection, and immediate recovery
 * - Past-midnight cutoff accuracy, cancelled order exclusion, Combos, DietaryType & Menu Import
 * - Firebase allowlist / new-user profile recovery & backstack safety contracts
 */
class QaRegressionSuiteTest {

    @Test
    fun `QUICK-MODES quickPayNowEnabled defaults ON and isolates cleanly per Firebase UID`() {
        val prefs = InMemoryTableManagementPrefs()
        assertTrue(prefs.isEnabled("uid_1"))
        assertTrue(prefs.isQuickPayNowEnabled("uid_1"))
        assertTrue(prefs.isQuickPayNowEnabled(""))

        // Toggle Table Management OFF and switch to Eat-Then-Pay for uid_1 only
        prefs.setEnabled("uid_1", false)
        prefs.setQuickPayNowEnabled("uid_1", false)

        assertFalse(prefs.isEnabled("uid_1"))
        assertFalse(prefs.isQuickPayNowEnabled("uid_1"))

        // Other accounts remain completely isolated on default ON/ON
        assertTrue(prefs.isEnabled("uid_2"))
        assertTrue(prefs.isQuickPayNowEnabled("uid_2"))

        // Blank UID mutations never corrupt stored state
        prefs.setQuickPayNowEnabled("", false)
        assertTrue(prefs.isQuickPayNowEnabled(""))
    }

    @Test
    fun `EAT-THEN-PAY active takeaway orders stay queued under Home and Orders until settled`() {
        val today = "2026-12-11"
        val profile = RestaurantProfile(
            userId = "uid_quick",
            ownerName = "Arun",
            restaurantName = "Filter Cafe",
            businessDayEndMinutes = 0L
        )
        val eatThenPayOrder = RestaurantOrder(
            id = "ord_etp_1",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.ORDERED.name,
            takeawayNumber = 1L,
            takeawayCode = "T-001",
            tableId = "",
            tableName = "",
            customerName = "Ravi",
            peopleCount = 0L,
            businessDate = today,
            lines = listOf(
                OrderLine(
                    itemId = "item_1",
                    itemName = "Masala Dosa",
                    categoryId = "cat_tiffin",
                    categoryName = "Tiffin",
                    unitPricePaise = 8000L,
                    quantity = 2L
                )
            ),
            totalPaise = 16000L
        )
        val settledCounterOrder = RestaurantOrder(
            id = "ord_paid_1",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.COMPLETED.name,
            paymentMethod = PaymentMethod.UPI.name,
            takeawayNumber = 2L,
            takeawayCode = "T-002",
            businessDate = today,
            lines = listOf(OrderLine("item_2", "Filter Coffee", "cat_bev", "Beverages", 3000L, 1L)),
            totalPaise = 3000L
        )
        val voidedOrder = RestaurantOrder(
            id = "ord_void_1",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.CANCELLED.name,
            businessDate = today,
            totalPaise = 50000L
        )

        val snapshot = RestaurantSnapshot(
            profile = profile,
            categories = emptyList(),
            items = emptyList(),
            tables = emptyList(),
            orders = listOf(eatThenPayOrder, settledCounterOrder, voidedOrder)
        )

        // Eat-Then-Pay order appears in activeOrders with zero orphaned tableId and clean preview code
        assertEquals(listOf("ord_etp_1"), snapshot.activeOrders.map { it.id })
        assertEquals("T-003", snapshot.formatTakeawayPreview(today, ""))
        assertEquals("T-003 Priya", snapshot.formatTakeawayPreview(today, "Priya"))
        assertEquals(listOf("ord_paid_1"), snapshot.completedOrders.map { it.id })
        assertEquals(listOf("ord_void_1"), snapshot.cancelledOrders.map { it.id })
    }

    @Test
    fun `DATE-LAG reproduces PM cutoff 1-day shift and verifies instant recovery while protecting midnight shifts`() {
        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            // 2026-12-11 10:00:00 UTC
            val dec11MorningMillis = 1796983200000L
            assertEquals("2026-12-11", BusinessDayUtils.computeBusinessDate(dec11MorningMillis, 0))

            // Account with accidentally configured 11:00 PM (1380 min) cutoff -> lags behind to 2026-12-10
            val shiftedProfile = RestaurantProfile(
                userId = "uid_lagging",
                businessDayEndMinutes = 1380L
            )
            assertEquals("2026-12-10", BusinessDayUtils.computeBusinessDate(dec11MorningMillis, 1380))
            assertTrue(BusinessDayUtils.isDaytimeCutoffWarning(1380))
            assertTrue(BusinessDayUtils.isTodayLaggingCalendarDate(shiftedProfile, dec11MorningMillis))

            // Immediate recovery allowed when recovering from >= 360 to < 360 (12:00 AM or 2:00 AM)
            assertTrue(BusinessDayUtils.shouldApplyBusinessDayChangeImmediately(1380, 0))
            assertTrue(BusinessDayUtils.shouldApplyBusinessDayChangeImmediately(1380, 120))
            // Normal overnight shifts remain scheduled for tomorrow
            assertFalse(BusinessDayUtils.shouldApplyBusinessDayChangeImmediately(0, 120))
            assertFalse(BusinessDayUtils.shouldApplyBusinessDayChangeImmediately(120, 180))
            // Switching between two daytime/PM cutoffs respects standard confirmation rule
            assertFalse(BusinessDayUtils.shouldApplyBusinessDayChangeImmediately(1380, 1320))

            // Valid 2:00 AM cutoff never triggers daytime lag during daytime hours
            val validLateNightProfile = RestaurantProfile(
                userId = "uid_late",
                businessDayEndMinutes = 120L
            )
            assertFalse(BusinessDayUtils.isTodayLaggingCalendarDate(validLateNightProfile, dec11MorningMillis))
            // At 01:30 AM on Dec 11, 2:00 AM cutoff still intentionally assigns to Dec 10 shift
            val dec11At0130Millis = 1796952600000L
            assertEquals("2026-12-10", BusinessDayUtils.computeBusinessDate(dec11At0130Millis, 120))
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun `ALLOWLIST-AND-NAV ReturningSecurityPrefs distinguishes brand-new profile vs permission denied and guards backstack`() {
        val missingBrandNew = ReturningSecurityPrefs(
            hasProfile = false,
            profileConfirmedMissing = true,
            permissionDenied = false
        )
        assertTrue(missingBrandNew.profileConfirmedMissing && missingBrandNew.settingsPinHash.isBlank())

        val unallowlistedPending = ReturningSecurityPrefs(
            hasProfile = false,
            profileConfirmedMissing = false,
            permissionDenied = true
        )
        assertTrue(unallowlistedPending.permissionDenied)

        // Shell startDestination cannot be popped under any flow; Pay-Now & Takeaway payment routes return safely
        assertFalse(shouldPopBackStackSafely(ROUTE_SHELL, hasPreviousEntry = true, isStartedOrResumed = true))
        assertFalse(shouldPopToShellSafely(ROUTE_SHELL, isStartedOrResumed = true))
        assertTrue(shouldPopToShellSafely(ROUTE_PAYMENT_QUICK, isStartedOrResumed = true))
        assertTrue(shouldPopToShellSafely(ROUTE_PAYMENT, isStartedOrResumed = true))
        assertTrue(shouldPopBackStackSafely(ROUTE_NEW_ORDER, hasPreviousEntry = true, isStartedOrResumed = true))
    }

    @Test
    fun `REGRESSION combos, dietary markers, flat menu import, dynamic UPI and PIN limiter remain intact`() {
        val vegItem = MenuItem(id = "i1", categoryId = "c1", name = "Veg Fried Rice", pricePaise = 11000L)
        assertEquals(DietaryType.VEG, vegItem.dietaryEnum)
        assertTrue(vegItem.isVeg)

        val nonVegItem = MenuItem(
            id = "i2",
            categoryId = "c1",
            name = "Chicken 65",
            pricePaise = 18000L,
            dietaryType = DietaryType.NON_VEG.wireValue
        )
        assertEquals(DietaryType.NON_VEG, nonVegItem.dietaryEnum)
        assertFalse(nonVegItem.isVeg)

        val combo = MenuCombo(
            id = "cmb1",
            name = "Lunch Combo",
            customPricePaise = 25000L,
            includedItems = listOf(
                ComboIncludedItem("i1", "Veg Fried Rice", 1, 11000L),
                ComboIncludedItem("i2", "Chicken 65", 1, 18000L)
            )
        )
        assertEquals(29000L, combo.individualTotalPaise)
        assertEquals(4000L, combo.savingsPaise)
        val line = combo.toOrderLine("Combos", 2)
        assertEquals(COMBOS_CATEGORY_ID, line.categoryId)
        assertEquals(50000L, line.lineTotalPaise)

        val quickDraft = QuickCheckoutDraft(lines = listOf(line), customerName = "Walk-in")
        assertEquals(50000L, quickDraft.calculatedTotalPaise)
        assertEquals("500.00", QrCodeUtils.formatUpiAmount(quickDraft.calculatedTotalPaise))

        val parsed = MenuImportParser.parseAndValidate("Chicken 65 | ₹180/-\nIdli | 40.00", emptyList())
        assertEquals(2, parsed.rows.size)
        assertEquals("Chicken 65", parsed.rows[0].name)
        assertEquals("180", parsed.rows[0].priceText)

        var clockMs = 1_000L
        val limiter = PinAttemptLimiter(maxAttempts = 5, cooldownMillis = 30_000L) { clockMs }
        repeat(4) { assertFalse(limiter.recordFailure()) }
        assertTrue(limiter.recordFailure())
        assertTrue(limiter.isLockedOut())
        clockMs += 31_000L
        assertFalse(limiter.isLockedOut())

        assertFalse(InputSanitizer.isValidDocumentId("../secret"))
        assertTrue(InputSanitizer.isValidDocumentId("ord_etp_1"))
    }

    private class InMemoryTableManagementPrefs : TableManagementPrefs {
        private val tableStore = mutableMapOf<String, Boolean>()
        private val quickPayStore = mutableMapOf<String, Boolean>()

        override fun isEnabled(uid: String): Boolean {
            if (uid.isBlank()) return true
            return tableStore[uid] ?: true
        }

        override fun setEnabled(uid: String, enabled: Boolean) {
            if (uid.isBlank()) return
            tableStore[uid] = enabled
        }

        override fun isQuickPayNowEnabled(uid: String): Boolean {
            if (uid.isBlank()) return true
            return quickPayStore[uid] ?: true
        }

        override fun setQuickPayNowEnabled(uid: String, enabled: Boolean) {
            if (uid.isBlank()) return
            quickPayStore[uid] = enabled
        }
    }
}
