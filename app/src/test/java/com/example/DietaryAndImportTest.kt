package com.example

import com.example.data.model.DietaryType
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.UNASSIGNED_CATEGORY_ID
import com.example.data.preferences.DietaryJsonCodec
import com.example.ui.components.ItemEditorFormState
import com.example.ui.settings.EditCategoryDraftState
import com.example.util.ImportMenuBatchItem
import com.example.util.MenuImportParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DietaryAndImportTest {

    @Test
    fun `DietaryType fromRaw and MenuItem safely default to VEG while recognizing NON_VEG variants`() {
        assertEquals(DietaryType.VEG, DietaryType.fromRaw(null))
        assertEquals(DietaryType.VEG, DietaryType.fromRaw(""))
        assertEquals(DietaryType.VEG, DietaryType.fromRaw("unknown"))
        assertEquals(DietaryType.VEG, DietaryType.fromRaw("veg"))
        assertEquals(DietaryType.VEG, DietaryType.fromRaw(true))

        assertEquals(DietaryType.NON_VEG, DietaryType.fromRaw(DietaryType.NON_VEG))
        assertEquals(DietaryType.NON_VEG, DietaryType.fromRaw("non-veg"))
        assertEquals(DietaryType.NON_VEG, DietaryType.fromRaw("NON_VEG"))
        assertEquals(DietaryType.NON_VEG, DietaryType.fromRaw("nonveg"))
        assertEquals(DietaryType.NON_VEG, DietaryType.fromRaw(false))

        val defaultItem = MenuItem(id = "item_1", categoryId = "cat_1", name = "Masala Chai", pricePaise = 3000L)
        assertEquals(DietaryType.VEG, defaultItem.dietaryEnum)
        assertTrue(defaultItem.isVeg)

        val nonVegItem = defaultItem.copy(dietaryType = DietaryType.NON_VEG.wireValue)
        assertEquals(DietaryType.NON_VEG, nonVegItem.dietaryEnum)
        assertFalse(nonVegItem.isVeg)
    }

    @Test
    fun `DietaryJsonCodec round-trips valid item mappings and skips invalid document ids`() {
        val original = linkedMapOf(
            "item_veg" to DietaryType.VEG,
            "item_chicken" to DietaryType.NON_VEG
        )
        val encoded = DietaryJsonCodec.encode(original)
        val decoded = DietaryJsonCodec.decode(encoded)
        assertEquals(original, decoded)

        val pollutedJson = """
            {
              "item_ok": "non-veg",
              "../bad_id": "non-veg",
              "item_default": "invalid_marker"
            }
        """.trimIndent()
        val sanitizedDecoded = DietaryJsonCodec.decode(pollutedJson)
        assertEquals(
            mapOf(
                "item_ok" to DietaryType.NON_VEG,
                "item_default" to DietaryType.VEG
            ),
            sanitizedDecoded
        )
        assertTrue(DietaryJsonCodec.decode("{corrupted").isEmpty())
    }

    @Test
    fun `ItemEditorFormState preserves category and dietaryType defaults cleanly`() {
        val categories = listOf(
            MenuCategory(id = "cat_snacks", name = "Snacks", sortOrder = 0L),
            MenuCategory(id = "cat_meals", name = "Meals", sortOrder = 1L)
        )

        val newForm = ItemEditorFormState.initial(existingItem = null, categories = categories)
        assertEquals("cat_snacks", newForm.selectedCategoryId)
        assertEquals(DietaryType.VEG, newForm.dietaryType)

        val nonVegExisting = MenuItem(
            id = "item_tikka",
            categoryId = "cat_meals",
            name = "Chicken Tikka Sandwich",
            pricePaise = 15000L,
            dietaryType = DietaryType.NON_VEG.wireValue
        )
        val editForm = ItemEditorFormState.initial(existingItem = nonVegExisting, categories = categories)
        assertEquals("cat_meals", editForm.selectedCategoryId)
        assertEquals(DietaryType.NON_VEG, editForm.dietaryType)

        val uncategorizedExisting = MenuItem(
            id = "item_puff",
            categoryId = UNASSIGNED_CATEGORY_ID,
            name = "Veg Puff",
            pricePaise = 4500L
        )
        val uncatEditForm = ItemEditorFormState.initial(existingItem = uncategorizedExisting, categories = categories)
        assertEquals(UNASSIGNED_CATEGORY_ID, uncatEditForm.selectedCategoryId)
        assertEquals(DietaryType.VEG, uncatEditForm.dietaryType)
    }

    @Test
    fun `MenuImportParser defaults staged rows to VEG, respects inline toggle, and uncategorized items appear in EditCategory`() {
        val parsed = MenuImportParser.parseAndValidate(
            rawInput = "Masala Chai | 30\nChicken Tikka Sandwich | 150",
            existingItems = emptyList()
        )
        assertEquals(2, parsed.rows.size)
        assertTrue(parsed.rows.all { it.dietaryType == DietaryType.VEG })

        // Owner toggles Chicken Tikka Sandwich to Non-Veg inside import preview before importing
        val updatedRows = parsed.rows.toMutableList()
        updatedRows[1] = updatedRows[1].copy(dietaryType = DietaryType.NON_VEG)

        val batch = updatedRows.map { row ->
            ImportMenuBatchItem(
                name = row.name,
                pricePaise = row.parsedPricePaise ?: 0L,
                dietaryType = row.dietaryType
            )
        }
        assertEquals(DietaryType.VEG, batch[0].dietaryType)
        assertEquals(DietaryType.NON_VEG, batch[1].dietaryType)

        // Imported items saved with UNASSIGNED_CATEGORY_ID show up in EditCategory "+ Add" picker cleanly
        val importedAsUncategorized = listOf(
            MenuItem(
                id = "imp_1",
                categoryId = UNASSIGNED_CATEGORY_ID,
                name = batch[0].name,
                pricePaise = batch[0].pricePaise,
                dietaryType = batch[0].dietaryType.wireValue
            ),
            MenuItem(
                id = "imp_2",
                categoryId = UNASSIGNED_CATEGORY_ID,
                name = batch[1].name,
                pricePaise = batch[1].pricePaise,
                dietaryType = batch[1].dietaryType.wireValue
            )
        )
        val snacksCategory = MenuCategory(id = "cat_snacks", name = "Snacks", sortOrder = 0L)
        val categoryDraft = EditCategoryDraftState.initial(snacksCategory, importedAsUncategorized)
        assertTrue(categoryDraft.stagedAssignedItemIds.isEmpty())
        assertEquals(
            listOf("Chicken Tikka Sandwich", "Masala Chai"),
            categoryDraft.assignableItems(importedAsUncategorized).map { it.name }
        )
    }
}
