package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.i18n.AppStrings
import com.example.security.InputSanitizer
import com.example.security.PinAttemptLimiter
import com.example.security.PinSecurity
import com.example.ui.QuickCheckoutDraft
import com.example.ui.RestaurantSnapshot
import com.example.ui.navigation.ROUTE_NEW_ORDER
import com.example.ui.navigation.ROUTE_PAYMENT
import com.example.ui.navigation.ROUTE_PAYMENT_QUICK
import com.example.ui.navigation.ROUTE_SHELL
import com.example.ui.navigation.computeTabSlideDirection
import com.example.ui.navigation.shouldPopBackStackSafely
import com.example.ui.navigation.shouldPopToShellSafely
import com.example.util.BusinessDayUtils
import com.example.util.ImportMenuBatchItem
import com.example.util.MenuImportParser
import com.example.util.QrCodeUtils
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Holistic offline QA regression suite verifying navigation safety guards,
 * tab transition directionality, one-by-one + batch Menu Import workflows,
 * UPI dynamic QR math, business-day cutoff boundaries, and security gates.
 */
class HolisticAuditAndRegressionTest {

    @Test
    fun `NAV-GUARD quick checkout Done and Back never pop ROUTE_SHELL startDestination`() {
        // At ROUTE_SHELL (even when RESUMED), popping must be strictly refused so NavHost never blanks out
        assertFalse(shouldPopBackStackSafely(ROUTE_SHELL, hasPreviousEntry = false, isStartedOrResumed = true))
        assertFalse(shouldPopBackStackSafely(ROUTE_SHELL, hasPreviousEntry = true, isStartedOrResumed = true))
        assertFalse(shouldPopToShellSafely(ROUTE_SHELL, isStartedOrResumed = true))

        // Null route or stopped lifecycle cannot pop
        assertFalse(shouldPopBackStackSafely(null, hasPreviousEntry = true, isStartedOrResumed = true))
        assertFalse(shouldPopBackStackSafely(ROUTE_PAYMENT_QUICK, hasPreviousEntry = false, isStartedOrResumed = true))
        assertFalse(shouldPopBackStackSafely(ROUTE_PAYMENT_QUICK, hasPreviousEntry = true, isStartedOrResumed = false))
        assertFalse(shouldPopToShellSafely(ROUTE_PAYMENT_QUICK, isStartedOrResumed = false))

        // Valid secondary routes can pop safely when started/resumed
        assertTrue(shouldPopBackStackSafely(ROUTE_NEW_ORDER, hasPreviousEntry = true, isStartedOrResumed = true))
        assertTrue(shouldPopBackStackSafely(ROUTE_PAYMENT_QUICK, hasPreviousEntry = true, isStartedOrResumed = true))
        assertTrue(shouldPopBackStackSafely(ROUTE_PAYMENT, hasPreviousEntry = true, isStartedOrResumed = true))
        assertTrue(shouldPopToShellSafely(ROUTE_PAYMENT_QUICK, isStartedOrResumed = true))
        assertTrue(shouldPopToShellSafely(ROUTE_PAYMENT, isStartedOrResumed = true))
    }

    @Test
    fun `NAV-TABS bottom tab slide directionality is consistent across Home Orders Sales Settings`() {
        // Home(0) -> Orders(1) -> Sales(2) -> Settings(3) slides forward (+1)
        assertEquals(1, computeTabSlideDirection(0, 1))
        assertEquals(1, computeTabSlideDirection(0, 3))
        assertEquals(1, computeTabSlideDirection(1, 2))
        // Settings(3) -> Home(0), Sales(2) -> Orders(1) slides backward (-1)
        assertEquals(-1, computeTabSlideDirection(3, 0))
        assertEquals(-1, computeTabSlideDirection(2, 1))
    }

    @Test
    fun `MENU-IMPORT one-by-one insertion updates optimistic duplicate flags before batch commit`() {
        val existingItems = listOf(
            MenuItem(id = "m1", categoryId = "c1", name = "Masala Dosa", pricePaise = 8000L)
        )
        val pasted = """
            Chicken 65 | 180
            chicken  65 | 190
            Masala Dosa | 85
            Chiku Shake | 60
            Invalid Dish | NaN
        """.trimIndent()

        val initial = MenuImportParser.parseAndValidate(pasted, existingItems)
        assertEquals(5, initial.rows.size)
        assertTrue(initial.rows[0].isReadyClean)
        assertTrue(initial.rows[1].isDuplicateInBatch)
        assertTrue(initial.rows[2].isDuplicateExisting)
        assertTrue(initial.rows[3].isReadyClean)
        assertFalse(initial.rows[4].isValidPrice)

        // User inserts Row 0 ("Chicken 65") one-by-one
        val row0 = initial.rows[0]
        val insertedOne = ImportMenuBatchItem(row0.sanitizedName, row0.parsedPricePaise!!)
        assertEquals("Chicken 65", insertedOne.name)
        assertEquals(18000L, insertedOne.pricePaise)

        // Optimistically add "Chicken 65" to existing and revalidate remaining rows
        val updatedExisting = existingItems + MenuItem(
            id = "opt_0",
            categoryId = "",
            name = insertedOne.name,
            pricePaise = insertedOne.pricePaise
        )
        val afterOneInsert = MenuImportParser.revalidateRows(
            rows = initial.rows.drop(1),
            existingItems = updatedExisting
        )
        assertEquals(4, afterOneInsert.size)
        // Row "chicken  65" is now flagged as duplicate against existing menu too!
        assertTrue(afterOneInsert[0].isDuplicateExisting)
        assertTrue(afterOneInsert[1].isDuplicateExisting)
        assertTrue(afterOneInsert[2].isReadyClean) // Chiku Shake still clean

        // Remove all duplicates -> leaves Chiku Shake (clean) + Invalid Dish (kept visible in preview!)
        val noDups = MenuImportParser.revalidateRows(
            rows = afterOneInsert.filterNot { it.hasDuplicateFlag },
            existingItems = updatedExisting
        )
        assertEquals(2, noDups.size)
        assertEquals("Chiku Shake", noDups[0].name)
        assertTrue(noDups[0].isReadyClean)
        assertEquals("Invalid Dish", noDups[1].name)
        assertFalse(noDups[1].isValidPrice)

        // Batch confirm exports only ready clean items
        val batch = noDups.filter { it.isReadyToImport }.map {
            ImportMenuBatchItem(it.sanitizedName, it.parsedPricePaise!!)
        }
        assertEquals(listOf(ImportMenuBatchItem("Chiku Shake", 6000L)), batch)
    }

