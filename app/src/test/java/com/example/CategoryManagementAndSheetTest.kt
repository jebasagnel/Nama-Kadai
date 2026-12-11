package com.example

import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.MenuCategory
import com.example.data.model.MenuCombo
import com.example.data.model.MenuItem
import com.example.data.model.ComboIncludedItem
import com.example.data.model.UNASSIGNED_CATEGORY_ID
import com.example.security.InputSanitizer
import com.example.ui.settings.EditCategoryDraftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryManagementAndSheetTest {

    private val catRice = MenuCategory(id = "cat_rice", name = "Fried Rice", sortOrder = 0L)
    private val catJuice = MenuCategory(id = "cat_juice", name = "Juices", sortOrder = 1L)
    private val catEmpty = MenuCategory(id = "cat_empty", name = "Desserts", sortOrder = 2L)

    private val sampleItems = listOf(
        MenuItem(id = "item_1", categoryId = "cat_rice", name = "Veg Fried Rice", pricePaise = 8000L, active = true),
        MenuItem(id = "item_2", categoryId = "cat_rice", name = "Schezwan Rice", pricePaise = 9000L, active = true),
        MenuItem(id = "item_3", categoryId = "cat_juice", name = "Mango Juice", pricePaise = 9000L, active = true),
        MenuItem(id = "item_4", categoryId = "cat_juice", name = "Chiku Shake", pricePaise = 6000L, active = true),
        MenuItem(id = "item_5", categoryId = UNASSIGNED_CATEGORY_ID, name = "Masala Papad", pricePaise = 3500L, active = true),
        MenuItem(id = "item_6", categoryId = "cat_rice", name = "Archived Rice", pricePaise = 5000L, active = false, archived = true),
        MenuItem(id = "combo_mirror", categoryId = COMBOS_CATEGORY_ID, name = "Lunch Combo", pricePaise = 15000L, active = true)
    )

    @Test
    fun `unassigned category sentinel satisfies Firestore id rules and InputSanitizer`() {
        assertTrue(InputSanitizer.isValidDocumentId(UNASSIGNED_CATEGORY_ID))
        assertTrue(Regex("^[a-zA-Z0-9_\\-]+$").matches(UNASSIGNED_CATEGORY_ID))
        assertTrue(UNASSIGNED_CATEGORY_ID.length in 1..128)
    }

    @Test
    fun `renaming category preserves all assigned item ids and produces empty assignment delta`() {
        val initial = EditCategoryDraftState.initial(catRice, sampleItems)
        assertEquals(setOf("item_1", "item_2"), initial.stagedAssignedItemIds)

        val renamed = initial.copy(categoryName = "Rice & Noodles")
        assertTrue(renamed.isNameValid(listOf(catRice, catJuice, catEmpty)))
        val delta = renamed.computeDelta()
        assertTrue(delta.itemIdsToAssign.isEmpty())
        assertTrue(delta.itemIdsToUnassign.isEmpty())
        assertEquals(listOf("item_2", "item_1"), renamed.stagedAssignedItems(sampleItems).map { it.id })
    }

    @Test
    fun `duplicate or blank category name is rejected`() {
        val initial = EditCategoryDraftState.initial(catRice, sampleItems)
        assertFalse(initial.copy(categoryName = "   ").isNameValid(listOf(catRice, catJuice)))
        assertTrue(initial.copy(categoryName = "juices").isDuplicateName(listOf(catRice, catJuice)))
        assertFalse(initial.copy(categoryName = "juices").isNameValid(listOf(catRice, catJuice)))
        // Keeping own name case-insensitively is valid
        assertTrue(initial.copy(categoryName = "fried rice").isNameValid(listOf(catRice, catJuice)))
    }

    @Test
    fun `removing an item from category marks it for unassignment without deleting or archiving`() {
        val initial = EditCategoryDraftState.initial(catRice, sampleItems)
        val afterRemove = initial.removeItem("item_1")

        assertEquals(listOf("item_2"), afterRemove.stagedAssignedItems(sampleItems).map { it.id })
        val delta = afterRemove.computeDelta()
        assertTrue(delta.itemIdsToAssign.isEmpty())
        assertEquals(listOf("item_1"), delta.itemIdsToUnassign)
        // Re-adding the removed item before Save cancels the unassignment delta
        val reAdded = afterRemove.assignItem("item_1")
        val canceledDelta = reAdded.computeDelta()
        assertTrue(canceledDelta.itemIdsToAssign.isEmpty())
        assertTrue(canceledDelta.itemIdsToUnassign.isEmpty())
    }

    @Test
    fun `add picker lists only unassigned-to-this-category non-combo non-archived items and supports search`() {
        val initial = EditCategoryDraftState.initial(catRice, sampleItems)
        val assignable = initial.assignableItems(sampleItems)

        // Excludes item_1 & item_2 (already in catRice), item_6 (archived), and combo_mirror (combos)
        assertEquals(listOf("Chiku Shake", "Mango Juice", "Masala Papad"), assignable.map { it.name })
        assertFalse(assignable.any { it.categoryId == COMBOS_CATEGORY_ID })

        // Search narrows results
        val searched = initial.copy(pickerSearchQuery = "mango").assignableItems(sampleItems)
        assertEquals(listOf("Mango Juice"), searched.map { it.name })

        // Picking an item moves it into stagedAssignedItems and removes it from assignableItems
        val afterPick = initial.assignItem("item_3").assignItem("item_5")
        assertEquals(
            setOf("item_1", "item_2", "item_3", "item_5"),
            afterPick.stagedAssignedItemIds
        )
        assertEquals(listOf("Chiku Shake"), afterPick.assignableItems(sampleItems).map { it.name })

        val delta = afterPick.computeDelta()
        assertEquals(listOf("item_3", "item_5"), delta.itemIdsToAssign)
        assertTrue(delta.itemIdsToUnassign.isEmpty())
    }

    @Test
    fun `combos referencing uncategorized item remain intact via itemId`() {
        val uncategorizedItem = MenuItem(
            id = "item_7",
            categoryId = UNASSIGNED_CATEGORY_ID,
            name = "Filter Coffee",
            pricePaise = 4000L,
            active = true
        )
        val combo = MenuCombo(
            id = "combo_breakfast",
            name = "Morning Combo",
            customPricePaise = 9000L,
            includedItems = listOf(
                ComboIncludedItem(itemId = "item_7", itemName = "Filter Coffee", quantity = 1, unitPricePaise = 4000L)
            )
        )
        val syncStatus = combo.evaluateSyncStatus(sampleItems + uncategorizedItem)
        assertFalse(syncStatus.hasRemoved)
        assertFalse(syncStatus.hasUpdated)
    }
}
