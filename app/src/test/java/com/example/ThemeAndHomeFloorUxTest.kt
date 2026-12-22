package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.local.OngoingOrderDraft
import com.example.data.model.AppLanguage
import com.example.data.model.DiningTable
import com.example.data.model.LinkedSeat
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.data.preferences.AppThemeController
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.ThemePrefs
import com.example.i18n.AppStrings
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.SegmentedTabOption
import com.example.ui.components.clampSelectedSegmentIndex
import com.example.ui.components.resolveDockTabIndex
import com.example.ui.home.computeFloorTileSummary
import com.example.ui.home.shouldPromptSwitchTableDraft
import com.example.ui.orders.NewOrderBackAction
import com.example.ui.orders.resolveDirectTablePreselect
import com.example.ui.orders.resolveNewOrderBackAction
import com.example.ui.theme.DarkKadaiColors
import com.example.ui.theme.LightKadaiColors
import com.example.widget.KadaiWidgetPalette
import com.google.firebase.Timestamp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ThemeAndHomeFloorUxTest {

    private class FakeThemePrefs(
        private var stored: AppThemeMode = AppThemeMode.LIGHT
    ) : ThemePrefs {
        override fun getThemeMode(): AppThemeMode = stored
        override fun setThemeMode(mode: AppThemeMode) {
            stored = mode
        }
    }

    @Before
    fun setUp() {
        AppThemeController.resetForTest()
    }

    @After
    fun tearDown() {
        AppThemeController.resetForTest()
    }

    // --- 1. Neutral Obsidian Dark Theme ---

    @Test
    fun themeModeStorageDefaultsToLightAndRoundTripsAllModes() {
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorage(null))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorage(""))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorage("unknown"))
        AppThemeMode.entries.forEach { mode ->
            assertEquals(mode, AppThemeMode.fromStorage(mode.storageValue))
        }
    }

    @Test
    fun appThemeControllerLoadsDefaultsAndPersistsChanges() {
        val prefs = FakeThemePrefs()
        AppThemeController.ensureLoaded(prefs)
        assertEquals(AppThemeMode.LIGHT, AppThemeController.themeMode.value)

        AppThemeController.setThemeMode(prefs, AppThemeMode.DARK)
        assertEquals(AppThemeMode.DARK, AppThemeController.themeMode.value)
        assertEquals(AppThemeMode.DARK, prefs.getThemeMode())

        AppThemeController.resetForTest(AppThemeMode.LIGHT)
        AppThemeController.ensureLoaded(prefs)
        assertEquals(AppThemeMode.DARK, AppThemeController.themeMode.value)

        AppThemeController.setThemeMode(prefs, AppThemeMode.SYSTEM)
        assertEquals(AppThemeMode.SYSTEM, prefs.getThemeMode())
    }

    @Test
    fun obsidianDarkAndLightKadaiPalettesMatchWidgetNightTokensAndContrastTargets() {
        assertFalse(LightKadaiColors.isDark)
        assertTrue(DarkKadaiColors.isDark)

        assertEquals(Color(0xFF0E0F11), DarkKadaiColors.kolamWhite)
        assertEquals(Color(0xFF17191C), DarkKadaiColors.surfaceWhite)
        assertEquals(Color(0xFF202327), DarkKadaiColors.surfaceMuted)
        assertEquals(Color(0xFF2C3036), DarkKadaiColors.steel)
        assertEquals(Color(0xFF47B07B), DarkKadaiColors.bananaLeaf)
        assertEquals(Color(0xFF153325), DarkKadaiColors.bananaLeafSoft)
        assertEquals(Color(0xFF194B32), DarkKadaiColors.bananaLeafHeader)
        assertEquals(Color(0xFF0A2416), DarkKadaiColors.onBananaLeaf)
        assertEquals(Color(0xFFF4BD3E), DarkKadaiColors.turmeric)
        assertEquals(Color(0xFF332910), DarkKadaiColors.turmericSoft)
        assertEquals(Color(0xFF141517), DarkKadaiColors.onTurmeric)
        assertEquals(Color(0xFFF4F5F7), DarkKadaiColors.filterCoffee)
        assertEquals(Color(0xFF9CA3AF), DarkKadaiColors.filterCoffeeMuted)

        // Ensure Glance widget night palette stays in full visual parity with Obsidian Dark
        assertEquals(DarkKadaiColors.kolamWhite, KadaiWidgetPalette.KolamWhiteNight)
        assertEquals(DarkKadaiColors.surfaceWhite, KadaiWidgetPalette.SurfaceWhiteNight)
        assertEquals(DarkKadaiColors.surfaceMuted, KadaiWidgetPalette.SurfaceMutedNight)
        assertEquals(DarkKadaiColors.steel, KadaiWidgetPalette.SteelNight)
        assertEquals(DarkKadaiColors.bananaLeaf, KadaiWidgetPalette.BananaLeafNight)
        assertEquals(DarkKadaiColors.bananaLeafSoft, KadaiWidgetPalette.BananaLeafSoftNight)
        assertEquals(DarkKadaiColors.turmeric, KadaiWidgetPalette.TurmericNight)
        assertEquals(DarkKadaiColors.turmericSoft, KadaiWidgetPalette.TurmericSoftNight)
        assertEquals(DarkKadaiColors.filterCoffee, KadaiWidgetPalette.FilterCoffeeNight)
        assertEquals(DarkKadaiColors.filterCoffeeMuted, KadaiWidgetPalette.FilterCoffeeMutedNight)

        // Ensure selector label reads "Dark" (not "Warm Dark") and light mode stays crisp white ink on green
        assertEquals("Dark", AppStrings.get(AppLanguage.ENGLISH).themeModeDark)
        assertTrue(DarkKadaiColors.onTurmeric != DarkKadaiColors.filterCoffee)
        assertEquals(Color.White, LightKadaiColors.onBananaLeaf)

        // Ensure floating dock sliding pill tab index resolution covers all 4 tabs cleanly
        assertEquals(0, resolveDockTabIndex(isHomeSelected = true, isOrdersSelected = false, isSalesSelected = false, isSettingsSelected = false))
        assertEquals(1, resolveDockTabIndex(isHomeSelected = false, isOrdersSelected = true, isSalesSelected = false, isSettingsSelected = false))
        assertEquals(2, resolveDockTabIndex(isHomeSelected = false, isOrdersSelected = false, isSalesSelected = true, isSettingsSelected = false))
        assertEquals(3, resolveDockTabIndex(isHomeSelected = false, isOrdersSelected = false, isSalesSelected = false, isSettingsSelected = true))
        assertEquals(-1, resolveDockTabIndex(isHomeSelected = false, isOrdersSelected = false, isSalesSelected = false, isSettingsSelected = false))
    }

    // --- 2. Home Floor Ergonomics ---

    @Test
    fun computeFloorTileSummaryHandlesFreeSingleMultipleAndLinkedOrders() {
        val now = 1_765_800_000_000L
        val eighteenMinsAgo = Timestamp((now - 18L * 60_000L) / 1000L, 0)
        val fiveMinsAgo = Timestamp((now - 5L * 60_000L) / 1000L, 0)
        val futureSkew = Timestamp((now + 120_000L) / 1000L, 0)

        val empty = computeFloorTileSummary("t_free", emptyList(), now)
        assertEquals(0, empty.activeBillsCount)
        assertEquals(0L, empty.combinedTotalPaise)
        assertNull(empty.elapsedMinutes)

        val orders = listOf(
            RestaurantOrder(
                id = "ord_1",
                orderType = OrderType.DINE_IN.name,
                status = OrderStatus.ORDERED.name,
                tableId = "t1",
                peopleCount = 2L,
                totalPaise = 42_000L,
                createdAt = eighteenMinsAgo
            ),
            RestaurantOrder(
                id = "ord_2",
                orderType = OrderType.DINE_IN.name,
                status = OrderStatus.ORDERED.name,
                tableId = "t1",
                peopleCount = 1L,
                totalPaise = 26_000L,
                createdAt = fiveMinsAgo
            ),
            RestaurantOrder(
                id = "ord_linked",
                orderType = OrderType.DINE_IN.name,
                status = OrderStatus.ORDERED.name,
                tableId = "t2",
                peopleCount = 3L,
                linkedSeats = listOf(LinkedSeat("t3", "Table 3", "t3:c0", "C1")),
                totalPaise = 55_000L,
                createdAt = futureSkew
            ),
            RestaurantOrder(
                id = "ord_takeaway",
                orderType = OrderType.TAKEAWAY.name,
                status = OrderStatus.ORDERED.name,
                tableId = "",
                totalPaise = 15_000L
            ),
            RestaurantOrder(
                id = "ord_completed",
                orderType = OrderType.DINE_IN.name,
                status = OrderStatus.COMPLETED.name,
                tableId = "t4",
                totalPaise = 30_000L
            )
        )

        val activeList = orders.filter { it.statusEnum == OrderStatus.ORDERED }
        val t1Summary = computeFloorTileSummary("t1", activeList, now)
        assertEquals(2, t1Summary.activeBillsCount)
        assertEquals(68_000L, t1Summary.combinedTotalPaise)
        assertEquals(18L, t1Summary.elapsedMinutes)

        val t3Summary = computeFloorTileSummary("t3", activeList, now)
        assertEquals(1, t3Summary.activeBillsCount)
        assertEquals(55_000L, t3Summary.combinedTotalPaise)
        assertEquals(0L, t3Summary.elapsedMinutes)

        val t4Summary = computeFloorTileSummary("t4", activeList, now)
        assertEquals(0, t4Summary.activeBillsCount)
    }

    @Test
    fun switchTableDraftPromptOnlyFiresForCartItemsOnDifferentContext() {
        assertFalse(shouldPromptSwitchTableDraft(null, "t1"))

        val emptyDraftOtherTable = OngoingOrderDraft(
            uid = "u1",
            step = 2,
            orderType = OrderType.DINE_IN,
            selectedTableId = "t2",
            itemQuantities = emptyMap()
        )
        assertFalse(shouldPromptSwitchTableDraft(emptyDraftOtherTable, "t1"))

        val sameTableCartDraft = OngoingOrderDraft(
            uid = "u1",
            step = 3,
            orderType = OrderType.DINE_IN,
            selectedTableId = "t1",
            itemQuantities = mapOf("dosa" to 2)
        )
        assertFalse(shouldPromptSwitchTableDraft(sameTableCartDraft, "t1"))

        val otherTableCartDraft = sameTableCartDraft.copy(selectedTableId = "t2")
        assertTrue(shouldPromptSwitchTableDraft(otherTableCartDraft, "t1"))

        val takeawayCartDraft = OngoingOrderDraft(
            uid = "u1",
            step = 3,
            orderType = OrderType.TAKEAWAY,
            itemQuantities = mapOf("chai" to 1)
        )
        assertTrue(shouldPromptSwitchTableDraft(takeawayCartDraft, "t1"))
    }

    // --- 3. Direct Floor Table-to-Seat Selection Shortcut ---

    @Test
    fun directTablePreselectOpensStep2SeatSelectionForChosenTable() {
        val tables = listOf(
            DiningTable(id = "t1", name = "Table 1", totalSeats = 4L),
            DiningTable(id = "t2", name = "Table 2", totalSeats = 2L)
        )
        val partialOrderOnT1 = RestaurantOrder(
            id = "o1",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = "t1",
            peopleCount = 2L
        )
        val fullOrderOnT2 = RestaurantOrder(
            id = "o2",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = "t2",
            peopleCount = 2L
        )
        val snapshot = RestaurantSnapshot(
            profile = null,
            categories = emptyList(),
            items = emptyList(),
            tables = tables,
            orders = listOf(partialOrderOnT1, fullOrderOnT2)
        )

        // Table Management off -> returns null (never alters Quick Mode)
        assertNull(resolveDirectTablePreselect("t1", tableManagementEnabled = false, tables = tables, snapshot = snapshot))
        // Blank or missing table -> returns null
        assertNull(resolveDirectTablePreselect("", tableManagementEnabled = true, tables = tables, snapshot = snapshot))
        assertNull(resolveDirectTablePreselect("t_missing", tableManagementEnabled = true, tables = tables, snapshot = snapshot))
        // Full table -> returns null
        assertNull(resolveDirectTablePreselect("t2", tableManagementEnabled = true, tables = tables, snapshot = snapshot))

        // Partially occupied or free Table 1 (chairs 0 & 1 taken) -> lands directly on Step 2 seat view with chair 2 preselected
        val result = resolveDirectTablePreselect("t1", tableManagementEnabled = true, tables = tables, snapshot = snapshot)
        assertNotNull(result)
        assertEquals(OrderType.DINE_IN, result!!.orderType)
        assertEquals("t1", result.selectedTable.id)
        assertEquals(setOf(2), result.selectedChairIndices)
        assertEquals(1, result.peopleCount)
        assertEquals(2, result.step)

        // Back from Step 2 returns to Step 1 (Order Type), and Step 3 returns to Step 2
        assertEquals(
            NewOrderBackAction.GO_TO_STEP_1,
            resolveNewOrderBackAction(step = 2, tableManagementEnabled = true, quickPayNowEnabled = true, hasCartItems = false)
        )
        assertEquals(
            NewOrderBackAction.GO_TO_STEP_2,
            resolveNewOrderBackAction(step = 3, tableManagementEnabled = true, quickPayNowEnabled = true, hasCartItems = false)
        )
        assertEquals(
            NewOrderBackAction.SHOW_DISCARD_DIALOG,
            resolveNewOrderBackAction(step = 3, tableManagementEnabled = true, quickPayNowEnabled = true, hasCartItems = true)
        )
    }

    // --- 4. Formatted Floor Labels ---

    @Test
    fun localizedFloorSummaryStringsFormatCleanly() {
        val en = AppStrings.get(AppLanguage.ENGLISH)
        assertEquals("₹420 · 18m", en.floorBillAndMinsShort.format("₹420", 18L))
        assertEquals("2 bills · ₹680", en.floorMultiBillsAndAmountShort.format(2, "₹680"))
        assertEquals("Table 1 · Tap Back to change seats", en.directTableSelectedSub.format("Table 1"))
    }

    // --- 5. Reusable Sliding Segmented Control Helpers ---

    @Test
    fun clampSelectedSegmentIndexAndTabOptionDefaultsBehaveSafely() {
        assertEquals(-1, clampSelectedSegmentIndex(selectedIndex = 0, optionCount = 0))
        assertEquals(-1, clampSelectedSegmentIndex(selectedIndex = -1, optionCount = 3))
        assertEquals(-1, clampSelectedSegmentIndex(selectedIndex = 3, optionCount = 3))
        assertEquals(0, clampSelectedSegmentIndex(selectedIndex = 0, optionCount = 3))
        assertEquals(2, clampSelectedSegmentIndex(selectedIndex = 2, optionCount = 3))
        assertEquals(3, clampSelectedSegmentIndex(selectedIndex = 3, optionCount = 4))

        val opt = SegmentedTabOption(label = "Cash", testTag = "pay_method_cash")
        assertNull(opt.icon)
        assertTrue(opt.enabled)
    }
}