    @Test
    fun `PAYMENT-UPI dynamic UPI validation and exact rupee amount formatting cover edited bill overrides`() {
        assertTrue(QrCodeUtils.isValidUpiId("shanthi.cafe@okicici"))
        assertFalse(QrCodeUtils.isValidUpiId("not_a_upi_id"))
        assertFalse(QrCodeUtils.isValidUpiId("bad@x"))

        assertEquals("260.00", QrCodeUtils.formatUpiAmount(26000L))
        assertEquals("140.50", QrCodeUtils.formatUpiAmount(14050L))
        assertEquals("0.01", QrCodeUtils.formatUpiAmount(1L))
        assertEquals("999999.99", QrCodeUtils.formatUpiAmount(99_999_999L))
        assertEquals("999999.99", QrCodeUtils.formatUpiAmount(150_000_000L))

        val editedPaise = BusinessDayUtils.parseEditableBillRupeesToPaise("140.5")
        assertNotNull(editedPaise)
        assertEquals("140.50", QrCodeUtils.formatUpiAmount(editedPaise!!))
    }

    @Test
    fun `ROLLOVER-ANALYTICS midnight and 2AM cutoff bucket late-night quick orders and exclude cancelled orders`() {
        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            val profile = RestaurantProfile(userId = "u1", businessDayEndMinutes = 120L) // 2:00 AM cutoff
            // 2026-06-11 01:15 UTC -> belongs to business day 2026-06-10
            val millis = 1781140500000L
            assertEquals("2026-06-10", BusinessDayUtils.computeBusinessDate(millis, 120))

            val quickPaid = RestaurantOrder(
                id = "q1",
                orderType = OrderType.TAKEAWAY.name,
                status = OrderStatus.COMPLETED.name,
                paymentMethod = PaymentMethod.UPI.name,
                businessDate = "2026-06-10",
                lines = listOf(OrderLine("i1", "Dosa", "c1", "Tiffin", 8000L, 2L)),
                totalPaise = 15000L // discounted final bill ₹150 instead of ₹160
            )
            val voided = RestaurantOrder(
                id = "q2",
                orderType = OrderType.TAKEAWAY.name,
                status = OrderStatus.CANCELLED.name,
                paymentMethod = PaymentMethod.CASH.name,
                businessDate = "2026-06-10",
                totalPaise = 50000L
            )
            val snapshot = RestaurantSnapshot(
                profile = profile,
                categories = emptyList(),
                items = emptyList(),
                tables = emptyList(),
                orders = listOf(quickPaid, voided)
            )

            assertEquals(1, snapshot.completedOrders.size)
            assertEquals(15000L, snapshot.completedOrders.sumOf { it.totalPaise })
            assertEquals(1, snapshot.cancelledOrders.size)
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun `SECURITY pin lockout, sanitizer bounds, and PBKDF2 hashing hold cleanly`() {
        val hash = PinSecurity.hashPin("4829")
        assertTrue(PinSecurity.verifyPin("4829", hash))
        assertFalse(PinSecurity.verifyPin("0000", hash))
        assertNull(InputSanitizer.sanitizeText("\u0000  Hello\nWorld  ", 20).takeIf { it.contains('\n') })

        // Verify PinAttemptLimiter tracks failed tries and resets on unlock
        var clockMs = 1_000L
        val limiter = PinAttemptLimiter(elapsedRealtimeMs = { clockMs })
        assertFalse(limiter.isLockedOut())
        assertEquals(0, limiter.remainingCooldownSeconds())
        repeat(5) { limiter.recordFailure() }
        assertTrue(limiter.isLockedOut())
        assertEquals(30, limiter.remainingCooldownSeconds())
        limiter.reset()
        assertFalse(limiter.isLockedOut())
        assertEquals(0, limiter.remainingCooldownSeconds())

        // Verify all 3 languages return non-empty Quick Checkout & Import strings
        val quickDraft = QuickCheckoutDraft(
            lines = listOf(OrderLine("i1", "Chai", "c1", "Drinks", 3000L, 1L)),
            customerName = InputSanitizer.sanitizeText("Counter Guest", 30)
        )
        assertNotNull(quickDraft)
        AppLanguage.entries.forEach { lang ->
            assertFalse(AppStrings.get(lang).done.isBlank())
        }
    }
}
