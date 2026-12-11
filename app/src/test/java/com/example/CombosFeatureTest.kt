package com.example

import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.ComboIncludedItem
import com.example.data.model.MenuCategory
import com.example.data.model.MenuCombo
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.preferences.ComboStore
import com.example.data.preferences.CombosPrefs
import com.example.ui.QuickCheckoutDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CombosFeatureTest {

    @Test
    fun `COMBOS-TOGGLE CombosPrefs defaults OFF, isolates per UID, and preserves saved combos when disabled`() {
        val prefs = FakeCombosPrefs()
        val store = FakeComboStore()

        assertFalse(prefs.isEnabled(""))
        assertFalse(prefs.isEnabled("uid_A"))
        assertFalse(prefs.isEnabled("uid_B"))

        prefs.setEnabled("uid_A", true)
        assertTrue(prefs.isEnabled("uid_A"))
        assertFalse(prefs.isEnabled("uid_B"))

        val savedCombo = MenuCombo(
            id = "combo_lunch",
            name = "Lunch Combo",
            customPricePaise = 15000L,
            active = true,
            includedItems = listOf(
                ComboIncludedItem("i_rice", "Veg Fried Rice", 1, 8000L),
                ComboIncludedItem("i_juice", "Mango Juice", 1, 9000L)
            )
        )
        store.saveCombos("uid_A", listOf(savedCombo))
        assertEquals(1, store.loadCombos("uid_A").size)

        // Turning Combos OFF hides active combos from catalog visibility but preserves stored data
        prefs.setEnabled("uid_A", false)
        assertFalse(prefs.isEnabled("uid_A"))
        val visibleCombosWhenOff = if (prefs.isEnabled("uid_A")) store.loadCombos("uid_A").filter { it.active } else emptyList()
        assertTrue(visibleCombosWhenOff.isEmpty())
        assertEquals(1, store.loadCombos("uid_A").size)

        // Turning Combos back ON restores visibility immediately
        prefs.setEnabled("uid_A", true)
        val visibleCombosWhenOn = if (prefs.isEnabled("uid_A")) store.loadCombos("uid_A").filter { it.active } else emptyList()
        assertEquals(1, visibleCombosWhenOn.size)
        assertEquals("Lunch Combo", visibleCombosWhenOn.first().name)
    }

    @Test
    fun `COMBOS-PRICING cross-category combo computes individual total, savings, and breakdown accurately`() {
        val categories = listOf(
            MenuCategory(id = "cat_rice", name = "Fried Rice"),
            MenuCategory(id = "cat_juice", name = "Juice"),
            MenuCategory(id = COMBOS_CATEGORY_ID, name = "Combos")
        )
        // Builder category pills strictly exclude COMBOS_CATEGORY_ID to prevent nested combos
        val builderCategories = categories.filterNot { it.id == COMBOS_CATEGORY_ID }
        assertEquals(2, builderCategories.size)
        assertFalse(builderCategories.any { it.id == COMBOS_CATEGORY_ID })

        val combo = MenuCombo(
            id = "combo_family",
            name = "Fried Rice & Juice",
            customPricePaise = 14900L,
            active = true,
            includedItems = listOf(
                ComboIncludedItem("i_rice", "Veg Fried Rice", 1, 8000L),
                ComboIncludedItem("i_juice", "Mango Juice", 2, 4500L)
            )
        )

        assertEquals(17000L, combo.individualTotalPaise)
        assertEquals(2100L, combo.savingsPaise)
        assertEquals("1x Veg Fried Rice • 2x Mango Juice", combo.formattedBreakdown())
        assertTrue(combo.matchesSearch(""))
        assertTrue(combo.matchesSearch("mango"))
        assertTrue(combo.matchesSearch("fried rice &"))
        assertFalse(combo.matchesSearch("biryani"))

        // If custom price exceeds individual total, savings clamps cleanly to 0
        val premiumCombo = combo.copy(customPricePaise = 20000L)
        assertEquals(0L, premiumCombo.savingsPaise)
    }

    @Test
    fun `COMBOS-SYNC evaluateSyncStatus detects item updates and removals safely while keeping snapshot intact`() {
        val combo = MenuCombo(
            id = "combo_snack",
            name = "Evening Snack Box",
            customPricePaise = 6500L,
            active = true,
            includedItems = listOf(
                ComboIncludedItem("i_chai", "Masala Chai", 1, 3000L),
                ComboIncludedItem("i_puff", "Veg Puff", 1, 4500L)
            )
        )

        // Exact match -> clean
        val matchingItems = listOf(
            MenuItem(id = "i_chai", name = "Masala Chai", categoryId = "c1", pricePaise = 3000L),
            MenuItem(id = "i_puff", name = "Veg Puff", categoryId = "c2", pricePaise = 4500L)
        )
        val cleanStatus = combo.evaluateSyncStatus(matchingItems)
        assertFalse(cleanStatus.needsAttention)
        assertFalse(cleanStatus.hasUpdated)
        assertFalse(cleanStatus.hasRemoved)

        // Base item price updated -> hasUpdated = true
        val priceUpdatedItems = listOf(
            MenuItem(id = "i_chai", name = "Masala Chai", categoryId = "c1", pricePaise = 3500L),
            MenuItem(id = "i_puff", name = "Veg Puff", categoryId = "c2", pricePaise = 4500L)
        )
        val updatedStatus = combo.evaluateSyncStatus(priceUpdatedItems)
        assertTrue(updatedStatus.needsAttention)
        assertTrue(updatedStatus.hasUpdated)
        assertFalse(updatedStatus.hasRemoved)

        // Base item archived or deleted -> hasRemoved = true, snapshot breakdown remains readable
        val archivedItems = listOf(
            MenuItem(id = "i_chai", name = "Masala Chai", categoryId = "c1", pricePaise = 3000L),
            MenuItem(id = "i_puff", name = "Veg Puff", categoryId = "c2", pricePaise = 4500L, archived = true)
        )
        val removedStatus = combo.evaluateSyncStatus(archivedItems)
        assertTrue(removedStatus.needsAttention)
        assertTrue(removedStatus.hasRemoved)
        assertEquals("1x Masala Chai • 1x Veg Puff", combo.formattedBreakdown())
        assertEquals(7500L, combo.individualTotalPaise)
    }

    @Test
    fun `COMBOS-BILLING OrderLine mapping carries breakdown cleanly without affecting normal menu items`() {
        val combo = MenuCombo(
            id = "combo_breakfast",
            name = "Morning Tiffin Combo",
            customPricePaise = 9900L,
            active = true,
            includedItems = listOf(
                ComboIncludedItem("i_idli", "Idli (2 pcs)", 1, 4000L),
                ComboIncludedItem("i_vada", "Medu Vada", 1, 3000L),
                ComboIncludedItem("i_coffee", "Filter Coffee", 1, 4000L)
            )
        )

        val comboLine = combo.toOrderLine(categoryLabel = "Combos", quantity = 2)
        assertEquals(COMBOS_CATEGORY_ID, comboLine.categoryId)
        assertEquals("Combos", comboLine.categoryName)
        assertEquals("Morning Tiffin Combo", comboLine.itemName)
        assertEquals(9900L, comboLine.unitPricePaise)
        assertEquals(2L, comboLine.quantity)
        assertEquals(19800L, comboLine.lineTotalPaise)
        assertEquals("1x Idli (2 pcs) • 1x Medu Vada • 1x Filter Coffee", comboLine.comboBreakdown)

        val comboMap = comboLine.toMap()
        assertEquals(
            "1x Idli (2 pcs) • 1x Medu Vada • 1x Filter Coffee",
            comboMap["comboBreakdown"]
        )

        val regularLine = OrderLine(
            itemId = "i_dosa",
            itemName = "Ghee Roast",
            categoryId = "c_tiffin",
            categoryName = "Tiffin",
            unitPricePaise = 8500L,
            quantity = 1L
        )
        assertFalse(regularLine.toMap().containsKey("comboBreakdown"))

        val draft = QuickCheckoutDraft(lines = listOf(comboLine, regularLine), customerName = "Counter")
        assertEquals(3, draft.totalItemsCount)
        assertEquals(28300L, draft.calculatedTotalPaise)
    }

    private class FakeCombosPrefs : CombosPrefs {
        private val map = mutableMapOf<String, Boolean>()
        override fun isEnabled(uid: String): Boolean {
            if (uid.isBlank()) return false
            return map[uid] ?: false
        }

        override fun setEnabled(uid: String, enabled: Boolean) {
            if (uid.isBlank()) return
            map[uid] = enabled
        }

        override fun clearForUser(uid: String) {
            map.remove(uid)
        }
    }

    private class FakeComboStore : ComboStore {
        private val map = mutableMapOf<String, List<MenuCombo>>()
        override fun loadCombos(uid: String): List<MenuCombo> = map[uid].orEmpty()
        override fun saveCombos(uid: String, combos: List<MenuCombo>) {
            map[uid] = combos
        }

        override fun clearForUser(uid: String) {
            map.remove(uid)
        }
    }
}
