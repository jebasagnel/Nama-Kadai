package com.example.util

import com.example.data.model.ComboIncludedItem
import com.example.data.model.DietaryType
import com.example.data.model.DiningTable
import com.example.data.model.LinkedSeat
import com.example.data.model.MenuCategory
import com.example.data.model.MenuCombo
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.model.TableSeatAllocation
import com.example.data.model.UNASSIGNED_CATEGORY_ID
import com.example.security.InputSanitizer
import com.example.util.MenuCatalogExporter.quoteJson
import java.util.Locale

data class StoreBackupPreferences(
    val tableManagementEnabled: Boolean = true,
    val quickPayNowEnabled: Boolean = true,
    val combosEnabled: Boolean = true,
    val dietaryBadgesEnabled: Boolean = true,
    val billAdjustmentMode: String = ""
)

data class StoreBackupPayload(
    val schemaVersion: Int,
    val appVersionName: String,
    val appVersionCode: Int,
    val exportedAtMillis: Long,
    val exportedBusinessDate: String,
    val restaurantName: String,
    val preferences: StoreBackupPreferences?,
    val categories: List<MenuCategory>,
    val menuItems: List<MenuItem>,
    val tables: List<DiningTable>,
    val combos: List<MenuCombo>,
    val dietaryByItemId: Map<String, DietaryType>,
    val orders: List<RestaurantOrder>,
    val skippedInvalidRecords: Int = 0
)

data class StoreBackupPreview(
    val schemaVersion: Int,
    val restaurantName: String,
    val exportedBusinessDate: String,
    val categoriesToAdd: Int,
    val categoriesSkipped: Int,
    val itemsToAdd: Int,
    val itemsSkipped: Int,
    val tablesToAdd: Int,
    val tablesSkipped: Int,
    val combosToAdd: Int,
    val combosSkipped: Int,
    val dietaryTagsToAdd: Int,
    val ordersToAdd: Int,
    val ordersSkipped: Int,
    val skippedInvalidRecords: Int
) {
    val totalNewRecords: Int
        get() = categoriesToAdd + itemsToAdd + tablesToAdd + combosToAdd + dietaryTagsToAdd + ordersToAdd
}

data class StoreBackupPlan(
    val categoriesToCreate: List<MenuCategory>,
    val itemsToCreate: List<MenuItem>,
    val tablesToCreate: List<DiningTable>,
    val combosToAdd: List<MenuCombo>,
    val dietaryTagsToAdd: Map<String, DietaryType>,
    val ordersToCreate: List<RestaurantOrder>,
    val preview: StoreBackupPreview
)

data class StoreBackupRestoreResult(
    val categoriesRestored: Int = 0,
    val itemsRestored: Int = 0,
    val tablesRestored: Int = 0,
    val combosRestored: Int = 0,
    val dietaryTagsRestored: Int = 0,
    val ordersRestored: Int = 0
) {
    val totalRestored: Int
        get() = categoriesRestored + itemsRestored + tablesRestored + combosRestored + dietaryTagsRestored + ordersRestored
}

/**
 * Pure-Kotlin JSON codec & validated deduplicating restore planner for KadaiOrder store backups.
 * Compatible with both Android runtime and fast JVM unit tests (no org.json dependency).
 */
object StoreBackupCodec {
    const val CURRENT_SCHEMA_VERSION = 2
    private const val MAX_JSON_CHARS = 15 * 1024 * 1024
    private const val MAX_CATEGORIES = 1000
    private const val MAX_ITEMS = 5000
    private const val MAX_TABLES = 500
    private const val MAX_COMBOS = 500
    private const val MAX_DIETARY = 5000
    private const val MAX_ORDERS = 20000
    private const val MAX_PHOTO_BASE64_LEN = 200_000
    private val BUSINESS_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    private val EXPECTED_KEYS = setOf(
        "profile", "categories", "menuItems", "tables", "combos", "dietaryByItemId", "orders"
    )

    fun buildBackupFileName(restaurantName: String, businessDate: String): String {
        val slug = ExportFileUtils.sanitizeFileSegment(restaurantName, fallback = "kadaiorder", maxLength = 28)
        val safeDate = if (BUSINESS_DATE_REGEX.matches(businessDate)) businessDate else "backup"
        return "${slug}_backup_${safeDate}.json"
    }

