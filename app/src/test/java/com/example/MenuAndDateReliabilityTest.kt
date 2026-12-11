package com.example

import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.ui.RestaurantSnapshot
import com.example.util.BusinessDayUtils
import com.example.util.MenuCatalogExporter
import com.example.util.MenuImportFormat
import com.example.util.MenuImportParser
import com.google.firebase.Timestamp
import java.util.Date
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuAndDateReliabilityTest {

    @Test
    fun `DATE-MATH daysCountInclusive and shiftBusinessDate remain exact across DST timezone transitions`() {
        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            // Spring DST gap: 2026-03-08 only has 23 local hours
            assertEquals(7, BusinessDayUtils.daysCountInclusive("2026-03-05", "2026-03-11"))
            assertEquals(
                listOf(
                    "2026-03-07",
                    "2026-03-08",
                    "2026-03-09",
                    "2026-03-10"
                ),
                BusinessDayUtils.datesBetween("2026-03-07", "2026-03-10")
            )
            assertEquals("2026-03-09", BusinessDayUtils.shiftBusinessDate("2026-03-08", 1))
            assertEquals("2026-03-07", BusinessDayUtils.shiftBusinessDate("2026-03-08", -1))
            assertEquals("08 Mar 2026", BusinessDayUtils.formatDisplayDate("2026-03-08"))
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun `DATE-CUTOFF effectiveOrderBusinessDate handles malformed strings, timestamp fallback, and daytime warnings`() {
        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            val profile = RestaurantProfile(
                userId = "u1",
                businessDayEndMinutes = 120L // 2:00 AM cutoff
            )
            // 2026-06-10 01:30 UTC belongs to 2026-06-09 business day under 2:00 AM cutoff
            val earlyMorningMillis = 1781055000000L // 2026-06-10T01:30:00Z
            val expectedBizDate = BusinessDayUtils.computeBusinessDate(earlyMorningMillis, 120)
            assertEquals("2026-06-09", expectedBizDate)

            val malformedOrder = RestaurantOrder(
                id = "o1",
                status = OrderStatus.COMPLETED.name,
                businessDate = "not-a-date",
                paidAt = Timestamp(Date(earlyMorningMillis))
            )
            assertEquals("2026-06-09", BusinessDayUtils.effectiveOrderBusinessDate(malformedOrder, profile))

            val validOrder = malformedOrder.copy(businessDate = "2026-06-10")
            assertEquals("2026-06-10", BusinessDayUtils.effectiveOrderBusinessDate(validOrder, profile))

            // Daytime cutoff warning flags 6:00 AM (360) and 12:00 PM (720), not 2:00 AM (120)
            assertFalse(BusinessDayUtils.isDaytimeCutoffWarning(0))
            assertFalse(BusinessDayUtils.isDaytimeCutoffWarning(120))
            assertTrue(BusinessDayUtils.isDaytimeCutoffWarning(360))
            assertTrue(BusinessDayUtils.isDaytimeCutoffWarning(720))
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun `CANCELLED-AUDIT snapshot separates cancelledOrders from active and completed orders`() {
        val completed = RestaurantOrder(
            id = "ord_done",
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.COMPLETED.name,
            paymentMethod = PaymentMethod.UPI.name,
            businessDate = "2026-06-10",
            totalPaise = 12000L
        )
        val cancelled = RestaurantOrder(
            id = "ord_void",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.CANCELLED.name,
            businessDate = "2026-06-10",
            totalPaise = 45000L
        )
        val active = RestaurantOrder(
            id = "ord_open",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            businessDate = "2026-06-10",
            totalPaise = 20000L
        )

        val snapshot = RestaurantSnapshot(
            profile = null,
            categories = emptyList(),
            items = emptyList(),
            tables = emptyList(),
            orders = listOf(completed, cancelled, active)
        )

        assertEquals(listOf("ord_open"), snapshot.activeOrders.map { it.id })
        assertEquals(listOf("ord_done"), snapshot.completedOrders.map { it.id })
        assertEquals(listOf("ord_void"), snapshot.cancelledOrders.map { it.id })
    }

    @Test
    fun `MENU-IMPORT sanitizes Chicken 65, special characters, and noisy prices without silent loss or categories`() {
        assertEquals("Chicken 65", MenuImportParser.sanitizeMenuItemName("Chicken 65"))
        assertEquals("Chicken 65 Special", MenuImportParser.sanitizeMenuItemName("  Chicken / 65 @ (Special).₹$,\\ "))
        assertEquals("", MenuImportParser.sanitizeMenuItemName("/// @@@ . ₹ $ ()"))

        assertEquals(6000L, MenuImportParser.parsePriceInputToPaise("₹60/-"))
        assertEquals("60", MenuImportParser.formatNormalizedPriceInput(6000L))
        assertEquals(6000L, MenuImportParser.parsePriceInputToPaise("60.00"))
        assertEquals("60", MenuImportParser.formatNormalizedPriceInput(6000L))
        assertEquals(6050L, MenuImportParser.parsePriceInputToPaise("Rs. 60.50/-"))
        assertEquals("60.5", MenuImportParser.formatNormalizedPriceInput(6050L))
        assertEquals(125050L, MenuImportParser.parsePriceInputToPaise("INR 1,250.50"))
        assertEquals(null, MenuImportParser.parsePriceInputToPaise("0"))
        assertEquals(null, MenuImportParser.parsePriceInputToPaise("-60"))
        assertEquals(null, MenuImportParser.parsePriceInputToPaise("₹-60"))
        assertEquals(null, MenuImportParser.parsePriceInputToPaise("NaN"))
        assertEquals(null, MenuImportParser.parsePriceInputToPaise("free"))

        val existingItems = listOf(
            MenuItem(id = "item_1", categoryId = "cat_1", name = "Masala Dosa", pricePaise = 8000L),
            MenuItem(id = "item_arch", categoryId = "cat_1", name = "Old Pongal", pricePaise = 5000L, archived = true)
        )

        val noisyMixedInput = """
            Chicken 65 | ₹180/-
            Chiku.Shake @ Special | 60.00
            masala   dosa | 85
            ///@@@ | 50
            Filter Coffee | bad
            ItemWithoutPrice
            Old Pongal | 55.50
        """.trimIndent()

        val result = MenuImportParser.parseAndValidate(noisyMixedInput, existingItems)
        assertEquals(MenuImportFormat.PIPE_OR_TEXT, result.format)
        // Zero silent drops: all 7 lines appear in preview
        assertEquals(7, result.rows.size)

        // Row 0: Chicken 65 | 180
        assertEquals("Chicken 65", result.rows[0].name)
        assertEquals("180", result.rows[0].priceText)
        assertTrue(result.rows[0].isReadyToImport)

        // Row 1: special chars stripped cleanly, 60.00 -> 60
        assertEquals("Chiku Shake Special", result.rows[1].name)
        assertEquals("60", result.rows[1].priceText)
        assertTrue(result.rows[1].isReadyToImport)

        // Row 2: duplicate against existing "Masala Dosa" with clean rename suggestion
        assertTrue(result.rows[2].isDuplicateExisting)
        assertEquals("masala dosa 2", result.rows[2].suggestedRename)

        // Row 3: symbol-only name kept in preview and marked invalid_name
        assertEquals("", result.rows[3].name)
        assertFalse(result.rows[3].isValidName)
        assertTrue(result.rows[3].isValidPrice)
        assertFalse(result.rows[3].isReadyToImport)

        // Row 4: bad price kept in preview and marked invalid_price
        assertEquals("Filter Coffee", result.rows[4].name)
        assertTrue(result.rows[4].isValidName)
        assertFalse(result.rows[4].isValidPrice)

        // Row 5: line with missing price kept in preview and marked invalid_price
        assertEquals("ItemWithoutPrice", result.rows[5].name)
        assertFalse(result.rows[5].isValidPrice)

        // Row 6: matches archived item only -> not flagged duplicate; 55.50 -> 55.5
        assertFalse(result.rows[6].hasDuplicateFlag)
        assertEquals("55.5", result.rows[6].priceText)

        // Inline fixes inside preview clear errors/duplicates cleanly
        val edited = result.rows.toMutableList()
        edited[2] = edited[2].copy(name = edited[2].suggestedRename) // Rename duplicate
        edited[3] = edited[3].copy(name = "Rava Idli") // Fix empty name
        edited[4] = edited[4].copy(priceText = "30.5") // Fix invalid price
        edited[5] = edited[5].copy(selected = false) // Skip row 5
        val revalidated = MenuImportParser.revalidateRows(edited, existingItems)
        assertFalse(revalidated[2].hasDuplicateFlag)
        assertTrue(revalidated[2].isReadyToImport)
        assertTrue(revalidated[3].isReadyToImport)
        assertTrue(revalidated[4].isReadyToImport)
        assertFalse(revalidated[5].isReadyToImport)
    }

    @Test
    fun `MENU-IMPORT flattens JSON and CSV without categories, detects batch duplicates, and verifies AI prompt`() {
        val fencedJson = """
            ```json
            [
              {"name": "Paneer / Tikka (6pcs)", "price": "₹160/-", "category": "Starters"},
              {"name": "Paneer Tikka 6pcs", "price": 170.00, "category": "Mains"},
              {"name": "@@@", "price": 40, "category": "Drinks"},
              {"name": "Fresh Lime", "price": "NaN", "category": "Drinks"}
            ]
            ```
        """.trimIndent()

        val jsonParsed = MenuImportParser.parseAndValidate(fencedJson, emptyList())
        assertEquals(MenuImportFormat.JSON, jsonParsed.format)
        assertEquals(4, jsonParsed.rows.size)
        assertEquals("Paneer Tikka 6pcs", jsonParsed.rows[0].name)
        assertEquals("160", jsonParsed.rows[0].priceText)
        assertTrue(jsonParsed.rows[1].isDuplicateInBatch)
        assertEquals("Paneer Tikka 6pcs 2", jsonParsed.rows[1].suggestedRename)
        assertFalse(jsonParsed.rows[2].isValidName)
        assertFalse(jsonParsed.rows[3].isValidPrice)

        // Catalog exporter round-trip parses flatly without category dependency
        val existingCats = listOf(
            MenuCategory(id = "c1", name = "Tiffin", sortOrder = 0L),
            MenuCategory(id = "c2", name = "Beverages", sortOrder = 1L)
        )
        val items = listOf(
            MenuItem(
                id = "i1",
                categoryId = "c1",
                name = "Chicken 65",
                pricePaise = 18000L,
                active = true,
                dietaryType = com.example.data.model.DietaryType.NON_VEG.wireValue
            ),
            MenuItem(
                id = "i2",
                categoryId = "c2",
                name = "Chiku Shake",
                pricePaise = 6050L,
                active = true,
                dietaryType = com.example.data.model.DietaryType.VEG.wireValue
            ),
            MenuItem(id = "i3", categoryId = "c1", name = "Archived Item", pricePaise = 1000L, archived = true)
        )
        val exportedJson = MenuCatalogExporter.buildMenuJson("Shanthi Cafe", existingCats, items)
        val parsedFromJson = MenuImportParser.parseAndValidate(exportedJson, emptyList())
        assertEquals(MenuImportFormat.JSON, parsedFromJson.format)
        assertEquals(2, parsedFromJson.rows.size)
        assertEquals("Chicken 65", parsedFromJson.rows[0].name)
        assertEquals(18000L, parsedFromJson.rows[0].parsedPricePaise)
        assertEquals(com.example.data.model.DietaryType.NON_VEG, parsedFromJson.rows[0].dietaryType)
        assertEquals("60.5", parsedFromJson.rows[1].priceText)
        assertEquals(com.example.data.model.DietaryType.VEG, parsedFromJson.rows[1].dietaryType)

        val exportedCsv = MenuCatalogExporter.buildMenuCsv(existingCats, items)
        val parsedFromCsv = MenuImportParser.parseAndValidate(exportedCsv, emptyList())
        assertEquals(MenuImportFormat.CSV, parsedFromCsv.format)
        assertEquals(2, parsedFromCsv.rows.size)
        assertEquals("Chicken 65", parsedFromCsv.rows[0].name)
        assertEquals(18000L, parsedFromCsv.rows[0].parsedPricePaise)
        assertEquals(com.example.data.model.DietaryType.NON_VEG, parsedFromCsv.rows[0].dietaryType)
        assertEquals(com.example.data.model.DietaryType.VEG, parsedFromCsv.rows[1].dietaryType)

        // Built-in AI prompt strictly instructs flat Item Name | Price format
        val prompt = MenuImportParser.AI_MENU_EXTRACTION_PROMPT
        assertTrue(prompt.contains("ONE flat list"))
        assertTrue(prompt.contains("Item Name | Price"))
        assertTrue(prompt.contains("Chicken 65 | 180"))
        assertTrue(prompt.contains("Chiku Shake | 60"))
    }

    @Test
    fun `MENU-IMPORT parses 10-item multi-line AI pastes AND flattened single-line pastes without collapsing to 1 item`() {
        val tenItemMultiLine = """
            ```
            Chicken 65 | 180
            Chiku Shake | 60
            Masala Dosa | 80
            Idli Set | 40
            Filter Coffee | 30
            Paneer Tikka | 160
            Veg Fried Rice | 110
            7 Up | 35
            Mango Juice | 70
            Ghee Roast | 95
            ```
        """.trimIndent().replace("\n", "\r\n")

        val multiLineResult = MenuImportParser.parseAndValidate(tenItemMultiLine, emptyList())
        assertEquals(10, multiLineResult.rows.size)
        assertTrue(multiLineResult.rows.all { it.isReadyClean })
        assertEquals("Chicken 65", multiLineResult.rows[0].name)
        assertEquals("7 Up", multiLineResult.rows[7].name)
        assertEquals("Ghee Roast", multiLineResult.rows[9].name)
        assertEquals(9500L, multiLineResult.rows[9].parsedPricePaise)

        // Exact browser/clipboard-flattened regression: 10 "Name | Price" items on ONE line without newlines
        val flattenedPipeTen = listOf(
            "Chicken 65 | 180",
            "Chiku Shake | 60",
            "Masala Dosa | 80",
            "Idli Set | 40",
            "Filter Coffee | 30",
            "Paneer Tikka | 160",
            "Veg Fried Rice | 110",
            "7 Up | 35",
            "Mango Juice | 70",
            "Ghee Roast | 95"
        ).joinToString(" ")

        val flattenedPipeResult = MenuImportParser.parseAndValidate(flattenedPipeTen, emptyList())
        assertEquals(10, flattenedPipeResult.rows.size)
        assertTrue(flattenedPipeResult.rows.all { it.isReadyClean })
        assertEquals("Chicken 65", flattenedPipeResult.rows[0].name)
        assertEquals(18000L, flattenedPipeResult.rows[0].parsedPricePaise)
        assertEquals("Ghee Roast", flattenedPipeResult.rows[9].name)
        assertEquals(9500L, flattenedPipeResult.rows[9].parsedPricePaise)

        // Flattened dash/colon & tab-separated entries also expand to every entry
        val flattenedDash = "Chicken 65 - ₹180/- Chiku Shake - ₹60.00 Idli Set - 40"
        val dashResult = MenuImportParser.parseAndValidate(flattenedDash, emptyList())
        assertEquals(3, dashResult.rows.size)
        assertEquals("Chicken 65", dashResult.rows[0].name)
        assertEquals("180", dashResult.rows[0].priceText)
        assertEquals("Chiku Shake", dashResult.rows[1].name)
        assertEquals("60", dashResult.rows[1].priceText)
        assertEquals("Idli Set", dashResult.rows[2].name)

        val tabMultiLine = "Chicken 65\t180\nChiku Shake\t60\nMasala Dosa\t80"
        val tabResult = MenuImportParser.parseAndValidate(tabMultiLine, emptyList())
        assertEquals(3, tabResult.rows.size)

        // Quotes and * # symbols are cleanly stripped from names
        assertEquals("Chefs Special Dosa", MenuImportParser.sanitizeMenuItemName("\"Chef's *Special* #Dosa\""))
    }

    @Test
    fun `MENU-IMPORT handles outer pipes, suffix currencies, invalid items on flattened lines, thousands commas, nested JSON, BOM, and 100 items`() {
        // 1. Flattened line with suffix currency & markdown outer pipes
        val suffixAndOuterPipes = "| Chicken 65 | 180 INR Chiku Shake | 60 INR |"
        val res1 = MenuImportParser.parseAndValidate(suffixAndOuterPipes, emptyList())
        assertEquals(2, res1.rows.size)
        assertEquals("Chicken 65", res1.rows[0].name)
        assertEquals("180", res1.rows[0].priceText)
        assertEquals("Chiku Shake", res1.rows[1].name)
        assertEquals("60", res1.rows[1].priceText)

        // 2. Flattened line containing an invalid price alongside valid items never collapses to 1 item
        val mixedWithInvalid = "Chicken 65 | 180 | Bad Dish | NaN | Chiku Shake | 60"
        val res2 = MenuImportParser.parseAndValidate(mixedWithInvalid, emptyList())
        assertEquals(3, res2.rows.size)
        assertTrue(res2.rows[0].isReadyClean)
        assertFalse(res2.rows[1].isValidPrice)
        assertEquals("Bad Dish", res2.rows[1].name)
        assertTrue(res2.rows[2].isReadyClean)

        // 3. Single multi-column row with metadata does NOT split metadata into extra items
        val metadataRow = "Chicken 65 | 180 | Starters | Veg"
        val resMeta = MenuImportParser.parseAndValidate(metadataRow, emptyList())
        assertEquals(1, resMeta.rows.size)
        assertEquals("Chicken 65", resMeta.rows[0].name)
        assertEquals("180", resMeta.rows[0].priceText)

        // 4. Thousands comma vs CSV disambiguation
        val mixedCommaPrices = """
            Mutton Biryani - ₹1,250
            Family Pack : Rs. 1,450.50
            Chicken 65,180
        """.trimIndent()
        val resComma = MenuImportParser.parseAndValidate(mixedCommaPrices, emptyList())
        assertEquals(3, resComma.rows.size)
        assertEquals("Mutton Biryani", resComma.rows[0].name)
        assertEquals(125000L, resComma.rows[0].parsedPricePaise)
        assertEquals("Family Pack", resComma.rows[1].name)
        assertEquals(145050L, resComma.rows[1].parsedPricePaise)
        assertEquals("Chicken 65", resComma.rows[2].name)
        assertEquals(18000L, resComma.rows[2].parsedPricePaise)

        // 5. Nested JSON categories flatten into one list with zero category creation
        val nestedJson = """
            {
              "categories": [
                {
                  "name": "Starters",
                  "items": [
                    {"name": "Paneer 65", "price": 170},
                    {"name": "Gobi Manchurian", "price": 130}
                  ]
                },
                {
                  "name": "Drinks",
                  "items": [
                    {"name": "Fresh Lime", "price": 45}
                  ]
                }
              ]
            }
        """.trimIndent()
        val resNested = MenuImportParser.parseAndValidate(nestedJson, emptyList())
        assertEquals(MenuImportFormat.JSON, resNested.format)
        assertEquals(3, resNested.rows.size)
        assertEquals("Paneer 65", resNested.rows[0].name)
        assertEquals("Fresh Lime", resNested.rows[2].name)

        // 6. 100-item multi-line and duplicate bulk removal check
        val existing = listOf(MenuItem(id = "e1", categoryId = "c1", name = "Dish 1", pricePaise = 5000L))
        val hundredLines = (1..100).joinToString("\n") { idx -> "Dish $idx | ${50 + idx}" }
        val res100 = MenuImportParser.parseAndValidate(hundredLines, existing)
        assertEquals(100, res100.rows.size)
        assertTrue(res100.rows[0].isDuplicateExisting)
        val filteredNoDups = MenuImportParser.revalidateRows(
            res100.rows.filterNot { it.hasDuplicateFlag },
            existing
        )
        assertEquals(99, filteredNoDups.size)
        assertTrue(filteredNoDups.all { it.isReadyClean })

        // 7. BOM file decoding for UTF-8, UTF-16LE, and UTF-16BE
        val utf16LeBytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) +
            "Idli | 40\nDosa | 80".toByteArray(Charsets.UTF_16LE)
        val utf16BeBytes = byteArrayOf(0xFE.toByte(), 0xFF.toByte()) +
            "Idli | 40\nDosa | 80".toByteArray(Charsets.UTF_16BE)
        val utf8BomBytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            "Idli | 40\nDosa | 80".toByteArray(Charsets.UTF_8)
        assertEquals("Idli | 40\nDosa | 80", com.example.ui.settings.decodeImportBytes(utf16LeBytes))
        assertEquals("Idli | 40\nDosa | 80", com.example.ui.settings.decodeImportBytes(utf16BeBytes))
        assertEquals("Idli | 40\nDosa | 80", com.example.ui.settings.decodeImportBytes(utf8BomBytes))
    }
}
