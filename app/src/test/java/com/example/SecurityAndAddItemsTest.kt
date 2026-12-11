package com.example

import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.ComboIncludedItem
import com.example.data.model.MenuCombo
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.security.InputSanitizer
import com.example.security.PinAttemptLimiter
import com.example.ui.orders.filterAddItemsCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndAddItemsTest {

    @Test
    fun `SEC-SANITIZER strips control and BiDi override characters and enforces length`() {
        val raw = "  Masala\u0000\u0007  Chai\u202E\u2066\u200F  \nSpecial  "
        val cleanedSingle = InputSanitizer.sanitizeText(raw, maxLength = 30, singleLine = true)
        assertEquals("Masala Chai Special", cleanedSingle)

        val truncated = InputSanitizer.sanitizeText("ABCDEFGHIJ", maxLength = 5)
        assertEquals("ABCDE", truncated)

        val multiLine = InputSanitizer.sanitizeText("Line1\u0001\nLine2\u202E", maxLength = 50, singleLine = false)
        assertEquals("Line1\nLine2", multiLine)
    }

    @Test
    fun `SEC-DOCID rejects path traversal, slashes, blanks, oversized, and control characters`() {
        assertTrue(InputSanitizer.isValidDocumentId("order_123-abc"))
        assertFalse(InputSanitizer.isValidDocumentId(""))
        assertFalse(InputSanitizer.isValidDocumentId("   "))
        assertFalse(InputSanitizer.isValidDocumentId("."))
        assertFalse(InputSanitizer.isValidDocumentId(".."))
        assertFalse(InputSanitizer.isValidDocumentId("users/123"))
        assertFalse(InputSanitizer.isValidDocumentId("users\\123"))
        assertFalse(InputSanitizer.isValidDocumentId("id\u0000bad"))
        assertFalse(InputSanitizer.isValidDocumentId("id\u202Ebad"))
        assertFalse(InputSanitizer.isValidDocumentId("a".repeat(129)))
    }

    @Test
    fun `SEC-PIN-LIMITER locks out after 5 wrong attempts and recovers after monotonic cooldown`() {
        var nowMs = 1_000L
        val limiter = PinAttemptLimiter(
            maxAttempts = 5,
            cooldownMillis = 30_000L,
            elapsedRealtimeMs = { nowMs }
        )

        assertFalse(limiter.isLockedOut())
        repeat(4) {
            assertFalse(limiter.recordFailure())
            assertFalse(limiter.isLockedOut())
        }

        // 5th consecutive failure triggers 30s lockout
        assertTrue(limiter.recordFailure())
        assertTrue(limiter.isLockedOut())
        assertEquals(30, limiter.remainingCooldownSeconds())

        nowMs += 15_000L
        assertTrue(limiter.isLockedOut())
        assertEquals(15, limiter.remainingCooldownSeconds())

        nowMs += 15_000L
        assertFalse(limiter.isLockedOut())
        assertEquals(0, limiter.remainingCooldownSeconds())

        // Reset clears failures immediately
        assertFalse(limiter.recordFailure())
        limiter.reset()
        assertFalse(limiter.isLockedOut())
        assertEquals(0, limiter.remainingCooldownSeconds())
    }

    @Test
    fun `SEC-MODEL OrderLine toMap sanitizes strings and clamps price and quantity bounds`() {
        val line = OrderLine(
            itemId = "item_1\u202E",
            itemName = "  Paneer\u0007 Tikka  ",
            categoryId = "cat_1",
            categoryName = "Starters\nGrill",
            unitPricePaise = -500L,
            quantity = 999L,
            comboBreakdown = "1x Paneer\u200E • 1x Roti"
        )
        val map = line.toMap()
        assertEquals("item_1", map["itemId"])
        assertEquals("Paneer Tikka", map["itemName"])
        assertEquals("Starters Grill", map["categoryName"])
        assertEquals(0L, map["unitPricePaise"])
        assertEquals(99L, map["quantity"])
        assertEquals("1x Paneer • 1x Roti", map["comboBreakdown"])
    }

    @Test
    fun `ADD-ITEMS filterAddItemsCatalog filters by All, category, Combos toggle, and search query`() {
        val items = listOf(
            MenuItem(id = "i1", name = "Masala Chai", categoryId = "cat_bev", pricePaise = 3000L),
            MenuItem(id = "i2", name = "Mango Juice", categoryId = "cat_bev", pricePaise = 9000L),
            MenuItem(id = "i3", name = "Veg Fried Rice", categoryId = "cat_rice", pricePaise = 8000L)
        )
        val combos = listOf(
            MenuCombo(
                id = "c1",
                name = "Evening Chai Box",
                customPricePaise = 6500L,
                active = true,
                includedItems = listOf(ComboIncludedItem("i1", "Masala Chai", 1, 3000L))
            )
        )

        // All with combos enabled
        val allWithCombos = filterAddItemsCatalog(items, combos, combosEnabled = true, selectedCategoryId = null, searchQuery = "")
        assertEquals(3, allWithCombos.first.size)
        assertEquals(1, allWithCombos.second.size)

        // All with combos disabled hides combos
        val allNoCombos = filterAddItemsCatalog(items, combos, combosEnabled = false, selectedCategoryId = null, searchQuery = "")
        assertEquals(3, allNoCombos.first.size)
        assertTrue(allNoCombos.second.isEmpty())

        // Specific category hides combos and shows only matching category items
        val bevOnly = filterAddItemsCatalog(items, combos, combosEnabled = true, selectedCategoryId = "cat_bev", searchQuery = "")
        assertEquals(listOf("i1", "i2"), bevOnly.first.map { it.id })
        assertTrue(bevOnly.second.isEmpty())

        // Combos category shows only combos when enabled
        val combosOnly = filterAddItemsCatalog(items, combos, combosEnabled = true, selectedCategoryId = COMBOS_CATEGORY_ID, searchQuery = "")
        assertTrue(combosOnly.first.isEmpty())
        assertEquals(listOf("c1"), combosOnly.second.map { it.id })

        // Search filters across both items and combos
        val chaiSearch = filterAddItemsCatalog(items, combos, combosEnabled = true, selectedCategoryId = null, searchQuery = "chai")
        assertEquals(listOf("i1"), chaiSearch.first.map { it.id })
        assertEquals(listOf("c1"), chaiSearch.second.map { it.id })

        // Empty search miss returns both empty lists
        val noMatch = filterAddItemsCatalog(items, combos, combosEnabled = true, selectedCategoryId = null, searchQuery = "pizza")
        assertTrue(noMatch.first.isEmpty())
        assertTrue(noMatch.second.isEmpty())
    }
}
