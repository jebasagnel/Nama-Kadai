package com.example

import com.example.data.model.DiningTable
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.security.AuthSessionCoordinator
import com.example.security.PinSecurity
import com.example.security.SettingsSessionManager
import com.example.ui.RestaurantSnapshot
import com.example.util.BusinessDayUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthAndSessionTest {

    @Before
    fun setUp() {
        AuthSessionCoordinator.resetForTest()
    }

    @Test
    fun `AUTH-01 to AUTH-04 monotonic 15-minute settings window tracks remaining time without extending on activity`() {
        var elapsedMs = 10_000L
        val manager = SettingsSessionManager(clockMs = { elapsedMs })
        val uidA = "firebase-uid-A"

        // Initially unauthorized
        assertFalse(manager.isAuthorized(uidA))
        assertEquals(0L, manager.remainingMillis(uidA))

        // Grant access at t = 10s
        manager.grant(uidA)
        assertTrue(manager.isAuthorized(uidA))
        assertEquals(15L * 60L * 1000L, manager.remainingMillis(uidA))

        // Navigate away & return after 5 minutes (simulates tab switch or backgrounding/Chrome switch)
        elapsedMs += 5L * 60L * 1000L
        assertTrue(manager.isAuthorized(uidA))
        // Remaining time must strictly decrease (no timer reset/extension on check)
        assertEquals(10L * 60L * 1000L, manager.remainingMillis(uidA))

        // 14m 59.999s -> still authorized with 1ms left
        elapsedMs = 10_000L + (15L * 60L * 1000L) - 1L
        assertTrue(manager.isAuthorized(uidA))
        assertEquals(1L, manager.remainingMillis(uidA))

        // Exact 15m -> invalidated
        elapsedMs = 10_000L + (15L * 60L * 1000L)
        assertFalse(manager.isAuthorized(uidA))
        assertEquals(0L, manager.remainingMillis(uidA))
    }

    @Test
    fun `AUTH-05 device sleep or elapsed jump beyond 15m expires authorization immediately`() {
        var elapsedMs = 5_000L
        val manager = SettingsSessionManager(clockMs = { elapsedMs })
        val uidA = "firebase-uid-A"

        manager.grant(uidA)
        assertTrue(manager.isAuthorized(uidA))

        // Device sleeps 20 minutes
        elapsedMs += 20L * 60L * 1000L
        assertFalse(manager.isAuthorized(uidA))
        assertEquals(0L, manager.remainingMillis(uidA))
    }

    @Test
    fun `AUTH-06 negative elapsed clock skew safely invalidates settings session`() {
        var elapsedMs = 50_000L
        val manager = SettingsSessionManager(clockMs = { elapsedMs })
        val uidA = "firebase-uid-A"

        manager.grant(uidA)
        assertTrue(manager.isAuthorized(uidA))

        elapsedMs = 40_000L
        assertFalse(manager.isAuthorized(uidA))
        assertEquals(0L, manager.remainingMillis(uidA))
    }

    @Test
    fun `AUTH-07 to AUTH-10 settings authorization is strictly bound to Firebase UID and rejects cross-account reuse`() {
        var elapsedMs = 1_000L
        val manager = SettingsSessionManager(clockMs = { elapsedMs })
        val uidA = "uid-account-A"
        val uidB = "uid-account-B"

        manager.grant(uidA)
        assertTrue(manager.isAuthorized(uidA))
        assertFalse(manager.isAuthorized(uidB))
        // Checking a different UID must purge the stale session
        assertFalse(manager.isAuthorized(uidA))

        // Account switch event via auth listener clears prior authorization
        manager.grant(uidA)
        assertTrue(manager.isAuthorized(uidA))
        manager.onAuthUidChanged(uidB)
        assertFalse(manager.isAuthorized(uidA))
        assertFalse(manager.isAuthorized(uidB))

        // Auth loss (uid == null) clears prior authorization
        manager.grant(uidB)
        assertTrue(manager.isAuthorized(uidB))
        manager.onAuthUidChanged(null)
        assertFalse(manager.isAuthorized(uidB))
    }

    @Test
    fun `AUTH-11 to AUTH-13 explicit logout disables auto-login and forces fresh settings unlock on same-account re-login`() {
        var elapsedMs = 2_000L
        val manager = SettingsSessionManager(clockMs = { elapsedMs })
        val uidA = "uid-same-gmail"

        manager.grant(uidA)
        assertTrue(manager.isAuthorized(uidA))

        // Explicit logout: coordinates interactive login gate + clears settings session
        AuthSessionCoordinator.markExplicitLogout()
        manager.invalidate()
        assertTrue(AuthSessionCoordinator.shouldSkipAutoSignIn())
        assertFalse(manager.isAuthorized(uidA))

        // User re-logs in interactively with same UID A
        AuthSessionCoordinator.onInteractiveSignInSucceeded()
        assertFalse(AuthSessionCoordinator.shouldSkipAutoSignIn())
        manager.onAuthUidChanged(uidA)

        // Same UID must NOT inherit old Settings session after logout
        assertFalse(manager.isAuthorized(uidA))
    }

    @Test
    fun `AUTH-14 to AUTH-18 PBKDF2 passcode hashing uses unique salts, fits Firestore rule limit, and upgrades legacy hashes`() {
        assertFalse(PinSecurity.isValidPinFormat(""))
        assertFalse(PinSecurity.isValidPinFormat("123"))
        assertFalse(PinSecurity.isValidPinFormat(" 1234"))
        assertFalse(PinSecurity.isValidPinFormat("1234 "))
        assertFalse(PinSecurity.isValidPinFormat("123456789012345678901"))
        assertTrue(PinSecurity.isValidPinFormat("1234"))
        assertTrue(PinSecurity.isValidPinFormat("kadai@2026"))

        val hash1 = PinSecurity.hashPin("4321")
        val hash2 = PinSecurity.hashPin("4321")
        assertTrue(hash1.startsWith("v2:100000:"))
        assertTrue("Hash length ${hash1.length} must fit firestore.rules <= 128", hash1.length <= 128)
        assertNotEquals("Each salt must produce a unique hash", hash1, hash2)
        assertTrue(PinSecurity.verifyPin("4321", hash1))
        assertTrue(PinSecurity.verifyPin("4321", hash2))
        assertFalse(PinSecurity.verifyPin("9999", hash1))
        assertFalse(PinSecurity.verifyPin("", hash1))
        assertFalse(PinSecurity.needsUpgrade(hash1))

        // Legacy unsalted SHA-256 hash still verifies and flags for silent upgrade
        val legacyHash = PinSecurity.legacySha256Hex("7890")
        assertTrue(PinSecurity.verifyPin("7890", legacyHash))
        assertFalse(PinSecurity.verifyPin("0000", legacyHash))
        assertTrue(PinSecurity.needsUpgrade(legacyHash))
    }

    @Test
    fun `BusinessDayUtils and RestaurantSnapshot seat & total computations remain exact`() {
        val t1 = DiningTable(id = "t1", name = "Table 1", totalSeats = 4, occupiedSeats = 0)
        val t2 = DiningTable(id = "t2", name = "Table 2", totalSeats = 6, occupiedSeats = 0)
        val line1 = OrderLine(
            itemId = "i1",
            itemName = "Masala Dosa",
            categoryId = "c1",
            categoryName = "Tiffin",
            unitPricePaise = 8000L,
            quantity = 2L
        )
        val line2 = OrderLine(
            itemId = "i2",
            itemName = "Filter Coffee",
            categoryId = "c2",
            categoryName = "Beverages",
            unitPricePaise = 3000L,
            quantity = 3L
        )
        assertEquals(16000L, line1.lineTotalPaise)
        assertEquals(9000L, line2.lineTotalPaise)

        val activeDineIn = RestaurantOrder(
            id = "o1",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = "t1",
            tableName = "Table 1",
            peopleCount = 2L,
            businessDate = "2026-12-01",
            lines = listOf(line1, line2),
            totalPaise = 25000L
        )
        val completedTakeaway = RestaurantOrder(
            id = "o2",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.COMPLETED.name,
            takeawayCode = "T-001",
            takeawayNumber = 1L,
            businessDate = "2026-12-01",
            paymentMethod = PaymentMethod.UPI.name,
            lines = listOf(line1),
            totalPaise = 16000L
        )
        val snapshot = RestaurantSnapshot(
            profile = RestaurantProfile(userId = "u1", ownerName = "Owner", restaurantName = "Cafe"),
            categories = emptyList(),
            items = emptyList(),
            tables = listOf(t1, t2),
            orders = listOf(activeDineIn, completedTakeaway)
        )

        assertEquals(10, snapshot.totalSeats)
        assertEquals(2, snapshot.occupiedSeats)
        assertEquals(8, snapshot.freeSeats)
        assertEquals(2, snapshot.freeSeatsForTable(t1))
        assertEquals(6, snapshot.freeSeatsForTable(t2))
        assertEquals(2L, snapshot.nextTakeawayNumber("2026-12-01"))
        assertEquals("₹250", BusinessDayUtils.formatRupees(25000L))
        assertEquals(12550L, BusinessDayUtils.parseRupeesToPaise("125.50"))
    }
}
