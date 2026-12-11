package com.example

import android.content.SharedPreferences
import com.example.data.firebase.AccountScopeTracker
import com.example.data.firebase.SyncFreshnessPolicy
import com.example.data.firebase.SyncTrigger
import com.example.data.model.AppLanguage
import com.example.data.model.DiningTable
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.model.TableSeatAllocation
import com.example.data.model.buildCombinedTableName
import com.example.data.model.mergeSeatAllocations
import com.example.i18n.AppStrings
import com.example.security.AuthSessionCoordinator
import com.example.security.PinSecurity
import com.example.security.SessionGateViewModel
import com.example.security.SettingsSessionManager
import com.example.ui.RestaurantSnapshot
import com.example.ui.auth.isMatchingGoogleEmail
import com.example.ui.components.ItemEditorFormState
import com.example.ui.components.ItemNameError
import com.example.ui.navigation.TopTab
import com.example.ui.navigation.computeTabSlideDirection
import com.example.util.BusinessDayUtils
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
        assertFalse(snapshot.isProfileFromCache)
        assertFalse(snapshot.hasPendingWrites)

        val pendingSnapshot = snapshot.copy(isProfileFromCache = true, hasPendingWrites = true)
        assertTrue(pendingSnapshot.isProfileFromCache)
        assertTrue(pendingSnapshot.hasPendingWrites)
    }

    @Test
    fun `ISOLATION-01 to ISOLATION-03 AccountScopeTracker preserves same-UID offline cache and resets cross-UID switches`() {
        val prefs = InMemorySharedPreferences()
        val tracker = AccountScopeTracker(prefs)

        // Fresh install: no cache wipe needed before User A logs in
        assertFalse(tracker.needsCacheResetForUser("uid-A"))
        tracker.setLastActiveUid("uid-A")
        assertEquals("uid-A", tracker.getLastActiveUid())

        // Same User A reopens app (even offline): must keep local SQLite cache & pending queue
        assertFalse(tracker.needsCacheResetForUser("uid-A"))

        // If User B somehow enters without clean logout cache clear -> MUST reset cache first
        assertTrue(tracker.needsCacheResetForUser("uid-B"))

        // Clean logout clears lastActiveUid; subsequent User B login starts clean
        tracker.setLastActiveUid(null)
        assertEquals(null, tracker.getLastActiveUid())
        assertFalse(tracker.needsCacheResetForUser("uid-B"))
        tracker.setLastActiveUid("uid-B")
        assertEquals("uid-B", tracker.getLastActiveUid())

        // Logout with unsynced offline mutations triggers user confirmation guard
        assertTrue(tracker.shouldWarnBeforeLogout(hasPendingWrites = true))
        assertFalse(tracker.shouldWarnBeforeLogout(hasPendingWrites = false))
    }

    @Test
    fun `SYNC-01 to SYNC-04 SyncFreshnessPolicy auto-verifies on open & reconnect while skipping redundant foreground resumes`() {
        var nowMs = 10_000L
        val policy = SyncFreshnessPolicy(clockMs = { nowMs }, cooldownMs = 5L * 60L * 1000L)

        // App opens offline: skipped cleanly and stays dirty
        assertFalse(policy.tryBegin(SyncTrigger.APP_OPEN, isOnline = false))

        // App reconnects to internet -> triggers auto-sync
        assertTrue(policy.tryBegin(SyncTrigger.NETWORK_RECONNECT, isOnline = true))
        // Concurrent resume while in-flight is skipped
        assertFalse(policy.tryBegin(SyncTrigger.FOREGROUND_RESUME, isOnline = true))
        policy.finish(success = true)

        // Rapid background/foreground resume within cooldown when already synced -> skipped (no redundant call)
        nowMs += 30_000L
        assertFalse(policy.tryBegin(SyncTrigger.FOREGROUND_RESUME, isOnline = true, hasLocalPendingOrCached = false))

        // Pending offline writes or cached-only profile still forces verification when online
        assertTrue(policy.tryBegin(SyncTrigger.FOREGROUND_RESUME, isOnline = true, hasLocalPendingOrCached = true))
        policy.finish(success = true)

        // After 5-minute cooldown expires, foreground resume refreshes automatically
        nowMs += 5L * 60L * 1000L
        assertTrue(policy.tryBegin(SyncTrigger.FOREGROUND_RESUME, isOnline = true))
        policy.finish(success = true)

        // Manual fallback button always runs even immediately after a successful sync
        assertTrue(policy.tryBegin(SyncTrigger.MANUAL, isOnline = true))
        policy.finish(success = true)
    }

    @Test
    fun `MERGE-01 merged table allocations track per-table occupied seats and keep legacy single-table orders compatible`() {
        val t1 = DiningTable(id = "t1", name = "Table 1", totalSeats = 3, occupiedSeats = 0)
        val t3 = DiningTable(id = "t3", name = "Table 3", totalSeats = 4, occupiedSeats = 0)
        val t4 = DiningTable(id = "t4", name = "Table 4", totalSeats = 4, occupiedSeats = 0)

        val mergedAllocs = mergeSeatAllocations(
            listOf(
                TableSeatAllocation("t1", "Table 1", 3L),
                TableSeatAllocation("t3", "Table 3", 2L),
                TableSeatAllocation("t4", "Table 4", 1L),
                TableSeatAllocation("t4", "Table 4", 0L)
            )
        )
        assertEquals(3, mergedAllocs.size)
        assertEquals("Table 1 + Table 3 + Table 4", buildCombinedTableName(mergedAllocs))

        val mergedOrder = RestaurantOrder(
            id = "ord_merged",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = "t1",
            tableName = buildCombinedTableName(mergedAllocs),
            peopleCount = 6L,
            seatAllocations = mergedAllocs,
            businessDate = "2026-12-01"
        )
        assertTrue(mergedOrder.isMergedTableOrder)
        assertEquals("Table 1 (3) + Table 3 (2) + Table 4 (1)", mergedOrder.formattedTableDisplay())

        // Legacy single-table order without seatAllocations falls back seamlessly
        val legacySingle = RestaurantOrder(
            id = "ord_legacy",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = "t4",
            tableName = "Table 4",
            peopleCount = 1L,
            businessDate = "2026-12-01"
        )
        assertFalse(legacySingle.isMergedTableOrder)
        assertEquals(1, legacySingle.effectiveAllocations().size)
        assertEquals(1L, legacySingle.effectiveAllocations().first().seatsCount)

        val snapshot = RestaurantSnapshot(
            profile = RestaurantProfile(userId = "u1", ownerName = "Owner", restaurantName = "Cafe"),
            categories = emptyList(),
            items = emptyList(),
            tables = listOf(t1, t3, t4),
            orders = listOf(mergedOrder, legacySingle)
        )

        assertEquals(11, snapshot.totalSeats)
        assertEquals(7, snapshot.occupiedSeats)
        assertEquals(4, snapshot.freeSeats)
        assertEquals(0, snapshot.freeSeatsForTable(t1)) // 3 total - 3 merged
        assertEquals(2, snapshot.freeSeatsForTable(t3)) // 4 total - 2 merged
        assertEquals(2, snapshot.freeSeatsForTable(t4)) // 4 total - (1 merged + 1 legacy)
        assertEquals(2, snapshot.activeOrderLabelsForTable("t4").size)
        assertEquals(emptyMap<String, Int>(), snapshot.activeOrderLabelsForTable("t1"))
    }

    @Test
    fun `SESSION-GATE in-memory SessionGateViewModel starts locked on fresh launch and manages unlock and password reset prompt`() {
        val gate = SessionGateViewModel()
        assertFalse(gate.isSessionUnlocked.value)
        assertFalse(gate.pendingPasswordResetPrompt.value)

        gate.unlockSession()
        assertTrue(gate.isSessionUnlocked.value)
        assertFalse(gate.pendingPasswordResetPrompt.value)

        gate.lockSession()
        assertFalse(gate.isSessionUnlocked.value)
        assertFalse(gate.pendingPasswordResetPrompt.value)

        // Google Forgot password recovery unlocks and optionally schedules password reset prompt
        gate.unlockSession(promptPasswordReset = true)
        assertTrue(gate.isSessionUnlocked.value)
        assertTrue(gate.pendingPasswordResetPrompt.value)

        gate.dismissPasswordResetPrompt()
        assertFalse(gate.pendingPasswordResetPrompt.value)

        // Fresh ViewModel instance (simulating new process launch) always defaults to locked
        val freshLaunchGate = SessionGateViewModel()
        assertFalse(freshLaunchGate.isSessionUnlocked.value)
        assertFalse(freshLaunchGate.pendingPasswordResetPrompt.value)
    }

    @Test
    fun `SESSION-UNLOCK Google account verification enforces signed-in Gmail match`() {
        assertTrue(isMatchingGoogleEmail("owner@gmail.com", "Owner@Gmail.com "))
        assertFalse(isMatchingGoogleEmail("owner@gmail.com", "other@gmail.com"))
        assertFalse(isMatchingGoogleEmail("owner@gmail.com", ""))
        assertFalse(isMatchingGoogleEmail("owner@gmail.com", null))
    }

    @Test
    fun `SESSION-UNLOCK localized strings exist for English, Tanglish, and Hinglish`() {
        AppLanguage.entries.forEach { lang ->
            val strings = AppStrings.get(lang)
            assertTrue(strings.unlockSessionSubtitle.isNotBlank())
            assertTrue(strings.enterPasswordLabel.isNotBlank())
            assertTrue(strings.enterPasswordOption.isNotBlank())
            assertTrue(strings.useFingerprintOption.isNotBlank())
            assertTrue(strings.forgotPasswordLink.isNotBlank())
            assertTrue(strings.switchAccountSignOut.isNotBlank())
            assertTrue(strings.deviceLockPromptTitle.isNotBlank())
            assertTrue(strings.deviceLockUnavailableMsg.isNotBlank())
            assertTrue(strings.wrongGoogleAccountError.isNotBlank())
            assertTrue(strings.resetAppPasswordPromptTitle.isNotBlank())
        }
    }

    @Test
    fun `ITEM-FORM premature validation errors stay hidden until field interaction or attemptedSave`() {
        val categories = listOf(MenuCategory(id = "cat1", name = "Tiffin"))
        val existingItems = listOf(
            MenuItem(id = "item1", categoryId = "cat1", name = "Idli", pricePaise = 3000L)
        )

        // Initial Add form with empty fields must NOT display errors prematurely
        val initialAdd = ItemEditorFormState.initial(existingItem = null, categories = categories)
        assertFalse(initialAdd.attemptedSave)
        assertFalse(initialAdd.nameInteracted)
        assertFalse(initialAdd.priceInteracted)
        assertFalse(initialAdd.categoryInteracted)
        assertFalse(initialAdd.shouldShowNameError(existingItems, null))
        assertFalse(initialAdd.shouldShowPriceError())
        assertFalse(initialAdd.shouldShowCategoryError())
        assertFalse(initialAdd.isFormValid(existingItems, null))

        // Interacting with name as duplicate shows only name error, price error stays hidden
        val dupNameState = initialAdd.copy(name = "Idli", nameInteracted = true)
        assertTrue(dupNameState.shouldShowNameError(existingItems, null))
        assertEquals(ItemNameError.DUPLICATE, dupNameState.nameErrorType(existingItems, null))
        assertFalse(dupNameState.shouldShowPriceError())

        // Tapping Save reveals all invalid fields (attemptedSave == true)
        val attemptedEmpty = initialAdd.withAttemptedSave()
        assertTrue(attemptedEmpty.attemptedSave)
        assertTrue(attemptedEmpty.shouldShowNameError(existingItems, null))
        assertEquals(ItemNameError.REQUIRED_OR_TOO_LONG, attemptedEmpty.nameErrorType(existingItems, null))
        assertTrue(attemptedEmpty.shouldShowPriceError())
        assertFalse(attemptedEmpty.shouldShowCategoryError()) // cat1 was pre-selected

        // Empty categories only show category error after interaction or attemptedSave
        val noCatInitial = ItemEditorFormState.initial(existingItem = null, categories = emptyList())
        assertFalse(noCatInitial.shouldShowCategoryError())
        assertTrue(noCatInitial.withAttemptedSave().shouldShowCategoryError())

        // Valid input passes validation and resets flags cleanly
        val validState = initialAdd.copy(
            name = "Pongal",
            priceText = "65",
            nameInteracted = true,
            priceInteracted = true
        ).withAttemptedSave()
        assertTrue(validState.isFormValid(existingItems, null))
        assertEquals(6500L, validState.parsedPaise)

        val reset = validState.resetValidationFlags()
        assertFalse(reset.attemptedSave)
        assertFalse(reset.nameInteracted)
        assertFalse(reset.priceInteracted)
        assertFalse(reset.categoryInteracted)
    }

    @Test
    fun `STALE-ORDER BusinessDayUtils detects active orders past business-day cutoff with createdAt fallback`() {
        val profile = RestaurantProfile(
            userId = "u1",
            ownerName = "Owner",
            restaurantName = "Cafe",
            businessDayEndMinutes = 120L // 2:00 AM cutoff
        )
        val currentBizDate = "2026-12-03"

        // Same business date active order -> NOT stale
        val todayOrder = RestaurantOrder(
            id = "o_today",
            status = OrderStatus.ORDERED.name,
            businessDate = "2026-12-03"
        )
        assertEquals("2026-12-03", BusinessDayUtils.effectiveOrderBusinessDate(todayOrder, profile))
        assertFalse(BusinessDayUtils.isOrderPastBusinessDayCutoff(todayOrder, profile, currentBizDate))

        // Prior business date active order -> stale
        val yesterdayOrder = RestaurantOrder(
            id = "o_yesterday",
            status = OrderStatus.ORDERED.name,
            businessDate = "2026-12-02"
        )
        assertTrue(BusinessDayUtils.isOrderPastBusinessDayCutoff(yesterdayOrder, profile, currentBizDate))

        // Completed or cancelled prior business date order -> NOT stale
        val completedYesterday = yesterdayOrder.copy(id = "o_done", status = OrderStatus.COMPLETED.name)
        val cancelledYesterday = yesterdayOrder.copy(id = "o_cancel", status = OrderStatus.CANCELLED.name)
        assertFalse(BusinessDayUtils.isOrderPastBusinessDayCutoff(completedYesterday, profile, currentBizDate))
        assertFalse(BusinessDayUtils.isOrderPastBusinessDayCutoff(cancelledYesterday, profile, currentBizDate))

        // Blank businessDate falls back to createdAt shifted by businessDayEndMinutes (1:00 AM on Dec 3 -> Dec 2 business day)
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val oneAmDec3 = formatter.parse("2026-12-03 01:00") ?: Date()
        val earlyMorningOrder = RestaurantOrder(
            id = "o_early",
            status = OrderStatus.ORDERED.name,
            businessDate = "",
            createdAt = Timestamp(oneAmDec3)
        )
        assertEquals("2026-12-02", BusinessDayUtils.effectiveOrderBusinessDate(earlyMorningOrder, profile))
        assertTrue(BusinessDayUtils.isOrderPastBusinessDayCutoff(earlyMorningOrder, profile, currentBizDate))

        // 3:00 AM on Dec 3 with 2:00 AM cutoff belongs to 2026-12-03 business day -> NOT stale
        val threeAmDec3 = formatter.parse("2026-12-03 03:00") ?: Date()
        val afterCutoffOrder = RestaurantOrder(
            id = "o_after",
            status = OrderStatus.ORDERED.name,
            businessDate = "",
            createdAt = Timestamp(threeAmDec3)
        )
        assertEquals("2026-12-03", BusinessDayUtils.effectiveOrderBusinessDate(afterCutoffOrder, profile))
        assertFalse(BusinessDayUtils.isOrderPastBusinessDayCutoff(afterCutoffOrder, profile, currentBizDate))
    }

    @Test
    fun `NAV-TABS TopTab order and directional slide calculation match left-to-right navigation`() {
        assertEquals(0, TopTab.HOME.ordinal)
        assertEquals(1, TopTab.ORDERS.ordinal)
        assertEquals(2, TopTab.SALES.ordinal)
        assertEquals(3, TopTab.SETTINGS.ordinal)

        // Forward navigation: targetIndex > currentIndex -> +1
        assertEquals(1, computeTabSlideDirection(TopTab.HOME.ordinal, TopTab.ORDERS.ordinal))
        assertEquals(1, computeTabSlideDirection(TopTab.HOME.ordinal, TopTab.SETTINGS.ordinal))
        assertEquals(1, computeTabSlideDirection(TopTab.SALES.ordinal, TopTab.SETTINGS.ordinal))

        // Reverse navigation: targetIndex < currentIndex -> -1
        assertEquals(-1, computeTabSlideDirection(TopTab.SETTINGS.ordinal, TopTab.SALES.ordinal))
        assertEquals(-1, computeTabSlideDirection(TopTab.SETTINGS.ordinal, TopTab.HOME.ordinal))
        assertEquals(-1, computeTabSlideDirection(TopTab.ORDERS.ordinal, TopTab.HOME.ordinal))
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val map = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = map.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (map[key] as? String) ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
        override fun getInt(key: String?, defValue: Int): Int = (map[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (map[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (map[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (map[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = linkedMapOf<String, Any?>()
            private val removals = mutableSetOf<String>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply {
                if (key != null) {
                    removals.remove(key)
                    pending[key] = value
                }
            }

            override fun putStringSet(key: String?, values: MutableSet<String>?) = this
            override fun putInt(key: String?, value: Int) = this
            override fun putLong(key: String?, value: Long) = this
            override fun putFloat(key: String?, value: Float) = this
            override fun putBoolean(key: String?, value: Boolean) = this

            override fun remove(key: String?) = apply {
                if (key != null) {
                    pending.remove(key)
                    removals.add(key)
                }
            }

            override fun clear() = apply { clearAll = true }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) map.clear()
                removals.forEach { map.remove(it) }
                map.putAll(pending)
            }
        }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    }
}