    fun encode(
        profile: RestaurantProfile?,
        categories: List<MenuCategory>,
        menuItems: List<MenuItem>,
        tables: List<DiningTable>,
        combos: List<MenuCombo>,
        dietaryByItemId: Map<String, DietaryType>,
        orders: List<RestaurantOrder>,
        preferences: StoreBackupPreferences,
        appVersionName: String,
        appVersionCode: Int,
        exportedBusinessDate: String,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val sb = StringBuilder(4096)
        sb.append("{\n")
        sb.append("  \"schemaVersion\": ").append(CURRENT_SCHEMA_VERSION).append(",\n")
        sb.append("  \"appVersionName\": ").append(quoteJson(appVersionName)).append(",\n")
        sb.append("  \"appVersionCode\": ").append(appVersionCode).append(",\n")
        sb.append("  \"exportedAtMillis\": ").append(exportedAtMillis).append(",\n")
        sb.append("  \"exportedBusinessDate\": ").append(quoteJson(exportedBusinessDate)).append(",\n")

        if (profile != null) {
            sb.append("  \"profile\": {\n")
            sb.append("    \"ownerName\": ").append(quoteJson(profile.ownerName)).append(",\n")
            sb.append("    \"restaurantName\": ").append(quoteJson(profile.restaurantName)).append(",\n")
            sb.append("    \"mobileNumber\": ").append(quoteJson(profile.mobileNumber)).append(",\n")
            sb.append("    \"upiId\": ").append(quoteJson(profile.upiId)).append(",\n")
            sb.append("    \"language\": ").append(quoteJson(profile.language)).append(",\n")
            sb.append("    \"businessDayEndMinutes\": ").append(profile.businessDayEndMinutes).append('\n')
            sb.append("  },\n")
        }

        sb.append("  \"preferences\": {\n")
        sb.append("    \"tableManagementEnabled\": ").append(preferences.tableManagementEnabled).append(",\n")
        sb.append("    \"quickPayNowEnabled\": ").append(preferences.quickPayNowEnabled).append(",\n")
        sb.append("    \"combosEnabled\": ").append(preferences.combosEnabled).append(",\n")
        sb.append("    \"dietaryBadgesEnabled\": ").append(preferences.dietaryBadgesEnabled).append(",\n")
        sb.append("    \"billAdjustmentMode\": ").append(quoteJson(preferences.billAdjustmentMode)).append('\n')
        sb.append("  },\n")

        // Categories
        sb.append("  \"categories\": [")
        categories.forEachIndexed { idx, c ->
            if (idx > 0) sb.append(',')
            sb.append("\n    {")
            sb.append("\"id\": ").append(quoteJson(c.id)).append(", ")
            sb.append("\"name\": ").append(quoteJson(c.name)).append(", ")
            sb.append("\"sortOrder\": ").append(c.sortOrder)
            sb.append('}')
        }
        if (categories.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")

        // Menu items
        sb.append("  \"menuItems\": [")
        menuItems.forEachIndexed { idx, item ->
            if (idx > 0) sb.append(',')
            val effectiveDiet = dietaryByItemId[item.id] ?: item.dietaryEnum
            sb.append("\n    {")
            sb.append("\"id\": ").append(quoteJson(item.id)).append(", ")
            sb.append("\"name\": ").append(quoteJson(item.name)).append(", ")
            sb.append("\"categoryId\": ").append(quoteJson(item.categoryId)).append(", ")
            sb.append("\"pricePaise\": ").append(item.pricePaise).append(", ")
            sb.append("\"active\": ").append(item.active).append(", ")
            sb.append("\"archived\": ").append(item.archived).append(", ")
            sb.append("\"dietaryType\": ").append(quoteJson(effectiveDiet.wireValue)).append(", ")
            sb.append("\"photoBase64\": ").append(quoteJson(item.photoBase64))
            sb.append('}')
        }
        if (menuItems.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")

        // Tables
        sb.append("  \"tables\": [")
        tables.forEachIndexed { idx, t ->
            if (idx > 0) sb.append(',')
            sb.append("\n    {")
            sb.append("\"id\": ").append(quoteJson(t.id)).append(", ")
            sb.append("\"name\": ").append(quoteJson(t.name)).append(", ")
            sb.append("\"totalSeats\": ").append(t.totalSeats)
            sb.append('}')
        }
        if (tables.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")

        // Combos
        sb.append("  \"combos\": [")
        combos.forEachIndexed { idx, combo ->
            if (idx > 0) sb.append(',')
            sb.append("\n    {")
            sb.append("\"id\": ").append(quoteJson(combo.id)).append(", ")
            sb.append("\"name\": ").append(quoteJson(combo.name)).append(", ")
            sb.append("\"customPricePaise\": ").append(combo.customPricePaise).append(", ")
            sb.append("\"active\": ").append(combo.active).append(", ")
            sb.append("\"photoBase64\": ").append(quoteJson(combo.photoBase64)).append(", ")
            sb.append("\"createdAtMillis\": ").append(combo.createdAtMillis).append(", ")
            sb.append("\"updatedAtMillis\": ").append(combo.updatedAtMillis).append(", ")
            sb.append("\"includedItems\": [")
            combo.includedItems.forEachIndexed { j, inc ->
                if (j > 0) sb.append(", ")
                sb.append('{')
                sb.append("\"itemId\": ").append(quoteJson(inc.itemId)).append(", ")
                sb.append("\"itemName\": ").append(quoteJson(inc.itemName)).append(", ")
                sb.append("\"quantity\": ").append(inc.quantity).append(", ")
                sb.append("\"unitPricePaise\": ").append(inc.unitPricePaise)
                sb.append('}')
            }
            sb.append("]}")
        }
        if (combos.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")

        // Dietary map
        sb.append("  \"dietaryByItemId\": {")
        var dietCount = 0
        for ((itemId, diet) in dietaryByItemId) {
            if (dietCount > 0) sb.append(", ")
            sb.append(quoteJson(itemId)).append(": ").append(quoteJson(diet.wireValue))
            dietCount++
        }
        sb.append("},\n")

        // Orders with full line items
        sb.append("  \"orders\": [")
        orders.forEachIndexed { idx, o ->
            if (idx > 0) sb.append(',')
            sb.append("\n    {")
            sb.append("\"id\": ").append(quoteJson(o.id)).append(", ")
            sb.append("\"requestId\": ").append(quoteJson(o.requestId.ifBlank { o.id })).append(", ")
            sb.append("\"orderType\": ").append(quoteJson(o.orderType)).append(", ")
            sb.append("\"status\": ").append(quoteJson(o.status)).append(", ")
            sb.append("\"tableId\": ").append(quoteJson(o.tableId)).append(", ")
            sb.append("\"tableName\": ").append(quoteJson(o.tableName)).append(", ")
            sb.append("\"peopleCount\": ").append(o.peopleCount).append(", ")
            sb.append("\"takeawayCode\": ").append(quoteJson(o.takeawayCode)).append(", ")
            sb.append("\"takeawayNumber\": ").append(o.takeawayNumber).append(", ")
            sb.append("\"customerName\": ").append(quoteJson(o.customerName)).append(", ")
            sb.append("\"businessDate\": ").append(quoteJson(o.businessDate)).append(", ")
            sb.append("\"paymentMethod\": ").append(quoteJson(o.paymentMethod)).append(", ")
            sb.append("\"cashAmount\": ").append(String.format(Locale.US, "%.2f", o.cashAmount.coerceIn(0.0, 999_999.99))).append(", ")
            sb.append("\"upiAmount\": ").append(String.format(Locale.US, "%.2f", o.upiAmount.coerceIn(0.0, 999_999.99))).append(", ")
            sb.append("\"amountReceivedPaise\": ").append(o.amountReceivedPaise).append(", ")
            sb.append("\"paymentRequestId\": ").append(quoteJson(o.paymentRequestId)).append(", ")
            sb.append("\"collected\": ").append(o.collected).append(", ")
            sb.append("\"totalPaise\": ").append(o.totalPaise).append(", ")
            sb.append("\"seatAllocations\": [")
            o.seatAllocations.forEachIndexed { j, alloc ->
                if (j > 0) sb.append(", ")
                sb.append('{')
                sb.append("\"tableId\": ").append(quoteJson(alloc.tableId)).append(", ")
                sb.append("\"tableName\": ").append(quoteJson(alloc.tableName)).append(", ")
                sb.append("\"seatsCount\": ").append(alloc.seatsCount)
                sb.append('}')
            }
            sb.append("], ")
            sb.append("\"linkedSeats\": [")
            o.linkedSeats.forEachIndexed { j, seat ->
                if (j > 0) sb.append(", ")
                sb.append('{')
                sb.append("\"tableId\": ").append(quoteJson(seat.tableId)).append(", ")
                sb.append("\"tableName\": ").append(quoteJson(seat.tableName)).append(", ")
                sb.append("\"chairId\": ").append(quoteJson(seat.chairId)).append(", ")
                sb.append("\"chairLabel\": ").append(quoteJson(seat.chairLabel))
                sb.append('}')
            }
            sb.append("], ")
            sb.append("\"lines\": [")
            o.lines.forEachIndexed { j, line ->
                if (j > 0) sb.append(", ")
                sb.append('{')
                sb.append("\"itemId\": ").append(quoteJson(line.itemId)).append(", ")
                sb.append("\"itemName\": ").append(quoteJson(line.itemName)).append(", ")
                sb.append("\"categoryId\": ").append(quoteJson(line.categoryId)).append(", ")
                sb.append("\"categoryName\": ").append(quoteJson(line.categoryName)).append(", ")
                sb.append("\"unitPricePaise\": ").append(line.unitPricePaise).append(", ")
                sb.append("\"quantity\": ").append(line.quantity)
                if (line.comboBreakdown.isNotBlank()) {
                    sb.append(", \"comboBreakdown\": ").append(quoteJson(line.comboBreakdown))
                }
                sb.append('}')
            }
            sb.append("]}")
        }
        if (orders.isNotEmpty()) sb.append("\n  ")
        sb.append("]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun decode(rawJson: String, fallbackBusinessDate: String): Result<StoreBackupPayload> = runCatching {
        val trimmed = rawJson.trim().removePrefix("\uFEFF")
        require(trimmed.isNotEmpty()) { "Backup file is empty." }
        require(trimmed.length <= MAX_JSON_CHARS) { "Backup file is too large." }

        val rootAny = SimpleJsonParser(trimmed).parse()
        val root = rootAny as? Map<*, *> ?: throw IllegalArgumentException("Invalid backup format: expected a JSON object.")
        val rootKeys = root.keys.mapNotNull { it as? String }.toSet()
        require(rootKeys.any { it in EXPECTED_KEYS }) {
            "Unrecognized backup file. Please choose a KadaiOrder JSON backup."
        }

        val schemaVersion = root.optLong("schemaVersion", 1L).toInt().coerceAtLeast(1)
        val appVersionName = InputSanitizer.sanitizeText(root.optString("appVersionName"), 40)
        val appVersionCode = root.optLong("appVersionCode", 0L).toInt().coerceAtLeast(0)
        val exportedAtMillis = root.optLong("exportedAtMillis", 0L).coerceAtLeast(0L)
        val exportedBusinessDate = root.optString("exportedBusinessDate")
            .takeIf { BUSINESS_DATE_REGEX.matches(it) }
            .orEmpty()

        val profileMap = root["profile"] as? Map<*, *>
        val restaurantName = InputSanitizer.sanitizeText(profileMap?.optString("restaurantName").orEmpty(), 60)

        val prefsMap = root["preferences"] as? Map<*, *>
        val preferences = prefsMap?.let { p ->
            StoreBackupPreferences(
                tableManagementEnabled = p.optBoolean("tableManagementEnabled", true),
                quickPayNowEnabled = p.optBoolean("quickPayNowEnabled", true),
                combosEnabled = p.optBoolean("combosEnabled", true),
                dietaryBadgesEnabled = p.optBoolean("dietaryBadgesEnabled", true),
                billAdjustmentMode = InputSanitizer.sanitizeText(p.optString("billAdjustmentMode"), 32)
            )
        }

        var skippedInvalid = 0
        val categories = mutableListOf<MenuCategory>()
        val seenCatIds = hashSetOf<String>()
        val rawCategories = root["categories"] as? List<*>
        rawCategories?.take(MAX_CATEGORIES)?.forEach { entry ->
            val obj = entry as? Map<*, *>
            val id = InputSanitizer.sanitizeText(obj?.optString("id").orEmpty(), 128)
            val name = InputSanitizer.sanitizeText(obj?.optString("name").orEmpty(), 40)
            if (obj == null || !InputSanitizer.isValidDocumentId(id) || name.isEmpty() || !seenCatIds.add(id)) {
                skippedInvalid++
            } else {
                categories.add(
                    MenuCategory(
                        id = id,
                        name = name,
                        sortOrder = obj.optLong("sortOrder", categories.size.toLong()).coerceIn(0L, 10_000L)
                    )
                )
            }
        }

        val dietaryMap = LinkedHashMap<String, DietaryType>()
        val rawDietary = root["dietaryByItemId"] as? Map<*, *>
        var dietRead = 0
        rawDietary?.forEach { (k, v) ->
            if (dietRead >= MAX_DIETARY) return@forEach
            val cleanId = InputSanitizer.sanitizeText(k as? String ?: "", 128)
            if (InputSanitizer.isValidDocumentId(cleanId)) {
                dietaryMap[cleanId] = DietaryType.fromRaw(v)
                dietRead++
            }
        }

        val items = mutableListOf<MenuItem>()
        val seenItemIds = hashSetOf<String>()
        val rawItems = root["menuItems"] as? List<*>
        rawItems?.take(MAX_ITEMS)?.forEach { entry ->
            val obj = entry as? Map<*, *>
            val id = InputSanitizer.sanitizeText(obj?.optString("id").orEmpty(), 128)
            val name = InputSanitizer.sanitizeText(obj?.optString("name").orEmpty(), 60)
            val rawCatId = InputSanitizer.sanitizeText(obj?.optString("categoryId").orEmpty(), 128)
            val categoryId = if (InputSanitizer.isValidDocumentId(rawCatId)) rawCatId else UNASSIGNED_CATEGORY_ID
            val pricePaise = obj?.optLong("pricePaise", 0L) ?: 0L
            if (obj == null || !InputSanitizer.isValidDocumentId(id) || name.isEmpty() || pricePaise !in 1L..9_999_999L || !seenItemIds.add(id)) {
                skippedInvalid++
            } else {
                val rawDiet = obj["dietaryType"]
                val diet = if (rawDiet != null) DietaryType.fromRaw(rawDiet) else (dietaryMap[id] ?: DietaryType.VEG)
                if (rawDiet != null && id !in dietaryMap) {
                    dietaryMap[id] = diet
                }
                val photo = obj.optString("photoBase64").let {
                    if (it.length <= MAX_PHOTO_BASE64_LEN) it else ""
                }
                items.add(
                    MenuItem(
                        id = id,
                        categoryId = categoryId,
                        name = name,
                        pricePaise = pricePaise,
                        active = obj.optBoolean("active", true),
                        archived = obj.optBoolean("archived", false),
                        photoBase64 = photo,
                        dietaryType = diet.wireValue
                    )
                )
            }
        }

        val tables = mutableListOf<DiningTable>()
        val seenTableIds = hashSetOf<String>()
        val rawTables = root["tables"] as? List<*>
        rawTables?.take(MAX_TABLES)?.forEach { entry ->
            val obj = entry as? Map<*, *>
            val id = InputSanitizer.sanitizeText(obj?.optString("id").orEmpty(), 128)
            val name = InputSanitizer.sanitizeText(obj?.optString("name").orEmpty(), 20)
            val seats = obj?.optLong("totalSeats", 0L) ?: 0L
            if (obj == null || !InputSanitizer.isValidDocumentId(id) || name.isEmpty() || seats !in 1L..20L || !seenTableIds.add(id)) {
                skippedInvalid++
            } else {
                tables.add(
                    DiningTable(
                        id = id,
                        name = name,
                        totalSeats = seats,
                        occupiedSeats = 0L
                    )
                )
            }
        }

        val combos = mutableListOf<MenuCombo>()
        val seenComboIds = hashSetOf<String>()
        val rawCombos = root["combos"] as? List<*>
        rawCombos?.take(MAX_COMBOS)?.forEach { entry ->
            val obj = entry as? Map<*, *>
            val id = InputSanitizer.sanitizeText(obj?.optString("id").orEmpty(), 128)
            val name = InputSanitizer.sanitizeText(obj?.optString("name").orEmpty(), 60)
            val customPrice = obj?.optLong("customPricePaise", 0L) ?: 0L
            if (obj == null || !InputSanitizer.isValidDocumentId(id) || name.isEmpty() || customPrice !in 1L..9_999_999L || !seenComboIds.add(id)) {
                skippedInvalid++
            } else {
                val included = (obj["includedItems"] as? List<*>)
                    ?.take(100)
                    ?.mapNotNull { rawInc ->
                        val inc = rawInc as? Map<*, *> ?: return@mapNotNull null
                        val itemId = InputSanitizer.sanitizeText(inc.optString("itemId"), 128)
                        val itemName = InputSanitizer.sanitizeText(inc.optString("itemName"), 60)
                        if (itemId.isEmpty() || itemName.isEmpty()) return@mapNotNull null
                        ComboIncludedItem(
                            itemId = itemId,
                            itemName = itemName,
                            quantity = inc.optLong("quantity", 1L).toInt().coerceIn(1, 99),
                            unitPricePaise = inc.optLong("unitPricePaise", 0L).coerceIn(0L, 9_999_999L)
                        )
                    }
                    .orEmpty()
                val photo = obj.optString("photoBase64").let {
                    if (it.length <= MAX_PHOTO_BASE64_LEN) it else ""
                }
                combos.add(
                    MenuCombo(
                        id = id,
                        name = name,
                        customPricePaise = customPrice,
                        active = obj.optBoolean("active", true),
                        photoBase64 = photo,
                        includedItems = included,
                        createdAtMillis = obj.optLong("createdAtMillis", 0L).coerceAtLeast(0L),
                        updatedAtMillis = obj.optLong("updatedAtMillis", 0L).coerceAtLeast(0L)
                    )
                )
            }
        }

        val orders = mutableListOf<RestaurantOrder>()
        val seenOrderIds = hashSetOf<String>()
        val safeFallbackDate = if (BUSINESS_DATE_REGEX.matches(fallbackBusinessDate)) {
            fallbackBusinessDate
        } else {
            exportedBusinessDate.ifBlank { "1970-01-01" }
        }
        val rawOrders = root["orders"] as? List<*>
        rawOrders?.take(MAX_ORDERS)?.forEach { entry ->
            val obj = entry as? Map<*, *>
            val id = InputSanitizer.sanitizeText(obj?.optString("id").orEmpty(), 128)
            if (obj == null || !InputSanitizer.isValidDocumentId(id) || !seenOrderIds.add(id)) {
                skippedInvalid++
                return@forEach
            }
            val rawRequestId = InputSanitizer.sanitizeText(obj.optString("requestId"), 128)
            val requestId = if (InputSanitizer.isValidDocumentId(rawRequestId)) rawRequestId else id
            val orderType = OrderType.fromRaw(obj.optString("orderType"))
            val status = OrderStatus.fromRaw(obj.optString("status"))
            val rawDate = obj.optString("businessDate").trim()
            val businessDate = if (BUSINESS_DATE_REGEX.matches(rawDate)) rawDate else safeFallbackDate
            val totalPaise = obj.optLong("totalPaise", 0L).coerceIn(0L, 99_999_999L)
            val rawPayMethod = PaymentMethod.fromRaw(obj.optString("paymentMethod"))
            val effectivePayMethod = when (status) {
                OrderStatus.COMPLETED -> if (rawPayMethod == PaymentMethod.NONE) PaymentMethod.CASH else rawPayMethod
                else -> PaymentMethod.NONE
            }
            val cashAmount = if (status == OrderStatus.COMPLETED) {
                obj.optDouble("cashAmount", 0.0).coerceIn(0.0, 999_999.99)
            } else {
                0.0
            }
            val upiAmount = if (status == OrderStatus.COMPLETED) {
                obj.optDouble("upiAmount", 0.0).coerceIn(0.0, 999_999.99)
            } else {
                0.0
            }
            val amountReceived = if (status == OrderStatus.COMPLETED) {
                obj.optLong("amountReceivedPaise", totalPaise).coerceIn(0L, 99_999_999L)
            } else {
                0L
            }
            val rawPayReqId = InputSanitizer.sanitizeText(obj.optString("paymentRequestId"), 128)
            val paymentRequestId = if (status == OrderStatus.COMPLETED) {
                rawPayReqId.ifBlank { "restored_$id".take(128) }
            } else {
                ""
            }
            val lines = (obj["lines"] as? List<*>)
                ?.take(100)
                ?.mapNotNull { rawLine ->
                    val lm = rawLine as? Map<*, *> ?: return@mapNotNull null
                    val itemName = InputSanitizer.sanitizeText(lm.optString("itemName"), 60)
                    if (itemName.isEmpty()) return@mapNotNull null
                    OrderLine(
                        itemId = InputSanitizer.sanitizeText(lm.optString("itemId"), 128),
                        itemName = itemName,
                        categoryId = InputSanitizer.sanitizeText(lm.optString("categoryId"), 128),
                        categoryName = InputSanitizer.sanitizeText(lm.optString("categoryName"), 40),
                        unitPricePaise = lm.optLong("unitPricePaise", 0L).coerceIn(0L, 9_999_999L),
                        quantity = lm.optLong("quantity", 1L).coerceIn(1L, 99L),
                        comboBreakdown = InputSanitizer.sanitizeText(lm.optString("comboBreakdown"), 240)
                    )
                }
                .orEmpty()
            val seatAllocs = (obj["seatAllocations"] as? List<*>)
                ?.take(20)
                ?.mapNotNull { rawAlloc ->
                    val am = rawAlloc as? Map<*, *> ?: return@mapNotNull null
                    val tid = InputSanitizer.sanitizeText(am.optString("tableId"), 128)
                    val seats = am.optLong("seatsCount", 0L).coerceIn(0L, 20L)
                    if (tid.isEmpty() || seats <= 0L) return@mapNotNull null
                    TableSeatAllocation(
                        tableId = tid,
                        tableName = InputSanitizer.sanitizeText(am.optString("tableName"), 20),
                        seatsCount = seats
                    )
                }
                .orEmpty()
            val linkedSeats = (obj["linkedSeats"] as? List<*>)
                ?.take(40)
                ?.mapNotNull { rawSeat ->
                    val sm = rawSeat as? Map<*, *> ?: return@mapNotNull null
                    val tid = InputSanitizer.sanitizeText(sm.optString("tableId"), 128)
                    val cid = InputSanitizer.sanitizeText(sm.optString("chairId"), 128)
                    if (tid.isEmpty() || cid.isEmpty()) return@mapNotNull null
                    LinkedSeat(
                        tableId = tid,
                        tableName = InputSanitizer.sanitizeText(sm.optString("tableName"), 20),
                        chairId = cid,
                        chairLabel = InputSanitizer.sanitizeText(sm.optString("chairLabel"), 24)
                    )
                }
                .orEmpty()

            orders.add(
                RestaurantOrder(
                    id = id,
                    requestId = requestId,
                    orderType = orderType.name,
                    status = status.name,
                    tableId = InputSanitizer.sanitizeText(obj.optString("tableId"), 128),
                    tableName = InputSanitizer.sanitizeText(obj.optString("tableName"), 100),
                    peopleCount = obj.optLong("peopleCount", 0L).coerceIn(0L, 100L),
                    seatAllocations = seatAllocs,
                    linkedSeats = linkedSeats,
                    takeawayCode = InputSanitizer.sanitizeText(obj.optString("takeawayCode"), 40),
                    takeawayNumber = obj.optLong("takeawayNumber", 0L).coerceIn(0L, 9999L),
                    customerName = InputSanitizer.sanitizeText(obj.optString("customerName"), 30),
                    businessDate = businessDate,
                    lines = lines,
                    totalPaise = totalPaise,
                    paymentMethod = effectivePayMethod.wireValue,
                    cashAmount = cashAmount,
                    upiAmount = upiAmount,
                    amountReceivedPaise = amountReceived,
                    paymentRequestId = paymentRequestId,
                    collected = status == OrderStatus.COMPLETED
                )
            )
        }

        StoreBackupPayload(
            schemaVersion = schemaVersion,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            exportedAtMillis = exportedAtMillis,
            exportedBusinessDate = exportedBusinessDate,
            restaurantName = restaurantName,
            preferences = preferences,
            categories = categories,
            menuItems = items,
            tables = tables,
            combos = combos,
            dietaryByItemId = dietaryMap,
            orders = orders,
            skippedInvalidRecords = skippedInvalid
        )
    }

    fun planRestore(
        payload: StoreBackupPayload,
        existingCategories: List<MenuCategory>,
        existingItems: List<MenuItem>,
        existingTables: List<DiningTable>,
        existingCombos: List<MenuCombo>,
        existingDietaryByItemId: Map<String, DietaryType>,
        existingOrders: List<RestaurantOrder>
    ): StoreBackupPlan {
        val existingCatIds = existingCategories.map { it.id }.toHashSet()
        val existingCatIdByLowerName = existingCategories.associate {
            it.name.trim().lowercase(Locale.US) to it.id
        }
        val remappedCatIds = hashMapOf<String, String>()
        val categoriesToCreate = mutableListOf<MenuCategory>()
        var categoriesSkipped = 0
        for (cat in payload.categories) {
            val lower = cat.name.trim().lowercase(Locale.US)
            val matchedByName = existingCatIdByLowerName[lower]
            when {
                cat.id in existingCatIds -> categoriesSkipped++
                matchedByName != null -> {
                    remappedCatIds[cat.id] = matchedByName
                    categoriesSkipped++
                }
                else -> categoriesToCreate.add(cat)
            }
        }

        val existingItemIds = existingItems.map { it.id }.toHashSet()
        val itemsToCreate = mutableListOf<MenuItem>()
        var itemsSkipped = 0
        for (item in payload.menuItems) {
            if (item.id in existingItemIds) {
                itemsSkipped++
            } else {
                val mappedCat = remappedCatIds[item.categoryId] ?: item.categoryId
                itemsToCreate.add(item.copy(categoryId = mappedCat))
            }
        }

        val existingTableIds = existingTables.map { it.id }.toHashSet()
        val existingTableNames = existingTables.map { it.name.trim().lowercase(Locale.US) }.toHashSet()
        val tablesToCreate = mutableListOf<DiningTable>()
        var tablesSkipped = 0
        for (table in payload.tables) {
            val lower = table.name.trim().lowercase(Locale.US)
            if (table.id in existingTableIds || lower in existingTableNames) {
                tablesSkipped++
            } else {
                tablesToCreate.add(table.copy(occupiedSeats = 0L))
            }
        }

        val existingComboIds = existingCombos.map { it.id }.toHashSet()
        val combosToAdd = mutableListOf<MenuCombo>()
        var combosSkipped = 0
        for (combo in payload.combos) {
            if (combo.id in existingComboIds) {
                combosSkipped++
            } else {
                combosToAdd.add(combo)
            }
        }

        val knownItemIds = existingItemIds + itemsToCreate.map { it.id }
        val dietaryTagsToAdd = LinkedHashMap<String, DietaryType>()
        for ((itemId, diet) in payload.dietaryByItemId) {
            if (itemId !in existingDietaryByItemId && itemId in knownItemIds) {
                dietaryTagsToAdd[itemId] = diet
            }
        }

        val existingOrderIds = existingOrders.map { it.id }.toHashSet()
        val existingRequestIds = existingOrders.mapNotNull { it.requestId.takeIf(String::isNotBlank) }.toHashSet()
        val ordersToCreate = mutableListOf<RestaurantOrder>()
        var ordersSkipped = 0
        for (order in payload.orders) {
            if (order.id in existingOrderIds || (order.requestId.isNotBlank() && order.requestId in existingRequestIds)) {
                ordersSkipped++
            } else {
                ordersToCreate.add(order)
            }
        }

        val preview = StoreBackupPreview(
            schemaVersion = payload.schemaVersion,
            restaurantName = payload.restaurantName,
            exportedBusinessDate = payload.exportedBusinessDate,
            categoriesToAdd = categoriesToCreate.size,
            categoriesSkipped = categoriesSkipped,
            itemsToAdd = itemsToCreate.size,
            itemsSkipped = itemsSkipped,
            tablesToAdd = tablesToCreate.size,
            tablesSkipped = tablesSkipped,
            combosToAdd = combosToAdd.size,
            combosSkipped = combosSkipped,
            dietaryTagsToAdd = dietaryTagsToAdd.size,
            ordersToAdd = ordersToCreate.size,
            ordersSkipped = ordersSkipped,
            skippedInvalidRecords = payload.skippedInvalidRecords
        )

        return StoreBackupPlan(
            categoriesToCreate = categoriesToCreate,
            itemsToCreate = itemsToCreate,
            tablesToCreate = tablesToCreate,
            combosToAdd = combosToAdd,
            dietaryTagsToAdd = dietaryTagsToAdd,
            ordersToCreate = ordersToCreate,
            preview = preview
        )
    }

    private fun Map<*, *>.optString(key: String): String =
        (this[key] as? String).orEmpty()

    private fun Map<*, *>.optLong(key: String, default: Long): Long = when (val v = this[key]) {
        is Long -> v
        is Int -> v.toLong()
        is Double -> v.toLong()
        is Float -> v.toLong()
        is Number -> v.toLong()
        is String -> v.trim().toLongOrNull() ?: default
        else -> default
    }

    private fun Map<*, *>.optDouble(key: String, default: Double): Double = when (val v = this[key]) {
        is Double -> v
        is Float -> v.toDouble()
        is Long -> v.toDouble()
        is Int -> v.toDouble()
        is Number -> v.toDouble()
        is String -> v.trim().toDoubleOrNull() ?: default
        else -> default
    }

    private fun Map<*, *>.optBoolean(key: String, default: Boolean): Boolean = when (val v = this[key]) {
        is Boolean -> v
        is String -> when (v.trim().lowercase(Locale.US)) {
            "true", "1" -> true
            "false", "0" -> false
            else -> default
        }
        else -> default
    }
}
